package com.example.yaad.ui.health

import com.example.yaad.data.ai.observability.AiCall
import com.example.yaad.data.ai.observability.Health

data class HealthUiState(
    val calls: List<AiCall> = emptyList(),
    val health: Health = Health(0, 0.0, 0, 0, 0.0),
    val selectedFeature: String? = null,
    val selectedCall: AiCall? = null,
)
