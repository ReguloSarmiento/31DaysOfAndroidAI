package com.example.yaad.ui.meaninglab

/**
 * Represents the immutable UI state for the Meaning Lab screen.
 *
 * @property textA First input text for comparison.
 * @property textB Second input text for comparison.
 * @property latestScore The cosine similarity score of the most recent comparison.
 * @property isComparing Whether an embedding and comparison computation is currently running.
 * @property comparisons Historical list of past text comparisons.
 * @property modelMissing Whether the required embedding model file is missing from device storage.
 */
data class MeaningLabUiState(
    val textA: String = "",
    val textB: String = "",
    val latestScore: Float? = null,
    val isComparing: Boolean = false,
    val comparisons: List<ComparisonItem> = emptyList(),
    val modelMissing: Boolean = false,
)
