package com.example.yaad.ui.assistant

import com.example.yaad.data.ai.tool.ApprovalGate

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: Sender,
    val text: String,
) {
    enum class Sender { USER, ASSISTANT }
}

data class AssistantUiState(
    val query: String = "",
    val isWorking: Boolean = false,
    val messages: List<ChatMessage> = emptyList(),
    val pendingApproval: ApprovalGate.Request? = null,
    val errorMessage: String? = null,
)
