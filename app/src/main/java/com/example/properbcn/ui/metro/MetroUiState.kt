package com.example.properbcn.ui.metro

import com.example.properbcn.domain.model.MetroArrivalResult

sealed interface MetroUiState {
    data object Loading : MetroUiState
    data class Success(val result: MetroArrivalResult) : MetroUiState
    data class Empty(val result: MetroArrivalResult) : MetroUiState
    data class Error(val type: MetroUiError) : MetroUiState
}

enum class MetroUiError {
    Network,
    Authentication,
    Http,
    MalformedResponse,
    LineNotFound,
    StationNotFound,
    DestinationNotFound,
    Unknown
}
