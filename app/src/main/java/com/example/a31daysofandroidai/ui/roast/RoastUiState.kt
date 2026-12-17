package com.example.a31daysofandroidai.ui.roast

sealed interface RoastUiState {
    data object Idle : RoastUiState
    data object Loading : RoastUiState
    data class Success(
        val result: String,
        val isStreaming: Boolean = false,
    ) : RoastUiState

    data class Error(
        val message: String,
        val canRetry: Boolean = true,
    ) : RoastUiState
}
