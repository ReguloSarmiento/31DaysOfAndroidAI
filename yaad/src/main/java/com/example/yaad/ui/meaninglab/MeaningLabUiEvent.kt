package com.example.yaad.ui.meaninglab

/**
 * All user actions dispatched from the Meaning Lab UI to [MeaningLabViewModel].
 */
sealed interface MeaningLabUiEvent {
    /** Updates the first text input. */
    data class UpdateTextA(val text: String) : MeaningLabUiEvent

    /** Updates the second text input. */
    data class UpdateTextB(val text: String) : MeaningLabUiEvent

    /** Triggers the embedding and semantic comparison calculation. */
    data object Compare : MeaningLabUiEvent

    /** Toggles the 'same meaning' feedback flag for a comparison item at [index]. */
    data class ToggleSameMeaning(val index: Int, val same: Boolean) : MeaningLabUiEvent
}
