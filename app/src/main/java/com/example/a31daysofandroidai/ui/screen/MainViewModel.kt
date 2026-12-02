package com.example.a31daysofandroidai.ui.screen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.a31daysofandroidai.data.DefaultGeminiModelRepository
import com.example.a31daysofandroidai.data.GeminiModelRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEmpty
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Duration
import kotlin.time.TimeSource

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    val repository: GeminiModelRepository
) : ViewModel() {

    private val actions = MutableSharedFlow<Action>(extraBufferCapacity = 1)
    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    val mainUiState: StateFlow<MainUiState> = actions
        .flatMapLatest { action -> // New prompt starts, and the previous one is cancelled immediately
            when (action) {
                is Action.Prompt -> flow {
                    _isStreaming.value = true
                    try {
                        emitAll(streamResponse(action.text))
                    } finally {
                        _isStreaming.value = false
                    }
                }

                is Action.Cancel -> flow {
                    _isStreaming.value = false
                    emit(MainUiState.Idle)
                } // Cancels active stream and resets state
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = MainUiState.Idle,
        )

    fun send(prompt: String) {
        if (prompt.trim().isEmpty()) return
        actions.tryEmit(Action.Prompt(prompt))
    }

    fun cancel() {
        actions.tryEmit(Action.Cancel)
    }

    private fun streamResponse(prompt: String): Flow<MainUiState> {
        val start = TimeSource.Monotonic.markNow()
        var ttft: Duration? = null

        return combine<String, Int, MainUiState>(
            repository.streamContent(prompt)
                .runningReduce { full, chunk ->
                    if (ttft == null) {
                        ttft = start.elapsedNow() // Record the time when the first chunk arrives.
                    }
                    full + chunk
                },
            tokenCount(prompt),
        ) { reply, tokens ->
            val totalTime = start.elapsedNow() // Record the time when the flow completes.
            MainUiState.Success(
                reply = reply,
                totalTokens = tokens,
                ttft = ttft,
                totalTime = totalTime
            )
        }
            .onEmpty { emit(MainUiState.Error("No response received")) }
            .onStart { emit(MainUiState.Loading) }
            .catch { emit(MainUiState.Error(it.message ?: "Something went wrong")) }
    }

    private fun tokenCount(prompt: String): Flow<Int> = flow {
        emit(
            try {
                repository.countTokens(prompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                0
            }
        )
    }


    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MainViewModel(
                    repository = DefaultGeminiModelRepository()
                )
            }
        }
    }
}