package com.example.yaad.ui.week

import com.example.yaad.data.ai.ui.Block

sealed interface WeekUiEvent {
    data class UpdateRequest(val request: String) : WeekUiEvent
    data class DesignScreen(val request: String) : WeekUiEvent
    data class SelectAction(val action: Block.Action?) : WeekUiEvent
    data object ConfirmAction : WeekUiEvent
    data object DismissAction : WeekUiEvent
}
