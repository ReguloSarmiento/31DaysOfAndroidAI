package com.example.a31daysofandroidai.ui.interview

sealed interface InterviewUiEvent {
    data class SelectTopic(val topic: String) : InterviewUiEvent
    data class SelectLevel(val level: String) : InterviewUiEvent
    data object StartInterview : InterviewUiEvent
    data class SubmitAnswer(val answer: String) : InterviewUiEvent
    data object RetryLastRequest : InterviewUiEvent
    data object DismissError : InterviewUiEvent
    data object Reset : InterviewUiEvent
}
