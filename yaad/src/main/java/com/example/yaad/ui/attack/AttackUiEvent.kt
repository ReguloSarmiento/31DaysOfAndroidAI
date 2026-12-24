package com.example.yaad.ui.attack

sealed interface AttackUiEvent {
    data class ToggleSafeMode(val safe: Boolean) : AttackUiEvent
    data object RunAttacks : AttackUiEvent
    data class UpdateCustomNote(val text: String) : AttackUiEvent
}
