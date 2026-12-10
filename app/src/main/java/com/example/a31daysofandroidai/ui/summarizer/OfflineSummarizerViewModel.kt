package com.example.a31daysofandroidai.ui.summarizer

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OfflineSummarizerViewModel(app: Application) : AndroidViewModel(app) {
    private val nano = NanoSummarizer()

    private val _uiState = MutableStateFlow(OfflineSummarizerUiState())
    val uiState: StateFlow<OfflineSummarizerUiState> = _uiState.asStateFlow()

    private var summarizationJob: Job? = null
    private var checkNanoJob: Job? = null

    init {
        checkNanoReady()
    }

    fun checkNanoReady() {
        checkNanoJob?.cancel()
        checkNanoJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(nanoStatus = NanoStatus.Checking) }
            val result = nano.ensureReady { progress ->
                _uiState.update { it.copy(nanoStatus = NanoStatus.Downloading(progress)) }
            }
            _uiState.update {
                if (result.isSuccess && result.getOrDefault(false)) {
                    it.copy(nanoStatus = NanoStatus.Ready)
                } else {
                    val exception = result.exceptionOrNull()
                    val errorMsg = when {
                        exception?.message?.contains("606") == true ||
                        exception?.message?.contains("636") == true ||
                        exception?.message?.contains("FEATURE_NOT_FOUND", ignoreCase = true) == true ->
                            "Gemini Nano not available on this device"
                        else -> exception?.localizedMessage ?: "Gemini Nano not ready"
                    }
                    it.copy(nanoStatus = NanoStatus.NotAvailable(errorMsg))
                }
            }
        }
    }

    fun setCloudAllowed(allowed: Boolean) {
        _uiState.update { it.copy(cloudAllowed = allowed, blockedReason = null) }
    }

    fun setTextInput(text: String) {
        _uiState.update { it.copy(textInput = text, blockedReason = null) }
    }

    fun summarize() {
        val state = _uiState.value
        val nanoReady = state.nanoStatus is NanoStatus.Ready
        val route = chooseRoute(state.textInput, nanoReady, state.cloudAllowed)

        summarizationJob?.cancel()
        summarizationJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isRunning = true,
                    sourceLabel = null,
                    summaryText = "",
                    blockedReason = null,
                    errorMessage = null,
                    ttftMs = null,
                    totalTimeMs = null,
                )
            }

            val startTime = SystemClock.elapsedRealtime()
            var firstPieceTime: Long? = null

            try {
                when (route) {
                    is Route.Blocked -> {
                        _uiState.update { it.copy(isRunning = false, blockedReason = route.why) }
                    }
                    is Route.Cloud -> {
                        _uiState.update { it.copy(sourceLabel = "Cloud · ${route.why}") }
                        summarizeInCloud(state.textInput).collect { piece ->
                            if (firstPieceTime == null) {
                                firstPieceTime = SystemClock.elapsedRealtime() - startTime
                            }
                            _uiState.update {
                                it.copy(
                                    summaryText = it.summaryText + piece,
                                    ttftMs = firstPieceTime,
                                )
                            }
                        }
                        val totalTime = SystemClock.elapsedRealtime() - startTime
                        _uiState.update { it.copy(isRunning = false, totalTimeMs = totalTime) }
                    }
                    is Route.OnDevice -> {
                        summarizeWithFallback(state.textInput, nano, state.cloudAllowed).collect { event ->
                            when (event) {
                                is Event.Source -> {
                                    _uiState.update { it.copy(sourceLabel = event.label) }
                                }
                                is Event.Piece -> {
                                    if (firstPieceTime == null) {
                                        firstPieceTime = SystemClock.elapsedRealtime() - startTime
                                    }
                                    _uiState.update {
                                        it.copy(
                                            summaryText = it.summaryText + event.text,
                                            ttftMs = firstPieceTime,
                                        )
                                    }
                                }
                                is Event.Reset -> {
                                    _uiState.update { it.copy(summaryText = "", ttftMs = null) }
                                    firstPieceTime = null
                                }
                            }
                        }
                        val totalTime = SystemClock.elapsedRealtime() - startTime
                        _uiState.update { it.copy(isRunning = false, totalTimeMs = totalTime) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        errorMessage = e.localizedMessage ?: "Summarization failed",
                    )
                }
            }
        }
    }

    fun cancel() {
        summarizationJob?.cancel()
        _uiState.update { it.copy(isRunning = false) }
    }

    override fun onCleared() {
        super.onCleared()
        nano.close()
    }
}
