package com.example.yaad.ui.agent

import com.example.yaad.data.ai.agent.Step
import com.example.yaad.data.ai.tool.ApprovalGate

data class AgentUiState(
    val goal: String = "",
    val isRunning: Boolean = false,
    val plan: List<String> = emptyList(),
    val steps: List<Step> = emptyList(),
    val pendingApproval: ApprovalGate.Request? = null,
    val finalAnswer: Step.Answer? = null,
    val stoppedReason: String? = null,
)
