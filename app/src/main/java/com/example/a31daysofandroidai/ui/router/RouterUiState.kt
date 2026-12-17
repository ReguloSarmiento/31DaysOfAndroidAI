package com.example.a31daysofandroidai.ui.router

import com.example.a31daysofandroidai.data.router.CloudPolicy
import com.example.a31daysofandroidai.data.router.Decision
import com.example.a31daysofandroidai.data.router.Kind

data class RouterUiState(
    val policy: CloudPolicy = CloudPolicy.WIFI_ONLY,
    val taskKind: Kind = Kind.SHORT,
    val prompt: String = "",
    val isPrivate: Boolean = false,
    val isLoading: Boolean = false,
    val sourceLabel: String? = null,
    val replyText: String = "",
    val blockedReason: String? = null,
    val canRetryError: Boolean = false,
    val decisions: List<Decision> = emptyList(),
    val showRouteLog: Boolean = false,
)
