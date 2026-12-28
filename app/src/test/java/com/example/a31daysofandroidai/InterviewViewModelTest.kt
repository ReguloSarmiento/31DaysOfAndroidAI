package com.example.a31daysofandroidai

import com.example.a31daysofandroidai.data.interview.InterviewRepository
import com.example.a31daysofandroidai.data.interview.MemoryComparison
import com.example.a31daysofandroidai.data.interview.SubmitResult
import com.example.a31daysofandroidai.data.interview.TOTAL_INTERVIEW_QUESTIONS
import com.example.a31daysofandroidai.data.interview.Usage
import com.example.a31daysofandroidai.ui.interview.InterviewUiEvent
import com.example.a31daysofandroidai.ui.interview.InterviewViewModel
import com.example.a31daysofandroidai.ui.interview.Screen
import com.example.a31daysofandroidai.ui.interview.Sender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InterviewViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startInterview_success_transitionsToInterviewAndAddsFirstQuestion() = runTest {
        val fakeRepo = FakeInterviewRepository()
        val viewModel = InterviewViewModel(fakeRepo)

        viewModel.onEvent(InterviewUiEvent.SelectTopic("Compose"))
        viewModel.onEvent(InterviewUiEvent.SelectLevel("Mid"))
        viewModel.onEvent(InterviewUiEvent.StartInterview)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(Screen.Interview, state.screen)
        assertEquals("Compose", state.topic)
        assertEquals("Mid", state.level)
        assertEquals(1, state.questionNumber)
        assertFalse(state.isGenerating)
        assertNull(state.errorMessage)
        assertEquals(1, state.messages.size)
        assertEquals(Sender.INTERVIEWER, state.messages.first().sender)
        assertEquals("Question 1?", state.messages.first().text)
        assertEquals(Usage(100, 20), state.totalUsage)
    }

    @Test
    fun startInterview_failure_staysOnSetupAndSetsErrorMessage() = runTest {
        val fakeRepo = FakeInterviewRepository(failOnStart = true)
        val viewModel = InterviewViewModel(fakeRepo)

        viewModel.onEvent(InterviewUiEvent.StartInterview)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(Screen.Setup, state.screen)
        assertFalse(state.isGenerating)
        assertEquals("Something went wrong. Tap Retry.", state.errorMessage)
        assertTrue(state.messages.isEmpty())
    }

    @Test
    fun submitAnswer_blankAnswer_isIgnored() = runTest {
        val fakeRepo = FakeInterviewRepository()
        val viewModel = InterviewViewModel(fakeRepo)

        viewModel.onEvent(InterviewUiEvent.StartInterview)
        advanceUntilIdle()

        viewModel.onEvent(InterviewUiEvent.SubmitAnswer("   "))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.messages.size)
        assertEquals(1, state.questionNumber)
        assertEquals(0, fakeRepo.submitCalls)
    }

    @Test
    fun submitAnswer_failure_rollsBackOptimisticMessagesAndSetsError() = runTest {
        val fakeRepo = FakeInterviewRepository(failOnSubmit = true)
        val viewModel = InterviewViewModel(fakeRepo)

        viewModel.onEvent(InterviewUiEvent.StartInterview)
        advanceUntilIdle()

        viewModel.onEvent(InterviewUiEvent.SubmitAnswer("My answer"))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(Screen.Interview, state.screen)
        assertEquals(1, state.questionNumber)
        assertEquals(1, state.messages.size)
        assertFalse(state.isGenerating)
        assertEquals("Something went wrong. Tap Retry.", state.errorMessage)
    }

    @Test
    fun submitAllFiveAnswers_transitionsToScorecardWithParsedValuesAndMemoryComparison() = runTest {
        val fakeRepo = FakeInterviewRepository()
        val viewModel = InterviewViewModel(fakeRepo)

        viewModel.onEvent(InterviewUiEvent.StartInterview)
        advanceUntilIdle()

        repeat(TOTAL_INTERVIEW_QUESTIONS) { index ->
            viewModel.onEvent(InterviewUiEvent.SubmitAnswer("  Answer ${index + 1}  "))
            advanceUntilIdle()
        }

        val state = viewModel.uiState.value
        assertEquals(Screen.Scorecard, state.screen)
        assertEquals(TOTAL_INTERVIEW_QUESTIONS, state.questionNumber)
        assertEquals(8, state.finalScore)
        assertEquals("Answer 2 had clear examples.", state.strongest)
        assertEquals("Answer 4 missed edge cases.", state.weakest)
        assertEquals("Testing state holders", state.studyNext)
        assertNotNull(state.memoryComparison)
        assertEquals(TOTAL_INTERVIEW_QUESTIONS + 1, state.tokenRecords.size)
        assertEquals("Answer 1", state.messages[1].text)
    }

    @Test
    fun reset_clearsStateAndResetsRepository() = runTest {
        val fakeRepo = FakeInterviewRepository()
        val viewModel = InterviewViewModel(fakeRepo)

        viewModel.onEvent(InterviewUiEvent.StartInterview)
        advanceUntilIdle()

        viewModel.onEvent(InterviewUiEvent.Reset)

        val state = viewModel.uiState.value
        assertEquals(Screen.Setup, state.screen)
        assertTrue(state.messages.isEmpty())
        assertTrue(fakeRepo.wasReset)
    }

    private class FakeInterviewRepository(
        private val failOnStart: Boolean = false,
        private val failOnSubmit: Boolean = false,
    ) : InterviewRepository {
        var submitCalls = 0
        var wasReset = false

        override suspend fun start(topic: String, level: String): Pair<String, Usage> {
            if (failOnStart) throw IllegalStateException("Network unavailable")
            return "Question 1?" to Usage(100, 20)
        }

        override suspend fun submit(answer: String, questionIndex: Int): SubmitResult {
            submitCalls++
            if (failOnSubmit) throw IllegalStateException("Submit failed")

            return if (questionIndex >= TOTAL_INTERVIEW_QUESTIONS) {
                val finalReply = """
                    Score: 8/10
                    Strongest: Answer 2 had clear examples.
                    Weakest: Answer 4 missed edge cases.
                    Study next: Testing state holders
                """.trimIndent()
                SubmitResult(
                    replyText = finalReply,
                    usage = Usage(200, 50),
                    comparison = MemoryComparison(
                        fullMemoryResponse = finalReply,
                        fullMemoryUsage = Usage(200, 50),
                        last3Response = "Score: 6/10",
                        last3Usage = Usage(120, 40),
                    ),
                )
            } else {
                SubmitResult(
                    replyText = "Question ${questionIndex + 1}?",
                    usage = Usage(150, 30),
                )
            }
        }

        override fun reset() {
            wasReset = true
        }
    }
}
