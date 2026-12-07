package com.example.a31daysofandroidai.ui.interview

sealed interface InterviewUiEvent {
    data class StartInterview(val topic: String, val level: String) : InterviewUiEvent
    data class SubmitAnswer(val answer: String) : InterviewUiEvent
    data object Reset : InterviewUiEvent
}
