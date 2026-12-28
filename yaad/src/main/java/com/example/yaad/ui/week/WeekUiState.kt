package com.example.yaad.ui.week

import com.example.yaad.data.ai.ui.Block
import com.example.yaad.data.ai.ui.Screen
import com.example.yaad.data.note.Note

data class WeekUiState(
    val request: String = "This week",
    val isLoading: Boolean = false,
    val screen: Screen? = null,
    val fallbackNotes: List<Note> = emptyList(),
    val errorMessage: String? = null,
    val pendingAction: Block.Action? = null,
)
