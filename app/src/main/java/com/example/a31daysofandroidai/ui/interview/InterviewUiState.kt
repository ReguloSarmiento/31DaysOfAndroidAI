package com.example.a31daysofandroidai.ui.interview

import com.example.a31daysofandroidai.data.interview.Usage

enum class Sender { USER, INTERVIEWER }

data class InterviewMessage(
    val sender: Sender,
    val text: String,
)

sealed interface Screen {
    data object Setup : Screen
    data object Interview : Screen
    data object Scorecard : Screen
}

data class RequestTokenRecord(
    val requestId: Int,
    val usage: Usage,
)

data class MemoryComparison(
    val fullMemoryResponse: String,
    val fullMemoryUsage: Usage,
    val last3Response: String,
    val last3Usage: Usage,
)

data class InterviewUiState(
    val screen: Screen = Screen.Setup,
    val topic: String = "Coroutines",
    val level: String = "Senior",
    val questionNumber: Int = 1,
    val questionText: String = "",
    val messages: List<InterviewMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val tokenRecords: List<RequestTokenRecord> = emptyList(),
    val totalUsage: Usage = Usage(0, 0),
    val memoryComparison: MemoryComparison? = null,
    val finalScore: Int = 7,
    val strongest: String = "Answer 2: Excellent explanation of continuation mechanics.",
    val weakest: String = "Answer 4: Missed supervision scope cancellation details.",
    val studyNext: String = "SupervisorJob and exception propagation",
    val errorMessage: String? = null,
)
