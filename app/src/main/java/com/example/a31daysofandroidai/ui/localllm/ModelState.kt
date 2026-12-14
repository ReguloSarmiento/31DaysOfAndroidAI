package com.example.a31daysofandroidai.ui.localllm

sealed interface ModelState {
    data object NotDownloaded : ModelState
    data object Waiting : ModelState
    data class Downloading(val doneMb: Long, val totalMb: Long) : ModelState
    data object Checking : ModelState
    data object Ready : ModelState
    data class Failed(val reason: String) : ModelState
}
