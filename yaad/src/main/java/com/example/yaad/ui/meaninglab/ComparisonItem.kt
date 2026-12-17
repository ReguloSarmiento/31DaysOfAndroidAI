package com.example.yaad.ui.meaninglab

/**
 * Represents a recorded comparison between two texts in the Meaning Lab,
 * including their calculated cosine similarity score and user feedback.
 *
 * @property textA The first text compared.
 * @property textB The second text compared.
 * @property score The calculated cosine similarity score between 0.0 and 1.0.
 * @property sameMeaning Boolean flag indicating whether the user marked these texts as having the same meaning.
 */
data class ComparisonItem(
    val textA: String,
    val textB: String,
    val score: Float,
    val sameMeaning: Boolean,
)
