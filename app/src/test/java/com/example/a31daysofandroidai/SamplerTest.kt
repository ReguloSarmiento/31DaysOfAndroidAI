package com.example.a31daysofandroidai

import com.example.a31daysofandroidai.ui.sampling.SamplingViewModel
import com.example.a31daysofandroidai.data.sampling.pick
import com.example.a31daysofandroidai.data.sampling.probabilities
import com.example.a31daysofandroidai.data.sampling.scores
import com.example.a31daysofandroidai.data.sampling.shortlist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SamplerTest {

    @Test
    fun probabilities_addUpToOne() {
        listOf(0.1, 0.5, 1.0, 2.0).forEach { temperature ->
            val probs = probabilities(scores, temperature)
            assertEquals(1.0, probs.sumOf { it.second }, 1e-9)
        }
    }

    @Test
    fun topKOne_alwaysPicksFlexible() {
        val probs = probabilities(scores, temperature = 1.0)
        val shortlisted = shortlist(probs, topK = 1, topP = 1.0)

        repeat(100) {
            assertEquals("flexible", pick(shortlisted))
        }
    }

    @Test
    fun viewModel_topKOne_greysOutOtherWordsAndPicksTwentyFlexible() {
        val viewModel = SamplingViewModel()

        viewModel.onTopKChange(1)
        viewModel.pickTwentyWords()

        val state = viewModel.uiState.value
        assertEquals(1, state.topK)
        assertTrue(state.words.first { it.word == "flexible" }.isIncluded)
        assertTrue(state.words.filter { it.word != "flexible" }.all { !it.isIncluded })
        assertFalse(state.pickCounts.isEmpty())
        assertEquals(listOf("flexible" to 20), state.pickCounts)
    }
}
