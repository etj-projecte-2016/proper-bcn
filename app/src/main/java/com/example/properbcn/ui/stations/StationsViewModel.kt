@file:OptIn(kotlinx.coroutines.FlowPreview::class)

package com.example.properbcn.ui.stations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.properbcn.data.repository.CatalogSyncResult
import com.example.properbcn.data.repository.MetroCatalogRepository
import com.example.properbcn.domain.model.MetroLine
import com.example.properbcn.domain.model.MetroStation
import java.text.Normalizer
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StationsUiState(
    val stations: List<MetroStation> = emptyList(),
    val lines: List<MetroLine> = emptyList(),
    val favoriteStationIds: Set<Int> = emptySet(),
    val query: String = "",
    val selectedLineId: Int? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isOffline: Boolean = false,
    val errorMessage: String? = null
)

class StationsViewModel(
    private val repository: MetroCatalogRepository
) : ViewModel() {
    private val allStations = MutableStateFlow<List<MetroStation>>(emptyList())
    private val allLines = MutableStateFlow<List<MetroLine>>(emptyList())
    private val query = MutableStateFlow("")
    private val selectedLineId = MutableStateFlow<Int?>(null)
    private val syncing = MutableStateFlow(false)
    private val syncError = MutableStateFlow<String?>(null)
    private var syncJob: Job? = null

    private val filteredStations: Flow<List<MetroStation>> = combine(
        allStations,
        query.debounce(250).distinctUntilChanged(),
        selectedLineId
    ) { stations, text, lineId ->
        val normalizedQuery = normalize(text)
        stations.filter { station ->
            val matchesQuery = normalizedQuery.isBlank() || normalize(station.name).contains(normalizedQuery)
            val matchesLine = lineId == null || station.lines.any { it.lineId == lineId }
            matchesQuery && matchesLine
        }
    }

    private val _uiState = MutableStateFlow(StationsUiState())
    val uiState: StateFlow<StationsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeStations().collect { allStations.value = it }
        }
        viewModelScope.launch {
            repository.observeLines().collect { allLines.value = it }
        }
        viewModelScope.launch {
            val syncState = combine(syncing, syncError) { isSyncing, error -> isSyncing to error }
            val baseState = combine(filteredStations, allLines, query, selectedLineId, syncState) { stations, lines, text, lineId, sync ->
                StationsUiState(
                    stations = stations,
                    lines = lines,
                    query = text,
                    selectedLineId = lineId,
                    isLoading = sync.first && allStations.value.isEmpty(),
                    isRefreshing = sync.first && allStations.value.isNotEmpty(),
                    isOffline = sync.second != null && allStations.value.isNotEmpty(),
                    errorMessage = sync.second
                )
            }
            combine(baseState, repository.observeFavoriteStationIds()) { state, favoriteIds ->
                state.copy(favoriteStationIds = favoriteIds)
            }.collect { _uiState.value = it }
        }
        refreshCatalog(force = false)
    }

    fun setQuery(value: String) {
        query.value = value
    }

    fun selectLine(lineId: Int?) {
        selectedLineId.value = if (selectedLineId.value == lineId) null else lineId
    }

    fun toggleFavorite(stationId: Int) {
        viewModelScope.launch {
            repository.setFavorite(
                stationId = stationId,
                favorite = stationId !in _uiState.value.favoriteStationIds
            )
        }
    }

    fun refreshCatalog(force: Boolean = true) {
        if (syncJob?.isActive == true) return
        syncJob = viewModelScope.launch {
            syncing.value = true
            syncError.value = null
            when (val result = repository.refreshCatalog(force)) {
                is CatalogSyncResult.Success,
                is CatalogSyncResult.AlreadyUpToDate -> Unit
                CatalogSyncResult.NetworkError,
                CatalogSyncResult.Timeout -> syncError.value = "No hay conexión. Mostrando estaciones guardadas."
                CatalogSyncResult.Unauthorized,
                CatalogSyncResult.Forbidden -> syncError.value = "No se ha podido autorizar la sincronización."
                CatalogSyncResult.RateLimited -> syncError.value = "TMB ha limitado temporalmente las peticiones."
                CatalogSyncResult.ServerError -> syncError.value = "El servicio de TMB no está disponible ahora."
                CatalogSyncResult.InvalidResponse,
                CatalogSyncResult.EmptyResponse,
                CatalogSyncResult.PartialResponse -> syncError.value = "No se ha podido actualizar el catálogo."
                CatalogSyncResult.DatabaseError -> syncError.value = "No se ha podido guardar el catálogo local."
            }
            syncing.value = false
        }
    }

    fun clearFilters() {
        query.value = ""
        selectedLineId.value = null
        syncError.value = null
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase()
            .trim()

    class Factory(private val repository: MetroCatalogRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            StationsViewModel(repository) as T
    }
}
