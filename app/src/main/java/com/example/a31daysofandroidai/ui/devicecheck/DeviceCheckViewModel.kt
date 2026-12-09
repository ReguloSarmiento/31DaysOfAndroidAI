package com.example.a31daysofandroidai.ui.devicecheck

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.a31daysofandroidai.data.devicecheck.DefaultDeviceCheckRepository
import com.example.a31daysofandroidai.data.devicecheck.DeviceCheckRepository
import com.example.a31daysofandroidai.data.devicecheck.Fit
import com.example.a31daysofandroidai.data.devicecheck.LocalModel
import com.example.a31daysofandroidai.data.devicecheck.catalogue
import com.example.a31daysofandroidai.data.devicecheck.fitOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Holds [DeviceCheckUiState] for the "Can my phone run AI?" screen.
 *
 * Device facts and Gemini Nano availability are queried once per ViewModel lifetime off the
 * main thread so configuration changes do not re-trigger system or AICore checks.
 */
class DeviceCheckViewModel(
    private val repository: DeviceCheckRepository,
    private val modelCatalogue: List<LocalModel> = catalogue,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeviceCheckUiState())
    val uiState: StateFlow<DeviceCheckUiState> = _uiState.asStateFlow()

    init {
        loadDeviceCompatibility()
    }

    private fun loadDeviceCompatibility() {
        viewModelScope.launch {
            // Read hardware facts first so the header, stat tiles, and catalogue render immediately
            // while the AICore Nano check is still running.
            val facts = repository.readFacts()
            val modelFits = modelCatalogue.map { model ->
                ModelFitItem(model = model, fit = fitOf(model, facts))
            }
            val biggestFit = modelFits
                .filter { it.fit == Fit.FITS }
                .maxByOrNull { it.model.fileGb }
                ?.model

            _uiState.update {
                it.copy(
                    deviceFacts = facts,
                    models = modelFits,
                    biggestFitModel = biggestFit,
                )
            }

            val status = repository.checkNanoStatus()
            _uiState.update {
                it.copy(
                    nanoStatus = status,
                    isCheckingNano = false,
                )
            }
        }
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                DeviceCheckViewModel(
                    repository = DefaultDeviceCheckRepository(app.applicationContext),
                )
            }
        }
    }
}
