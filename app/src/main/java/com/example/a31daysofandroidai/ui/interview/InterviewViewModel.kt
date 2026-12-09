package com.example.a31daysofandroidai.ui.interview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.a31daysofandroidai.data.interview.DefaultInterviewRepository
import com.example.a31daysofandroidai.data.interview.InterviewRepository
import com.example.a31daysofandroidai.data.interview.TOTAL_INTERVIEW_QUESTIONS
import com.example.a31daysofandroidai.data.interview.Usage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class InterviewViewModel(
    private val repository: InterviewRepository = DefaultInterviewRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(InterviewUiState())
    val uiState: StateFlow<InterviewUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun onEvent(event: InterviewUiEvent) {
        when (event) {
            is InterviewUiEvent.SelectTopic -> {
                if (!_uiState.value.isGenerating) {
                    _uiState.update { it.copy(topic = event.topic, errorMessage = null) }
                }
            }

            is InterviewUiEvent.SelectLevel -> {
                if (!_uiState.value.isGenerating) {
                    _uiState.update { it.copy(level = event.level, errorMessage = null) }
                }
            }

            is InterviewUiEvent.StartInterview -> start()
            is InterviewUiEvent.SubmitAnswer -> submit(event.answer)
            is InterviewUiEvent.DismissError -> _uiState.update { it.copy(errorMessage = null) }
            is InterviewUiEvent.Reset -> reset()
        }
    }

    private fun start() {
        val currentState = _uiState.value
        val topic = currentState.topic.trim()
        val level = currentState.level.trim()
        if (topic.isEmpty() || level.isEmpty() || currentState.isGenerating) return

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGenerating = true,
                    errorMessage = null,
                )
            }
            try {
                val (question1Text, usage) = repository.start(topic, level)
                _uiState.update { state ->
                    state.copy(
                        screen = Screen.Interview,
                        questionNumber = 1,
                        messages = listOf(
                            InterviewMessage(
                                sender = Sender.INTERVIEWER,
                                text = question1Text,
                            )
                        ),
                        isGenerating = false,
                        tokenRecords = listOf(usage),
                        totalUsage = usage,
                        errorMessage = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = e.localizedMessage ?: "Failed to start interview",
                    )
                }
            }
        }
    }

    private fun submit(answer: String) {
        val cleanAnswer = answer.trim()
        val currentState = _uiState.value
        if (cleanAnswer.isEmpty() || currentState.isGenerating) return

        val answerIndex = currentState.questionNumber
        val userMessage = InterviewMessage(sender = Sender.USER, text = cleanAnswer)
        val thinkingMessage = InterviewMessage(sender = Sender.INTERVIEWER, isThinking = true)

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isGenerating = true,
                    messages = state.messages + userMessage + thinkingMessage,
                    errorMessage = null,
                )
            }

            try {
                val submitResult = repository.submit(cleanAnswer, answerIndex)
                val replyText = submitResult.replyText

                _uiState.update { state ->
                    val updatedMessages = state.messages.map { msg ->
                        if (msg.id == thinkingMessage.id) {
                            msg.copy(text = replyText, isThinking = false)
                        } else {
                            msg
                        }
                    }
                    val updatedRecords = state.tokenRecords + submitResult.usage
                    val updatedUsage = Usage(
                        input = state.totalUsage.input + submitResult.usage.input,
                        output = state.totalUsage.output + submitResult.usage.output,
                    )

                    if (answerIndex >= TOTAL_INTERVIEW_QUESTIONS) {
                        val parsed = parseScorecard(replyText)
                        state.copy(
                            screen = Screen.Scorecard,
                            questionNumber = TOTAL_INTERVIEW_QUESTIONS,
                            messages = updatedMessages,
                            isGenerating = false,
                            tokenRecords = updatedRecords,
                            totalUsage = updatedUsage,
                            memoryComparison = submitResult.comparison,
                            finalScore = parsed.score,
                            strongest = parsed.strongest,
                            weakest = parsed.weakest,
                            studyNext = parsed.studyNext,
                            rawScorecardSummary = replyText,
                        )
                    } else {
                        state.copy(
                            screen = Screen.Interview,
                            questionNumber = answerIndex + 1,
                            messages = updatedMessages,
                            isGenerating = false,
                            tokenRecords = updatedRecords,
                            totalUsage = updatedUsage,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        isGenerating = false,
                        messages = state.messages.filterNot {
                            it.id == userMessage.id || it.id == thinkingMessage.id
                        },
                        errorMessage = e.localizedMessage ?: "Failed to submit answer",
                    )
                }
            }
        }
    }

    private fun reset() {
        activeJob?.cancel()
        activeJob = null
        repository.reset()
        _uiState.value = InterviewUiState()
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                InterviewViewModel(repository = DefaultInterviewRepository())
            }
        }
    }
}
