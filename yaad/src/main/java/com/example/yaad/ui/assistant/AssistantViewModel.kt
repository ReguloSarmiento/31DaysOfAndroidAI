package com.example.yaad.ui.assistant

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yaad.data.ai.tool.ApprovalGate
import com.example.yaad.data.ai.tool.CreateTask
import com.example.yaad.data.ai.tool.SearchNotes
import com.example.yaad.data.ai.tool.SetReminder
import com.example.yaad.data.ai.tool.ToolRunner
import com.example.yaad.data.ai.tool.askOnce
import com.example.yaad.data.task.TasksDb
import com.example.yaad.data.ai.toAiError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val taskDao = TasksDb.getInstance(application).tasks()
    private val approvalGate = ApprovalGate()
    private val tools = listOf(
        SearchNotes(),
        CreateTask(taskDao),
        SetReminder(application),
    )
    private val toolRunner = ToolRunner(tools) { description ->
        approvalGate.ask(description)
    }

    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            approvalGate.pending.collect { request ->
                _uiState.update { it.copy(pendingApproval = request) }
            }
        }
    }

    fun onEvent(event: AssistantUiEvent) {
        when (event) {
            is AssistantUiEvent.UpdateQuery -> _uiState.update { it.copy(query = event.query) }
            is AssistantUiEvent.SendMessage -> send(event.message)
            is AssistantUiEvent.AllowApproval -> {
                event.request.answer.complete(event.allow)
            }
            AssistantUiEvent.DismissError -> _uiState.update { it.copy(errorMessage = null) }
        }
    }

    private fun send(message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty() || _uiState.value.isWorking) return

        val userMsg = ChatMessage(sender = ChatMessage.Sender.USER, text = trimmed)
        _uiState.update {
            it.copy(
                query = "",
                isWorking = true,
                messages = it.messages + userMsg,
                errorMessage = null,
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val replyText = askOnce(trimmed, toolRunner)
                val assistantMsg = ChatMessage(sender = ChatMessage.Sender.ASSISTANT, text = replyText)
                _uiState.update {
                    it.copy(
                        isWorking = false,
                        messages = it.messages + assistantMsg,
                    )
                }
            } catch (e: Exception) {
                val aiError = e.toAiError()
                _uiState.update {
                    it.copy(
                        isWorking = false,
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
                AssistantViewModel(app)
            }
        }
    }
}
