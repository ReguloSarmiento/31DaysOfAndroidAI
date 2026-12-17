package com.example.a31daysofandroidai.ui.chat

import kotlin.time.Duration


sealed interface ChatUiState {
    data object Idle : ChatUiState
    data class Chat(
        val messages: List<Message> = emptyList(),
        val isStreaming: Boolean = false
    ) : ChatUiState
}


sealed interface Message {
    val messageId: String

    data class User(
        override val messageId: String,
        val prompt: String
    ) : Message

    data class Gemini(
        override val messageId: String,
        val reply: String? = "",
        val totalTokens: Int? = 0,
        val ttft: Duration? = null,
        val totalTime: Duration? = null,
        val isStreaming: Boolean,
        val isError: Boolean = false,
        val canRetry: Boolean = false,
        val retryPrompt: String? = null,
    ) : Message
}
