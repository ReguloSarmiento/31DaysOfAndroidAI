package com.example.yaad.ui.meaninglab

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yaad.data.ai.Embedder
import com.example.yaad.data.ai.dot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel responsible for managing Meaning Lab state, executing embedding inferences,
 * and computing cosine similarity between text inputs.
 */
class MeaningLabViewModel(application: Application) : AndroidViewModel(application) {
    private val embedder = Embedder(Embedder.getModelFile(application), application.cacheDir)

    private val _uiState = MutableStateFlow(
        MeaningLabUiState(modelMissing = !Embedder.getModelFile(application).exists())
    )

    /** Observable UI state stream for the Meaning Lab screen. */
    val uiState: StateFlow<MeaningLabUiState> = _uiState.asStateFlow()

    /** Handles incoming user UI events [event]. */
    fun onEvent(event: MeaningLabUiEvent) {
        when (event) {
            is MeaningLabUiEvent.UpdateTextA -> _uiState.update { it.copy(textA = event.text) }
            is MeaningLabUiEvent.UpdateTextB -> _uiState.update { it.copy(textB = event.text) }
            is MeaningLabUiEvent.Compare -> compare()
            is MeaningLabUiEvent.ToggleSameMeaning -> toggleSameMeaning(event.index, event.same)
        }
    }

    /** Computes vector embeddings for both input texts and calculates their cosine similarity. */
    private fun compare() {
        val state = _uiState.value
        val a = state.textA.trim()
        val b = state.textB.trim()
        if (a.isEmpty() || b.isEmpty() || state.isComparing) return

        val modelFile = Embedder.getModelFile(getApplication())
        if (!modelFile.exists()) {
            _uiState.update { it.copy(modelMissing = true) }
            return
        }

        _uiState.update { it.copy(isComparing = true) }
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val vecA = embedder.forSimilarity(a)
                val vecB = embedder.forSimilarity(b)
                val score = dot(vecA, vecB)
                val item = ComparisonItem(textA = a, textB = b, score = score, sameMeaning = score >= 0.5f)
                _uiState.update {
                    it.copy(
                        latestScore = score,
                        isComparing = false,
                        comparisons = listOf(item) + it.comparisons,
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isComparing = false) }
            }
        }
    }

    /** Toggles the same meaning flag for the comparison record at [index]. */
    private fun toggleSameMeaning(index: Int, same: Boolean) {
        _uiState.update { state ->
            val updated = state.comparisons.mapIndexed { idx, item ->
                if (idx == index) item.copy(sameMeaning = same) else item
            }
            state.copy(comparisons = updated)
        }
    }

    override fun onCleared() {
        viewModelScope.launch(Dispatchers.Default) {
            embedder.close()
        }
    }

    companion object {
        /** ViewModel factory for instantiating [MeaningLabViewModel]. */
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                MeaningLabViewModel(app)
            }
        }
    }
}
