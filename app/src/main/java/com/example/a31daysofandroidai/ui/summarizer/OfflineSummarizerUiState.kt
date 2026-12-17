package com.example.a31daysofandroidai.ui.summarizer

sealed interface NanoStatus {
    data object Checking : NanoStatus
    data object Ready : NanoStatus
    data class Downloading(val progress: Float) : NanoStatus
    data class NotAvailable(val reason: String = "Unknown reason") : NanoStatus
}

data class OfflineSummarizerUiState(
    val nanoStatus: NanoStatus = NanoStatus.Checking,
    val cloudAllowed: Boolean = true,
    val textInput: String = "",
    val isRunning: Boolean = false,
    val sourceLabel: String? = null,
    val summaryText: String = "",
    val blockedReason: String? = null,
    val errorMessage: String? = null,
    val errorCanRetry: Boolean = false,
    val ttftMs: Long? = null,
    val totalTimeMs: Long? = null,
)
