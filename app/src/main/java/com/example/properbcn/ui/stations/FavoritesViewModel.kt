package com.example.properbcn.ui.stations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.properbcn.data.repository.MetroCatalogRepository
import com.example.properbcn.domain.model.MetroLine
import com.example.properbcn.domain.model.MetroStation
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FavoritesUiState(
    val stations: List<MetroStation> = emptyList(),
    val lines: List<MetroLine> = emptyList()
)

class FavoritesViewModel(
    private val repository: MetroCatalogRepository
) : ViewModel() {
    val uiState: StateFlow<FavoritesUiState> = combine(
        repository.observeFavoriteStations(),
        repository.observeLines()
    ) { stations, lines -> FavoritesUiState(stations, lines) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FavoritesUiState())

    fun removeFavorite(stationId: Int) {
        viewModelScope.launch { repository.setFavorite(stationId, favorite = false) }
    }

    class Factory(private val repository: MetroCatalogRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            FavoritesViewModel(repository) as T
    }
}
