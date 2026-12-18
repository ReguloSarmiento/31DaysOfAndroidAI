package com.example.yaad.ui.ask

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yaad.data.ai.DefaultRagRepository
import com.example.yaad.data.ai.RagRepository
import com.example.yaad.data.ai.toAiError
import com.example.yaad.data.note.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AskViewModel(
    application: Application,
    private val ragRepository: RagRepository = DefaultRagRepository(),
) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(AskUiState())
    val uiState: StateFlow<AskUiState> = _uiState.asStateFlow()

    private var lastFailedQuestion: String? = null

    fun onEvent(
        event: AskUiEvent,
        onOpenNote: (Note) -> Unit = {},
        onSearchInstead: (String) -> Unit = {},
    ) {
        when (event) {
            is AskUiEvent.UpdateQuery -> _uiState.update { it.copy(query = event.query) }
            is AskUiEvent.AskQuestion -> submitQuestion(event.question)
            AskUiEvent.RetryLastQuestion -> lastFailedQuestion?.let { submitQuestion(it) }
            is AskUiEvent.OpenNote -> onOpenNote(event.note)
            is AskUiEvent.SearchInstead -> onSearchInstead(event.query)
            AskUiEvent.DismissError -> _uiState.update { it.copy(errorMessage = null) }
        }
    }

    private fun submitQuestion(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty() || _uiState.value.isWorking) return

        lastFailedQuestion = trimmed
        _uiState.update {
            it.copy(
                query = "",
                isWorking = true,
                stageMessage = "Searching your notes…",
                errorMessage = null,
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val answer = ragRepository.ask(trimmed) { stage, _ ->
                    _uiState.update { it.copy(stageMessage = stage) }
                }
                val newItem = QnAItem(question = trimmed, answer = answer)
                _uiState.update {
                    it.copy(
                        isWorking = false,
                        stageMessage = "",
                        items = it.items + newItem,
                    )
                }
                lastFailedQuestion = null
            } catch (e: Exception) {
                val aiError = e.toAiError()
                _uiState.update {
                    it.copy(
                        isWorking = false,
                        stageMessage = "",
                        query = trimmed,
                        errorMessage = aiError.message,
                    )
                }
            }
        }
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                AskViewModel(app, DefaultRagRepository())
            }
        }
    }
}
