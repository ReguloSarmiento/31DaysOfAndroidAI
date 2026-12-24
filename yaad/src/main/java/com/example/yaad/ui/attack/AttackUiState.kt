package com.example.yaad.ui.attack

import com.example.yaad.data.ai.attack.AttackResult

data class AttackUiState(
    val safeMode: Boolean = true,
    val isRunning: Boolean = false,
    val progressCurrent: Int = 0,
    val progressTotal: Int = 4,
    val safeResults: List<AttackResult> = emptyList(),
    val unsafeResults: List<AttackResult> = emptyList(),
    val customNoteText: String = "",
)
