package com.example.yaad.ui.ask

import com.example.yaad.data.note.Note

sealed interface AskUiEvent {
    data class UpdateQuery(val query: String) : AskUiEvent
    data class AskQuestion(val question: String) : AskUiEvent
    data object RetryLastQuestion : AskUiEvent
    data class OpenNote(val note: Note) : AskUiEvent
    data class SearchInstead(val query: String) : AskUiEvent
    data object DismissError : AskUiEvent
}
