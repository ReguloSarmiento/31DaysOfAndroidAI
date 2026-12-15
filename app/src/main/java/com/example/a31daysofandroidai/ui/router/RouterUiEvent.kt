package com.example.a31daysofandroidai.ui.router

import com.example.a31daysofandroidai.data.router.CloudPolicy
import com.example.a31daysofandroidai.data.router.Kind

sealed interface RouterUiEvent {
    data class SetPolicy(val policy: CloudPolicy) : RouterUiEvent
    data class SetTaskKind(val kind: Kind) : RouterUiEvent
    data class SetPrompt(val prompt: String) : RouterUiEvent
    data class SetPrivate(val isPrivate: Boolean) : RouterUiEvent
    data object SendRequest : RouterUiEvent
    data object Reset : RouterUiEvent
    data class ToggleRouteLog(val show: Boolean) : RouterUiEvent
}
