package com.example.a31daysofandroidai.ui.router

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.a31daysofandroidai.data.ai.canManuallyRetry
import com.example.a31daysofandroidai.data.ai.toAiError
import com.example.a31daysofandroidai.data.harness.CloudEngine
import com.example.a31daysofandroidai.data.harness.DeviceEngine
import com.example.a31daysofandroidai.data.harness.InferenceEngine
import com.example.a31daysofandroidai.data.localllm.DefaultLocalLlmRepository
import com.example.a31daysofandroidai.data.localllm.LocalLlmRepository
import com.example.a31daysofandroidai.data.router.AiRequest
import com.example.a31daysofandroidai.data.router.CloudPolicy
import com.example.a31daysofandroidai.data.router.DefaultTelemetryRepository
import com.example.a31daysofandroidai.data.router.Event
import com.example.a31daysofandroidai.data.router.Kind
import com.example.a31daysofandroidai.data.router.RouterPreferences
import com.example.a31daysofandroidai.domain.router.AnswerPromptUseCase
import com.example.a31daysofandroidai.domain.router.TelemetryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel responsible for orchestrating hybrid routing requests, managing UI state via UDF,
 * and coordinating between local device engines and cloud engines following Clean Architecture.
 */
class RouterViewModel @JvmOverloads constructor(
    application: Application,
    private val localLlmRepository: LocalLlmRepository = DefaultLocalLlmRepository(application),
    private val telemetryRepository: TelemetryRepository = DefaultTelemetryRepository(application),
    private val cloudEngine: InferenceEngine = CloudEngine(),
    private val routerPreferences: RouterPreferences = RouterPreferences(application),
    private val answerPromptUseCase: AnswerPromptUseCase = AnswerPromptUseCase(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(RouterUiState())
    val uiState: StateFlow<RouterUiState> = _uiState.asStateFlow()

    private var answerJob: Job? = null

    init {
        viewModelScope.launch {
            routerPreferences.cloudPolicyFlow.collect { policy ->
                _uiState.update { it.copy(policy = policy) }
            }
        }
    }

    /**
     * Single entry point for all UI interactions following Unidirectional Data Flow (UDF).
     *
     * @param event The [RouterUiEvent] dispatched from the UI.
     */
    fun onEvent(event: RouterUiEvent) {
        when (event) {
            is RouterUiEvent.SetPolicy -> setPolicy(event.policy)
            is RouterUiEvent.SetTaskKind -> setTaskKind(event.kind)
            is RouterUiEvent.SetPrompt -> setPrompt(event.prompt)
            is RouterUiEvent.SetPrivate -> setPrivate(event.isPrivate)
            is RouterUiEvent.SendRequest -> sendRequest()
            is RouterUiEvent.Reset -> reset()
            is RouterUiEvent.ToggleRouteLog -> toggleRouteLog(event.show)
        }
    }

    private fun setPolicy(policy: CloudPolicy) {
        viewModelScope.launch {
            routerPreferences.setCloudPolicy(policy)
        }
    }

    private fun setTaskKind(kind: Kind) {
        _uiState.update { it.copy(taskKind = kind) }
    }

    private fun setPrompt(prompt: String) {
        _uiState.update { it.copy(prompt = prompt) }
    }

    private fun setPrivate(isPrivate: Boolean) {
        _uiState.update { it.copy(isPrivate = isPrivate) }
    }

    private fun toggleRouteLog(show: Boolean) {
        _uiState.update { it.copy(showRouteLog = show) }
    }

    private fun reset() {
        answerJob?.cancel()
        _uiState.update {
            it.copy(
                isLoading = false,
                sourceLabel = null,
                replyText = "",
                blockedReason = null,
                canRetryError = false,
            )
        }
    }

    private fun sendRequest() {
        val state = _uiState.value
        val prompt = state.prompt.trim()
        if (prompt.isEmpty() || state.isLoading) return

        val context = getApplication<Application>()
        val modelFile = localLlmRepository.getModelFile()
        val deviceReady = modelFile.exists()

        answerJob?.cancel()
        answerJob = viewModelScope.launch(ioDispatcher) {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    sourceLabel = null,
                    replyText = "",
                    blockedReason = null,
                    canRetryError = false,
                )
            }
            try {
                val conditions = telemetryRepository.readConditions(deviceReady, state.policy)
                val request = AiRequest(kind = state.taskKind, prompt = prompt, private = state.isPrivate)
                val deviceEngine: InferenceEngine = DeviceEngine(context, modelFile)

                answerPromptUseCase(
                    req = request,
                    c = conditions,
                    device = deviceEngine,
                    cloud = cloudEngine,
                    onDecision = { decision ->
                        _uiState.update {
                            val newDecisions = (listOf(decision) + it.decisions).take(50)
                            it.copy(decisions = newDecisions)
                        }
                    }
                ).collect { event ->
                    when (event) {
                        is Event.Source -> {
                            _uiState.update { it.copy(sourceLabel = event.label) }
                        }
                        is Event.Piece -> {
                            _uiState.update { it.copy(replyText = it.replyText + event.text) }
                        }
                        is Event.Reset -> {
                            _uiState.update { it.copy(replyText = "") }
                        }
                        is Event.Blocked -> {
                            _uiState.update {
                                it.copy(
                                    blockedReason = event.why,
                                    canRetryError = event.canRetry,
                                    isLoading = false,
                                )
                            }
                        }
                    }
                }
                _uiState.update { it.copy(isLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        blockedReason = e.toAiError().message,
                        canRetryError = e.canManuallyRetry(),
                    )
                }
            }
        }
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                RouterViewModel(
                    application = app,
                    localLlmRepository = DefaultLocalLlmRepository(app),
                    telemetryRepository = DefaultTelemetryRepository(app),
                    cloudEngine = CloudEngine(),
                    routerPreferences = RouterPreferences(app),
                    answerPromptUseCase = AnswerPromptUseCase(),
                )
            }
        }
    }
}
