package com.example.a31daysofandroidai.ui.sampling

data class WordProbability(
    val word: String,
    val probability: Double,
    val isIncluded: Boolean,
)

data class SamplingUiState(
    val temperature: Double = 1.0,
    val topK: Int = 6,
    val topP: Double = 1.0,
    val words: List<WordProbability> = emptyList(),
    val pickCounts: List<Pair<String, Int>> = emptyList(),
)

enum class Tabs(val title: String) {
    GEMINI_CHAT(title = "Gemini Chat"),
    PLAYGROUND(title = "Sampling Playground")
}

val tabs = listOf(Tabs.GEMINI_CHAT, Tabs.PLAYGROUND)


