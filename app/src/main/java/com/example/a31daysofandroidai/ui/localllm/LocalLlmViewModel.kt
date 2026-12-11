package com.example.a31daysofandroidai.ui.localllm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.a31daysofandroidai.data.localllm.DefaultLocalLlmRepository
import com.example.a31daysofandroidai.data.localllm.LocalLlmRepository
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LocalLlmViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: LocalLlmRepository = DefaultLocalLlmRepository(application),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(LocalLlmUiState())
    val uiState: StateFlow<LocalLlmUiState> = _uiState.asStateFlow()

    private var streamingJob: Job? = null
    private var loadJob: Job? = null

    init {
        loadModel()
    }

    fun loadModel() {
        val modelFile = repository.getModelFile()
        if (!modelFile.exists()) {
            _uiState.update {
                it.copy(
                    loadStatus = ModelLoadStatus.Error(
                        message = "Model file not found at ${modelFile.absolutePath}",
                        isMissingFile = true,
                    )
                )
            }
            return
        }

        loadJob?.cancel()
        loadJob = viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(loadStatus = ModelLoadStatus.Loading, errorMessage = null) }
            val result = repository.loadModel()
            _uiState.update { state ->
                result.fold(
                    onSuccess = { loadTimeMs ->
                        state.copy(
                            loadStatus = ModelLoadStatus.Loaded(
                                backend = repository.getBackend(),
                                loadTimeMs = loadTimeMs,
                            )
                        )
                    },
                    onFailure = { error ->
                        state.copy(
                            loadStatus = ModelLoadStatus.Error(
                                message = error.localizedMessage ?: "Failed to load model on GPU or CPU",
                                isMissingFile = false,
                            )
                        )
                    }
                )
            }
        }
    }

    fun setInputText(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun sendMessage() {
        val text = _uiState.value.inputText.trim()
        if (text.isEmpty() || _uiState.value.isStreaming || _uiState.value.loadStatus !is ModelLoadStatus.Loaded) {
            return
        }

        val userMsgId = UUID.randomUUID().toString()
        val modelMsgId = UUID.randomUUID().toString()

        val userMessage = ChatMessage(id = userMsgId, sender = Sender.USER, text = text)
        val modelMessagePlaceholder = ChatMessage(id = modelMsgId, sender = Sender.MODEL, text = "")

        _uiState.update {
            it.copy(
                inputText = "",
                isStreaming = true,
                errorMessage = null,
                messages = it.messages + userMessage + modelMessagePlaceholder,
            )
        }

        streamingJob?.cancel()
        streamingJob = viewModelScope.launch(ioDispatcher) {
            try {
                val stats = repository.sendMeasured(text) { piece ->
                    _uiState.update { state ->
                        val updatedMessages = state.messages.map { msg ->
                            if (msg.id == modelMsgId) {
                                msg.copy(text = msg.text + piece)
                            } else {
                                msg
                            }
                        }
                        state.copy(messages = updatedMessages)
                    }
                }

                _uiState.update { state ->
                    val updatedMessages = state.messages.map { msg ->
                        if (msg.id == modelMsgId) {
                            msg.copy(stats = stats)
                        } else {
                            msg
                        }
                    }
                    state.copy(messages = updatedMessages, isStreaming = false)
                }
            } catch (_: CancellationException) {
                _uiState.update { state ->
                    val updatedMessages = state.messages.map { msg ->
                        if (msg.id == modelMsgId && msg.text.isBlank()) {
                            msg.copy(text = "[Generation stopped]")
                        } else {
                            msg
                        }
                    }
                    state.copy(isStreaming = false, messages = updatedMessages)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isStreaming = false,
                        errorMessage = e.localizedMessage ?: "Failed to generate reply",
                    )
                }
            }
        }
    }

    fun stopStreaming() {
        streamingJob?.cancel()
    }

    fun newChat() {
        streamingJob?.cancel()
        viewModelScope.launch(ioDispatcher) {
            runCatching { repository.newChat() }
            _uiState.update {
                it.copy(
                    messages = emptyList(),
                    isStreaming = false,
                    errorMessage = null,
                )
            }
        }
    }

    override fun onCleared() {
        streamingJob?.cancel()
        loadJob?.cancel()
        repository.close()
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                LocalLlmViewModel(application = app)
            }
        }
    }
}
