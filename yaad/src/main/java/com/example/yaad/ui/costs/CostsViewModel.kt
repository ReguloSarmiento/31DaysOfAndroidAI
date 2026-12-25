package com.example.yaad.ui.costs

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yaad.data.ai.cost.globalCostMeter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CostsViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(
        CostsUiState(
            spentUsd = globalCostMeter.spentToday(),
            byFeature = globalCostMeter.byFeature(),
            cacheRate = globalCostMeter.cacheRate(),
            calls = globalCostMeter.history().reversed().take(20),
        )
    )
    val uiState: StateFlow<CostsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    spentUsd = globalCostMeter.spentToday(),
                    byFeature = globalCostMeter.byFeature(),
                    cacheRate = globalCostMeter.cacheRate(),
                    calls = globalCostMeter.history().reversed().take(20),
                )
            }
        }
    }

    fun onEvent(event: CostsUiEvent) {
        when (event) {
            is CostsUiEvent.UpdateInrRate -> _uiState.update { it.copy(inrRate = event.rate) }
            is CostsUiEvent.UpdateUsers -> _uiState.update { it.copy(users = event.users) }
            is CostsUiEvent.UpdateQuestionsPerUser -> _uiState.update { it.copy(questionsPerUser = event.questions) }
        }
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                CostsViewModel(app)
            }
        }
    }
}
