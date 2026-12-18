package com.example.yaad.ui.ask

import com.example.yaad.data.ai.NotesAnswer

data class QnAItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val question: String,
    val answer: NotesAnswer,
    val timestamp: Long = System.currentTimeMillis()
)

data class AskUiState(
    val query: String = "",
    val isWorking: Boolean = false,
    val stageMessage: String = "",
    val items: List<QnAItem> = emptyList(),
    val errorMessage: String? = null,
)
