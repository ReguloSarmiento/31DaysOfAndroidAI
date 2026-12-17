package com.example.a31daysofandroidai.ui.roast

import com.example.a31daysofandroidai.data.roast.Style

sealed interface RoastUiEvent {
    data class CodeChanged(val code: String) : RoastUiEvent
    data class StyleChanged(val style: Style) : RoastUiEvent
    data object SubmitRoast : RoastUiEvent
    data object Retry : RoastUiEvent
    data object Reset : RoastUiEvent
}
