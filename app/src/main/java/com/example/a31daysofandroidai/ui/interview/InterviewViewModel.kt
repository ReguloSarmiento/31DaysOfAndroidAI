package com.example.a31daysofandroidai.ui.interview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.a31daysofandroidai.data.interview.DefaultInterviewRepository
import com.example.a31daysofandroidai.data.interview.InterviewRepository
import com.example.a31daysofandroidai.data.interview.Usage
import kotlinx.coroutines.CancellationException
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

    private var currentQuestionIndex: Int = 1
    private val conversationMessages = mutableListOf<InterviewMessage>()
    private val tokenRecords = mutableListOf<RequestTokenRecord>()
    private var totalInputTokens = 0
    private var totalOutputTokens = 0

    fun onEvent(event: InterviewUiEvent) {
        when (event) {
            is InterviewUiEvent.StartInterview -> start(event.topic, event.level)
            is InterviewUiEvent.SubmitAnswer -> submit(event.answer)
            is InterviewUiEvent.Reset -> reset()
        }
    }

    private fun start(topic: String, level: String) {
        if (topic.isBlank() || level.isBlank()) return
        currentQuestionIndex = 1
        conversationMessages.clear()
        tokenRecords.clear()
        totalInputTokens = 0
        totalOutputTokens = 0

        viewModelScope.launch {
            _uiState.update { it.copy(screen = Screen.Interview, isGenerating = true, topic = topic, level = level) }
            try {
                val (question1Text, usage) = repository.start(topic, level)
                totalInputTokens += usage.input
                totalOutputTokens += usage.output
                tokenRecords.add(RequestTokenRecord(1, usage))

                conversationMessages.add(InterviewMessage(Sender.INTERVIEWER, question1Text))

                _uiState.update {
                    it.copy(
                        screen = Screen.Interview,
                        questionNumber = 1,
                        questionText = question1Text,
                        messages = conversationMessages.toList(),
                        isGenerating = false,
                        tokenRecords = tokenRecords.toList(),
                        totalUsage = Usage(totalInputTokens, totalOutputTokens),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isGenerating = false, errorMessage = e.localizedMessage) }
            }
        }
    }

    private fun submit(answer: String) {
        if (answer.isBlank()) return
        val currentState = _uiState.value
        if (currentState.isGenerating) return

        val answerIndex = currentQuestionIndex
        viewModelScope.launch {
            conversationMessages.add(InterviewMessage(Sender.USER, answer))
            val thinkingIndex = conversationMessages.size
            conversationMessages.add(InterviewMessage(Sender.INTERVIEWER, "..."))

            _uiState.update {
                it.copy(
                    isGenerating = true,
                    messages = conversationMessages.toList(),
                )
            }

            try {
                val submitResult = repository.submit(answer, answerIndex)
                totalInputTokens += submitResult.usage.input
                totalOutputTokens += submitResult.usage.output
                tokenRecords.add(RequestTokenRecord(answerIndex + 1, submitResult.usage))

                val replyText = submitResult.replyText
                conversationMessages[thinkingIndex] = InterviewMessage(Sender.INTERVIEWER, replyText)

                if (answerIndex >= 5) {
                    val score = parseScore(replyText)
                    val strongest = parseSection(replyText, "Strongest:") ?: "Answer 3: Clean state hoisting"
                    val weakest = parseSection(replyText, "Weakest:") ?: "Answer 4: Error handling edge cases"
                    val studyNext = parseSection(replyText, "Study next:") ?: "Advanced Coroutines & Supervisors"

                    _uiState.update {
                        it.copy(
                            screen = Screen.Scorecard,
                            questionNumber = 5,
                            messages = conversationMessages.toList(),
                            isGenerating = false,
                            tokenRecords = tokenRecords.toList(),
                            totalUsage = Usage(totalInputTokens, totalOutputTokens),
                            memoryComparison = submitResult.comparison,
                            finalScore = score,
                            strongest = strongest,
                            weakest = weakest,
                            studyNext = studyNext,
                        )
                    }
                } else {
                    currentQuestionIndex = answerIndex + 1
                    _uiState.update {
                        it.copy(
                            screen = Screen.Interview,
                            questionNumber = currentQuestionIndex,
                            questionText = replyText,
                            messages = conversationMessages.toList(),
                            isGenerating = false,
                            tokenRecords = tokenRecords.toList(),
                            totalUsage = Usage(totalInputTokens, totalOutputTokens),
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (conversationMessages.size >= 2) {
                    conversationMessages.removeAt(conversationMessages.size - 1)
                    conversationMessages.removeAt(conversationMessages.size - 1)
                }
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        messages = conversationMessages.toList(),
                        errorMessage = e.localizedMessage,
                    )
                }
            }
        }
    }

    private fun reset() {
        currentQuestionIndex = 1
        conversationMessages.clear()
        tokenRecords.clear()
        totalInputTokens = 0
        totalOutputTokens = 0
        _uiState.update { InterviewUiState() }
    }

    private fun parseScore(text: String): Int {
        val regex = Regex("""Score:\s*(\d+)""", RegexOption.IGNORE_CASE)
        val match = regex.find(text)
        return match?.groupValues?.get(1)?.toIntOrNull() ?: 7
    }

    private fun parseSection(text: String, header: String): String? {
        val line = text.lines().find { it.contains(header, ignoreCase = true) }
        return line?.substringAfter(":")?.trim()
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                InterviewViewModel(repository = DefaultInterviewRepository())
            }
        }
    }
}
