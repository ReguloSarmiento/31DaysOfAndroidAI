package com.example.a31daysofandroidai.ui.roast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.a31daysofandroidai.data.roast.DefaultRoastRepository
import com.example.a31daysofandroidai.data.roast.RoastRepository
import com.example.a31daysofandroidai.data.roast.Style
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RoastViewModel(val repository: RoastRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<RoastUiState>(RoastUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun roastCode(code: String, style: Style) {
        if (code.isBlank()) return

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update { RoastUiState.Loading }
            try {
                var accumulated = ""
                repository.roastCode(code, style).collect { chunk ->
                    accumulated += chunk
                    _uiState.update {
                        RoastUiState.Success(result = accumulated, isStreaming = true)
                    }
                }
                if (accumulated.isBlank()) {
                    _uiState.update { RoastUiState.Error("No response received.") }
                } else {
                    _uiState.update {
                        RoastUiState.Success(result = accumulated, isStreaming = false)
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                _uiState.update {
                    RoastUiState.Error(exception.message ?: "Something went wrong")
                }
            }
        }
    }

    fun reset() {
        activeJob?.cancel()
        _uiState.value = RoastUiState.Idle
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                RoastViewModel(repository = DefaultRoastRepository())
            }
        }
    }
}
