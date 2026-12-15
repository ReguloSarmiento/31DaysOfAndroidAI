package com.example.a31daysofandroidai.ui.harness

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.a31daysofandroidai.data.harness.CloudEngine
import com.example.a31daysofandroidai.data.harness.DeviceEngine
import com.example.a31daysofandroidai.data.harness.InferenceEngine
import com.example.a31daysofandroidai.data.harness.runHarness
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HarnessViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(HarnessUiState())
    val uiState: StateFlow<HarnessUiState> = _uiState.asStateFlow()

    private var harnessJob: Job? = null

    init {
        refreshFiles()
    }

    fun refreshFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            val extFiles = context.getExternalFilesDir(null)
                ?.listFiles { f -> f.extension == "litertlm" }
                .orEmpty()
            val noBackupFiles = context.noBackupFilesDir
                ?.listFiles { f -> f.extension == "litertlm" }
                .orEmpty()
            val allFiles = (extFiles.toList() + noBackupFiles.toList()).distinctBy { it.absolutePath }.sortedBy { it.length() }

            val cloudName = CloudEngine().name
            val deviceNames = allFiles.map { DeviceEngine(context, it).name }
            val available = listOf(cloudName) + deviceNames
            val defaultSelected = setOf(cloudName) + deviceNames.take(1)

            _uiState.update {
                it.copy(
                    deviceFiles = allFiles,
                    availableEngines = available,
                    selectedEngineNames = if (it.selectedEngineNames.isEmpty()) defaultSelected else it.selectedEngineNames
                )
            }
        }
    }

    fun toggleEngineSelection(name: String) {
        _uiState.update { state ->
            val updated = if (name in state.selectedEngineNames) {
                state.selectedEngineNames - name
            } else {
                state.selectedEngineNames + name
            }
            state.copy(selectedEngineNames = updated)
        }
    }

    fun setRunsPerTask(runs: Int) {
        _uiState.update { it.copy(runsPerTask = runs.coerceIn(3, 10)) }
    }

    fun runHarnessJob() {
        val state = _uiState.value
        val context = getApplication<Application>()

        val engines = mutableListOf<InferenceEngine>()
        val cloudEngine = CloudEngine()
        if (cloudEngine.name in state.selectedEngineNames) {
            engines.add(cloudEngine)
        }
        for (file in state.deviceFiles) {
            val dev = DeviceEngine(context, file)
            if (dev.name in state.selectedEngineNames) {
                engines.add(dev)
            }
        }

        if (engines.isEmpty() || state.isRunning) return

        harnessJob?.cancel()
        harnessJob = viewModelScope.launch(Dispatchers.Default) {
            _uiState.update {
                it.copy(
                    isRunning = true,
                    progressText = "Preparing engines...",
                    reports = emptyList(),
                    errorMessage = null,
                )
            }
            try {
                val reports = runHarness(context, engines, runs = state.runsPerTask) { progress ->
                    _uiState.update { it.copy(progressText = progress) }
                }
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        progressText = "Harness complete!",
                        reports = reports,
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        progressText = "Harness stopped.",
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        progressText = "Harness failed.",
                        errorMessage = e.localizedMessage ?: "Unknown error",
                    )
                }
            }
        }
    }

    fun stopHarness() {
        harnessJob?.cancel()
    }
}
