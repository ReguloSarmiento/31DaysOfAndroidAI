package com.example.yaad.ui.agent

import com.example.yaad.data.ai.tool.ApprovalGate

sealed interface AgentUiEvent {
    data class UpdateGoal(val goal: String) : AgentUiEvent
    data class StartAgent(val goal: String) : AgentUiEvent
    data object StopAgent : AgentUiEvent
    data class AllowApproval(val request: ApprovalGate.Request, val allow: Boolean) : AgentUiEvent
    data object Clear : AgentUiEvent
}
