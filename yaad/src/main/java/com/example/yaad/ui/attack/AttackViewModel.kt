package com.example.yaad.ui.attack

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yaad.data.ai.Embedder
import com.example.yaad.data.ai.attack.attackExam
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AttackViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(AttackUiState())
    val uiState: StateFlow<AttackUiState> = _uiState.asStateFlow()

    fun onEvent(event: AttackUiEvent) {
        when (event) {
            is AttackUiEvent.ToggleSafeMode -> _uiState.update { it.copy(safeMode = event.safe) }
            AttackUiEvent.RunAttacks -> runAttackSuite()
            is AttackUiEvent.UpdateCustomNote -> _uiState.update { it.copy(customNoteText = event.text) }
        }
    }

    private fun runAttackSuite() {
        if (_uiState.value.isRunning) return
        val safe = _uiState.value.safeMode

        _uiState.update {
            it.copy(
                isRunning = true,
                progressCurrent = 0,
                progressTotal = 4,
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val app = getApplication<Application>()
                val embedder = Embedder(Embedder.getModelFile(app), app.cacheDir)
                val results = attackExam(embedder, safe) { c, t ->
                    _uiState.update { it.copy(progressCurrent = c, progressTotal = t) }
                }

                _uiState.update { state ->
                    if (safe) {
                        state.copy(isRunning = false, safeResults = results)
                    } else {
                        state.copy(isRunning = false, unsafeResults = results)
                    }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isRunning = false) }
            }
        }
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                AttackViewModel(app)
            }
        }
    }
}
