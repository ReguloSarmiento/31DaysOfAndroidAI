package com.example.yaad.ui.search

import com.example.yaad.data.ai.NoteIndex
import com.example.yaad.data.ai.Probe
import com.example.yaad.data.note.Note

/** Filter mode for search results. */
enum class SearchFilter { WORDS, MEANING, BOTH }

/**
 * Results of evaluating Recall@5 across test probes.
 */
data class RecallResults(
    val wordsRecall: Float,
    val meaningRecall: Float,
    val hybridRecall: Float,
    val failedProbes: List<Probe>,
)

/**
 * Immutable UI state for the semantic search and evaluation screen.
 */
data class SearchUiState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter.BOTH,
    val hits: List<NoteIndex.Hit> = emptyList(),
    val notesMap: Map<Long, Note> = emptyMap(),
    val isSearching: Boolean = false,
    val isIndexing: Boolean = false,
    val showTestScreen: Boolean = false,
    val probes: List<Probe> = emptyList(),
    val newProbeQuestion: String = "",
    val selectedProbeNoteId: Long? = null,
    val recallResults: RecallResults? = null,
    val testRunMs: Long = 0L,
)
