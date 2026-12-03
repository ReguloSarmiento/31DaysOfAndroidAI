package com.example.a31daysofandroidai.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.a31daysofandroidai.data.DefaultGeminiModelRepository
import com.example.a31daysofandroidai.data.GeminiModelRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.time.Duration
import kotlin.time.TimeSource

class ChatViewModel(
    val repository: GeminiModelRepository
) : ViewModel() {

    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    private val _isStreaming = MutableStateFlow(false)

    val uiState: StateFlow<ChatUiState> =
        combine(_messages, _isStreaming) { messages, isStreaming ->
            if (messages.isEmpty()) {
                ChatUiState.Idle
            } else {
                ChatUiState.Chat(
                    messages = messages,
                    isStreaming = isStreaming
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = ChatUiState.Idle
        )
    private var activeJob: Job? = null

    fun onEvent(event: ChatScreenEvent) {
        when (event) {
            is ChatScreenEvent.SendMessage -> handleSendMessage(event.text)
            is ChatScreenEvent.CancelGeneration -> handleCancelGeneration()
        }
    }


    private fun handleSendMessage(prompt: String) {
        if (prompt.trim().isEmpty() || _isStreaming.value) return

        val messageUser = Message.User(
            messageId = UUID.randomUUID().toString(),
            prompt = prompt
        )

        val messageGemini = Message.Gemini(
            messageId = UUID.randomUUID().toString(),
            reply = null,
            isStreaming = true
        )

        _messages.update { it + messageUser + messageGemini }

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _isStreaming.value = true
            var ttft: Duration? = null
            var accumulatedReply = ""

            try {
                val tokens = tokenCount(prompt)
                val start = TimeSource.Monotonic.markNow()
                repository.streamContent(prompt).collect { chunk ->
                    if (ttft == null) {
                        ttft = start.elapsedNow()
                    }
                    accumulatedReply += chunk
                    val totalTime = start.elapsedNow()

                    updateGeminiMessage(
                        messageId = messageGemini.messageId,
                        reply = accumulatedReply,
                        tokens = tokens,
                        ttft = ttft,
                        totalTime = totalTime,
                        isStreaming = true,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateGeminiMessage(
                    messageId = messageGemini.messageId,
                    reply = "Error: ${e.message ?: "Something went wrong"}",
                    isStreaming = false,
                    isError = true
                )
            } finally {
                _isStreaming.value = false
            }
        }
    }

    private suspend fun tokenCount(prompt: String): Int {
        return try {
            repository.countTokens(prompt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            0
        }
    }

    private fun updateGeminiMessage(
        messageId: String,
        reply: String,
        tokens: Int? = null,
        ttft: Duration? = null,
        totalTime: Duration? = null,
        isStreaming: Boolean = false,
        isError: Boolean = false
    ) {
        _messages.update { list ->
            list.map { msg ->
                if (msg.messageId == messageId) {
                    Message.Gemini(
                        messageId = messageId,
                        reply = reply,
                        totalTokens = tokens,
                        ttft = ttft,
                        totalTime = totalTime,
                        isStreaming = isStreaming,
                        isError = isError
                    )
                } else {
                    msg
                }
            }
        }
    }


    private fun handleCancelGeneration() {
        activeJob?.cancel()
        activeJob = null
        _isStreaming.value = false
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ChatViewModel(
                    repository = DefaultGeminiModelRepository()
                )
            }
        }
    }
}