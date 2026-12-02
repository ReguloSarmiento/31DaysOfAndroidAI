package com.example.a31daysofandroidai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.a31daysofandroidai.data.DefaultGeminiModelRepository
import com.example.a31daysofandroidai.data.GeminiModelRepository
import com.example.a31daysofandroidai.ui.screen.MainUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(val repository: GeminiModelRepository) : ViewModel() {

    private val _mainUiState = MutableStateFlow<MainUiState>(MainUiState.Idle)
    val mainUiState = _mainUiState.asStateFlow()

    fun send(prompt: String) {
        viewModelScope.launch {
            _mainUiState.update { MainUiState.Loading }
            try {
                val response = repository.send(prompt)
                _mainUiState.update {
                    MainUiState.Success(
                        reply = response.reply,
                        totalTokens = response.totalTokens,
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                _mainUiState.update {
                    MainUiState.Error(
                        message = exception.message ?: "Something went wrong"
                    )
                }
            }
        }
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