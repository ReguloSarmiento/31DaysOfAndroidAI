package com.example.yaad.ui.health

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yaad.data.ai.observability.AiCall
import com.example.yaad.data.ai.observability.Outcome
import com.example.yaad.data.ai.observability.globalRecentCalls
import com.example.yaad.data.ai.observability.health
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HealthViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(HealthUiState())
    val uiState: StateFlow<HealthUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val allCalls = globalRecentCalls.all()
            _uiState.update {
                it.copy(
                    calls = allCalls,
                    health = health(allCalls),
                )
            }
        }
    }

    fun onEvent(event: HealthUiEvent) {
        when (event) {
            is HealthUiEvent.FilterFeature -> _uiState.update { it.copy(selectedFeature = event.feature) }
            is HealthUiEvent.SelectCall -> _uiState.update { it.copy(selectedCall = event.call) }
            HealthUiEvent.DismissDetail -> _uiState.update { it.copy(selectedCall = null) }
            HealthUiEvent.Refresh -> refresh()
            HealthUiEvent.SimulateCall -> simulateTelemetry()
        }
    }

    private fun simulateTelemetry() {
        val simulated = AiCall(
            feature = "rag_ask",
            model = "gemini-3.5-flash-lite",
            ms = 450L,
            outcome = Outcome.OK,
            inputTokens = 1200,
            outputTokens = 150,
            cachedTokens = 400,
            usd = 0.00041,
        )
        globalRecentCalls.start("rag_ask").invoke(simulated)
        refresh()
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                HealthViewModel(app)
            }
        }
    }
}
