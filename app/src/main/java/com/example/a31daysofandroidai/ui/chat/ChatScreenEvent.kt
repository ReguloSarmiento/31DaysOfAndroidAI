package com.example.a31daysofandroidai.ui.chat

sealed interface ChatScreenEvent {
    data class SendMessage(val text: String) : ChatScreenEvent
    data class RetryMessage(val messageId: String, val prompt: String) : ChatScreenEvent
    data object CancelGeneration : ChatScreenEvent
}