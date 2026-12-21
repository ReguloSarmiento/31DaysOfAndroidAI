package com.example.yaad.ui.assistant

import com.example.yaad.data.ai.tool.ApprovalGate

sealed interface AssistantUiEvent {
    data class UpdateQuery(val query: String) : AssistantUiEvent
    data class SendMessage(val message: String) : AssistantUiEvent
    data class AllowApproval(val request: ApprovalGate.Request, val allow: Boolean) : AssistantUiEvent
    data object DismissError : AssistantUiEvent
}
