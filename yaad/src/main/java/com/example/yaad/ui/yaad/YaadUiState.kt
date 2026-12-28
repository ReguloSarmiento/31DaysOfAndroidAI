package com.example.yaad.ui.yaad

import com.example.yaad.data.ai.NoteKind
import com.example.yaad.data.note.Note

enum class YaadTab { NOTES, TASKS, ASSISTANT, HUB, SEARCH, ASK, MEANING_LAB, AGENT, MEMORY, EXAM, ATTACK, COSTS, HEALTH, WEEK, PRODUCTION }

/**
 * Unidirectional UI state for the Yaad capture, review, and notes flow.
 */
sealed interface YaadUiState {
    data class Idle(
        val notes: List<Note> = emptyList(),
        val selectedNote: Note? = null,
        val similarNotes: List<Pair<Note, Float>> = emptyList(),
        val activeTab: YaadTab = YaadTab.NOTES,
    ) : YaadUiState

    data object Reading : YaadUiState

    data class Review(
        val kind: NoteKind,
        val title: String,
        val date: String,
        val amount: String,
        val todos: String,
        val text: String,
        val photoPath: String?,
        val unsure: List<String>,
        val isSaving: Boolean = false,
        val amountError: String? = null,
    ) : YaadUiState

    data object Unreadable : YaadUiState

    data class Error(
        val reason: String,
        val canRetry: Boolean = true,
    ) : YaadUiState
}
