package com.example.a31daysofandroidai.ui.devicecheck

import com.example.a31daysofandroidai.data.devicecheck.DeviceFacts
import com.example.a31daysofandroidai.data.devicecheck.Fit
import com.example.a31daysofandroidai.data.devicecheck.LocalModel
import com.example.a31daysofandroidai.data.devicecheck.NanoStatus

/**
 * Pairs a catalogued [LocalModel] with its computed [Fit] for the current device.
 */
data class ModelFitItem(
    val model: LocalModel,
    val fit: Fit,
)

/**
 * Immutable UI state for the "Can my phone run AI?" screen and its shareable report card.
 */
data class DeviceCheckUiState(
    val deviceFacts: DeviceFacts? = null,
    val nanoStatus: NanoStatus? = null,
    val isCheckingNano: Boolean = true,
    val models: List<ModelFitItem> = emptyList(),
    val biggestFitModel: LocalModel? = null,
)
