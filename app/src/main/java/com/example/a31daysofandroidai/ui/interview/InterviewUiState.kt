package com.example.a31daysofandroidai.ui.interview

import com.example.a31daysofandroidai.data.interview.MemoryComparison
import com.example.a31daysofandroidai.data.interview.Usage
import java.util.UUID

enum class Sender { USER, INTERVIEWER }

data class InterviewMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: Sender,
    val text: String = "",
    val isThinking: Boolean = false,
)

sealed interface Screen {
    data object Setup : Screen
    data object Interview : Screen
    data object Scorecard : Screen
}

data class InterviewUiState(
    val screen: Screen = Screen.Setup,
    val topic: String = "Coroutines",
    val level: String = "Senior",
    val questionNumber: Int = 1,
    val messages: List<InterviewMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val tokenRecords: List<Usage> = emptyList(),
    val totalUsage: Usage = Usage(0, 0),
    val memoryComparison: MemoryComparison? = null,
    val finalScore: Int = 0,
    val strongest: String = "",
    val weakest: String = "",
    val studyNext: String = "",
    val rawScorecardSummary: String = "",
    val errorMessage: String? = null,
    val errorCanRetry: Boolean = false,
    val lastFailedAnswer: String? = null,
)
