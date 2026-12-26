package com.example.yaad.ui.health

import com.example.yaad.data.ai.observability.AiCall

sealed interface HealthUiEvent {
    data class FilterFeature(val feature: String?) : HealthUiEvent
    data class SelectCall(val call: AiCall?) : HealthUiEvent
    data object DismissDetail : HealthUiEvent
    data object Refresh : HealthUiEvent
    data object SimulateCall : HealthUiEvent
}
