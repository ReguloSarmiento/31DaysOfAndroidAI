package com.example.a31daysofandroidai.ui.sampling

import androidx.lifecycle.ViewModel
import com.example.a31daysofandroidai.data.sampling.pick
import com.example.a31daysofandroidai.data.sampling.probabilities
import com.example.a31daysofandroidai.data.sampling.scores
import com.example.a31daysofandroidai.data.sampling.shortlist
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SamplingViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(
        buildState(temperature = 1.0, topK = scores.size, topP = 1.0)
    )
    val uiState: StateFlow<SamplingUiState> = _uiState.asStateFlow()

    fun onTemperatureChange(temperature: Double) {
        val clamped = temperature.coerceIn(0.1, 2.0)
        _uiState.update { current ->
            buildState(clamped, current.topK, current.topP, current.pickCounts)
        }
    }

    fun onTopKChange(topK: Int) {
        val clamped = topK.coerceIn(1, scores.size)
        _uiState.update { current ->
            buildState(current.temperature, clamped, current.topP, current.pickCounts)
        }
    }

    fun onTopPChange(topP: Double) {
        val clamped = topP.coerceIn(0.1, 1.0)
        _uiState.update { current ->
            buildState(current.temperature, current.topK, clamped, current.pickCounts)
        }
    }

    fun pickTwentyWords() {
        val current = _uiState.value
        val activePool = shortlist(
            words = probabilities(scores, current.temperature),
            topK = current.topK,
            topP = current.topP,
        )
        val counts = (1..20)
            .map { pick(activePool) }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        _uiState.update { it.copy(pickCounts = counts) }
    }

    private fun buildState(
        temperature: Double,
        topK: Int,
        topP: Double,
        pickCounts: List<Pair<String, Int>> = emptyList(),
    ): SamplingUiState {
        val allWords = probabilities(scores, temperature)
        val keptByWord = shortlist(allWords, topK, topP).toMap()
        val bars = allWords.map { (word, rawProbability) ->
            val rescaled = keptByWord[word]
            WordProbability(
                word = word,
                probability = rescaled ?: rawProbability,
                isIncluded = rescaled != null,
            )
        }
        return SamplingUiState(
            temperature = temperature,
            topK = topK,
            topP = topP,
            words = bars,
            pickCounts = pickCounts,
        )
    }
}
