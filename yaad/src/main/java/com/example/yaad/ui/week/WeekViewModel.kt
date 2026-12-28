package com.example.yaad.ui.week

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yaad.data.ai.YaadIndexApp
import com.example.yaad.data.ai.cost.globalCostMeter
import com.example.yaad.data.ai.observability.globalRecentCalls
import com.example.yaad.data.ai.tool.SetReminder
import com.example.yaad.data.ai.ui.ActionKind
import com.example.yaad.data.ai.ui.designScreen
import com.example.yaad.data.note.NoteDao
import com.example.yaad.data.task.Task
import com.example.yaad.data.task.TasksDb
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive

class WeekViewModel(
    application: Application,
    private val notesDao: NoteDao = YaadIndexApp.notes,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(WeekUiState())
    val uiState: StateFlow<WeekUiState> = _uiState.asStateFlow()

    init {
        loadScreen("This week")
    }

    fun onEvent(event: WeekUiEvent) {
        when (event) {
            is WeekUiEvent.UpdateRequest -> _uiState.update { it.copy(request = event.request) }
            is WeekUiEvent.DesignScreen -> loadScreen(event.request)
            is WeekUiEvent.SelectAction -> _uiState.update { it.copy(pendingAction = event.action) }
            WeekUiEvent.ConfirmAction -> executePendingAction()
            WeekUiEvent.DismissAction -> _uiState.update { it.copy(pendingAction = null) }
        }
    }

    private fun loadScreen(request: String) {
        _uiState.update { it.copy(isLoading = true, request = request, errorMessage = null) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val notes = notesDao.list()
                val screen = designScreen(request, notes, globalRecentCalls, globalCostMeter)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        screen = screen,
                        fallbackNotes = notes,
                    )
                }
            } catch (e: Exception) {
                val notes = notesDao.list()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        screen = null,
                        fallbackNotes = notes,
                        errorMessage = "Showing your notes instead (${e.message ?: "Error"})",
                    )
                }
            }
        }
    }

    private fun executePendingAction() {
        val action = _uiState.value.pendingAction ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val note = notesDao.byId(action.noteId)
            when (action.kind) {
                ActionKind.ADD_TASK -> {
                    val taskDao = TasksDb.getInstance(app).tasks()
                    taskDao.insert(Task(title = action.label, due = note?.date))
                }
                ActionKind.REMIND_DAY_BEFORE -> {
                    val due = note?.date
                    if (due != null) {
                        val remindTime = LocalDate.parse(due).minusDays(1).atTime(9, 0)
                        val reminderTool = SetReminder(app)
                        reminderTool.run(
                            mapOf(
                                "message" to JsonPrimitive(action.label),
                                "when" to JsonPrimitive(remindTime.toString()),
                            )
                        )
                    }
                }
            }
            _uiState.update { it.copy(pendingAction = null) }
        }
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                WeekViewModel(app)
            }
        }
    }
}
