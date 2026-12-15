package com.example.a31daysofandroidai.ui.harness

import com.example.a31daysofandroidai.data.harness.EngineReport
import java.io.File

data class HarnessUiState(
    val deviceFiles: List<File> = emptyList(),
    val availableEngines: List<String> = emptyList(),
    val selectedEngineNames: Set<String> = emptySet(),
    val runsPerTask: Int = 5,
    val isRunning: Boolean = false,
    val progressText: String = "",
    val reports: List<EngineReport> = emptyList(),
    val errorMessage: String? = null,
)
