package com.example.yaad.ui.search

/**
 * All user actions dispatched from the Search UI to [SearchViewModel].
 */
sealed interface SearchUiEvent {
    /** Updates the search query text. */
    data class UpdateQuery(val query: String) : SearchUiEvent

    /** Updates the search filter chip (Words, Meaning, Both). */
    data class UpdateFilter(val filter: SearchFilter) : SearchUiEvent

    /** Triggered when a note hit is tapped. */
    data class OpenNote(val noteId: Long) : SearchUiEvent

    /** Toggles visibility of the Search Test evaluation screen. */
    data object ToggleTestScreen : SearchUiEvent

    /** Updates new test probe question text. */
    data class UpdateNewProbeQuestion(val question: String) : SearchUiEvent

    /** Selects a target note ID for a new test probe. */
    data class SelectProbeNote(val noteId: Long) : SearchUiEvent

    /** Saves a new test probe. */
    data object AddProbe : SearchUiEvent

    /** Runs recall evaluation across all test probes. */
    data object RunTestProbes : SearchUiEvent
}
