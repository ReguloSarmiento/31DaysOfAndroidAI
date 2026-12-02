package com.example.a31daysofandroidai.ui.screen

import kotlin.time.Duration

sealed interface MainUiState {
    data object Idle : MainUiState
    data object Loading : MainUiState
    data class Success(
        val reply: String,
        val totalTokens: Int,
        val ttft: Duration? = null,
        val totalTime: Duration? = null
    ) : MainUiState
    data class Error(val message: String) : MainUiState
}


sealed interface Action {
    data class Prompt(val text: String) : Action
    data object Cancel : Action
}