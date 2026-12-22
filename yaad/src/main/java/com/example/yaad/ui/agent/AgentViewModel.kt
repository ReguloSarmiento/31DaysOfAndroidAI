package com.example.yaad.ui.agent

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yaad.data.ai.agent.Agent
import com.example.yaad.data.ai.agent.Step
import com.example.yaad.data.ai.tool.ApprovalGate
import com.example.yaad.data.ai.tool.Memory
import com.example.yaad.data.ai.tool.newAgent
import com.example.yaad.data.task.TasksDb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AgentViewModel(application: Application) : AndroidViewModel(application) {
    private val taskDao = TasksDb.getInstance(application).tasks()
    private val memory = Memory(application)
    private val approvalGate = ApprovalGate()

    private var activeJob: Job? = null
    private var currentAgent: Agent? = null

    private val _uiState = MutableStateFlow(AgentUiState())
    val uiState: StateFlow<AgentUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            approvalGate.pending.collect { req ->
                _uiState.update { it.copy(pendingApproval = req) }
            }
        }
    }

    fun onEvent(event: AgentUiEvent) {
        when (event) {
            is AgentUiEvent.UpdateGoal -> _uiState.update { it.copy(goal = event.goal) }
            is AgentUiEvent.StartAgent -> startAgent(event.goal)
            AgentUiEvent.StopAgent -> stopAgent()
            is AgentUiEvent.AllowApproval -> event.request.answer.complete(event.allow)
            AgentUiEvent.Clear -> reset()
        }
    }

    private fun startAgent(goal: String) {
        val trimmed = goal.trim()
        if (trimmed.isEmpty() || _uiState.value.isRunning) return

        _uiState.update {
            AgentUiState(
                goal = "",
                isRunning = true,
                plan = emptyList(),
                steps = emptyList(),
            )
        }

        val agent = newAgent(
            context = getApplication(),
            tasks = taskDao,
            memory = memory,
            gate = approvalGate,
            onPlan = { steps ->
                _uiState.update { it.copy(plan = steps) }
            }
        )
        currentAgent = agent

        activeJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                agent.run(trimmed).collect { step ->
                    _uiState.update { state ->
                        when (step) {
                            is Step.Answer -> state.copy(isRunning = false, finalAnswer = step, steps = state.steps + step)
                            is Step.Stopped -> state.copy(isRunning = false, stoppedReason = step.why, steps = state.steps + step)
                            else -> state.copy(steps = state.steps + step)
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isRunning = false, stoppedReason = e.message ?: "Agent failed") }
            }
        }
    }

    private fun stopAgent() {
        activeJob?.cancel()
        _uiState.update { it.copy(isRunning = false, stoppedReason = "Stopped by user") }
    }

    private fun reset() {
        activeJob?.cancel()
        _uiState.update { AgentUiState() }
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                AgentViewModel(app)
            }
        }
    }
}
