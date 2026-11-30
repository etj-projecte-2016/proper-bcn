package com.example.properbcn.ui.metro

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.properbcn.data.repository.MetroRepository
import com.example.properbcn.data.repository.MetroRepositoryException
import com.example.properbcn.data.repository.MetroRepositoryError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MetroViewModel(
    private val repository: MetroRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<MetroUiState>(MetroUiState.Loading)
    val uiState: StateFlow<MetroUiState> = _uiState.asStateFlow()
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var requestStarted = false
    private var requestInFlight = false

    fun loadArrivals(force: Boolean = false) {
        if (requestInFlight) return
        if (force) requestStarted = false
        if (requestStarted) return
        requestStarted = true
        requestInFlight = true
        val refreshStartedAt = SystemClock.elapsedRealtime()
        val keepCurrentContent = force && (_uiState.value is MetroUiState.Success || _uiState.value is MetroUiState.Empty)
        _isRefreshing.value = keepCurrentContent
        if (!keepCurrentContent) _uiState.value = MetroUiState.Loading
        viewModelScope.launch {
            try {
                val result = repository.getArrivals(MetroJourneyConfig.validatedJourney)
                _uiState.value = if (result.arrivals.isEmpty()) {
                    MetroUiState.Empty(result)
                } else {
                    MetroUiState.Success(result)
                }
            } catch (error: MetroRepositoryException) {
                _uiState.value = MetroUiState.Error(error.toUiError())
            } catch (_: Exception) {
                _uiState.value = MetroUiState.Error(MetroUiError.Unknown)
            } finally {
                if (keepCurrentContent) {
                    val remainingAnimationMillis = 1_000L - (SystemClock.elapsedRealtime() - refreshStartedAt)
                    if (remainingAnimationMillis > 0L) delay(remainingAnimationMillis)
                }
                requestInFlight = false
                _isRefreshing.value = false
            }
        }
    }

    fun refreshArrivals() = loadArrivals(force = true)

    class Factory(private val repository: MetroRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MetroViewModel(repository) as T
    }
}

private fun MetroRepositoryException.toUiError(): MetroUiError = when (error) {
    MetroRepositoryError.Network -> MetroUiError.Network
    MetroRepositoryError.Authentication -> MetroUiError.Authentication
    MetroRepositoryError.Http -> MetroUiError.Http
    MetroRepositoryError.MalformedResponse -> MetroUiError.MalformedResponse
    MetroRepositoryError.LineNotFound -> MetroUiError.LineNotFound
    MetroRepositoryError.StationNotFound -> MetroUiError.StationNotFound
    MetroRepositoryError.DestinationNotFound -> MetroUiError.DestinationNotFound
}
