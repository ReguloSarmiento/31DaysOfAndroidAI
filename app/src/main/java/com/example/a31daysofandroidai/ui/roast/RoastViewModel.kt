package com.example.a31daysofandroidai.ui.roast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.a31daysofandroidai.data.ai.NO_INTERNET_MESSAGE
import com.example.a31daysofandroidai.data.ai.canManuallyRetry
import com.example.a31daysofandroidai.data.ai.isOnline
import com.example.a31daysofandroidai.data.ai.toAiError
import com.example.a31daysofandroidai.data.roast.DefaultRoastRepository
import com.example.a31daysofandroidai.data.roast.RoastRepository
import com.example.a31daysofandroidai.data.roast.Style
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RoastViewModel(
    val repository: RoastRepository,
    private val isOnline: () -> Boolean = { true },
) : ViewModel() {

    private val _uiState = MutableStateFlow<RoastUiState>(RoastUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var lastCode: String? = null
    private var lastStyle: Style? = null

    fun roastCode(code: String, style: Style) {
        val current = _uiState.value
        val isBusy = current is RoastUiState.Loading || (current as? RoastUiState.Success)?.isStreaming == true
        if (code.isBlank() || isBusy) return

        lastCode = code
        lastStyle = style

        if (!isOnline()) {
            _uiState.value = RoastUiState.Error(
                message = NO_INTERNET_MESSAGE,
                canRetry = true,
            )
            return
        }

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update { RoastUiState.Loading }
            var accumulated = ""
            try {
                repository.roastCode(code, style).collect { chunk ->
                    accumulated += chunk
                    _uiState.update {
                        RoastUiState.Success(result = accumulated, isStreaming = true)
                    }
                }
                if (accumulated.isBlank()) {
                    _uiState.update {
                        RoastUiState.Error(
                            message = "The AI stopped early. Try again.",
                            canRetry = true,
                        )
                    }
                } else {
                    _uiState.update {
                        RoastUiState.Success(result = accumulated, isStreaming = false)
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                _uiState.update {
                    RoastUiState.Error(
                        message = exception.toAiError().message,
                        canRetry = exception.canManuallyRetry(),
                    )
                }
            }
        }
    }

    fun retry() {
        val code = lastCode ?: return
        val style = lastStyle ?: return
        roastCode(code, style)
    }

    fun reset() {
        activeJob?.cancel()
        _uiState.value = RoastUiState.Idle
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                RoastViewModel(
                    repository = DefaultRoastRepository(),
                    isOnline = { app?.isOnline() ?: true },
                )
            }
        }
    }
}
