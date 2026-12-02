package com.example.a31daysofandroidai.ui.screen

sealed interface MainUiState {
    data object Idle : MainUiState
    data object Loading : MainUiState
    data class Success(val reply: String, val totalTokens: Int) : MainUiState
    data class Error(val message: String) : MainUiState
}