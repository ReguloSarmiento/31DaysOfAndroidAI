package com.example.yaad.ui.production

sealed interface ProductionUiEvent {
    data class ToggleDemoMode(val enable: Boolean) : ProductionUiEvent
    data object ClearDemoNotes : ProductionUiEvent
}
