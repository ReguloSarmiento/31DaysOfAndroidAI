package com.example.a31daysofandroidai.data.interview

import com.example.a31daysofandroidai.ui.interview.MemoryComparison
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SubmitResult(
    val replyText: String,
    val usage: Usage,
    val comparison: MemoryComparison? = null,
)

interface InterviewRepository {
    suspend fun start(topic: String, level: String): Pair<String, Usage>
    suspend fun submit(answer: String, questionIndex: Int): SubmitResult
}

class DefaultInterviewRepository : InterviewRepository {
    private var interview: Interview? = null

    companion object {
        private const val TOTAL_QUESTIONS = 5
        private const val INITIAL_PROMPT = "I'm ready. Ask question 1."
    }

    override suspend fun start(topic: String, level: String): Pair<String, Usage> = withContext(Dispatchers.IO) {
        val newInterview = Interview(modelFor(topic, level))
        interview = newInterview

        val response = newInterview.ask(INITIAL_PROMPT, Memory.FULL)
        val questionText = response.text ?: throw IllegalStateException("Failed to get initial question")
        val usage = response.usage()

        // Remember only after success
        newInterview.remember(INITIAL_PROMPT, response)

        Pair(questionText, usage)
    }

    override suspend fun submit(answer: String, questionIndex: Int): SubmitResult = withContext(Dispatchers.IO) {
        val currentInterview = interview ?: throw IllegalStateException("Interview has not been started.")
        val userPrompt = "Answer $questionIndex of $TOTAL_QUESTIONS: $answer"

        if (questionIndex == TOTAL_QUESTIONS) {
            // For final answer, call ask() once with Memory.FULL and once with Memory.LAST_3
            val responseFull = currentInterview.ask(userPrompt, Memory.FULL)
            val responseLast3 = currentInterview.ask(userPrompt, Memory.LAST_3)

            val fullText = responseFull.text ?: ""
            val last3Text = responseLast3.text ?: ""
            val fullUsage = responseFull.usage()
            val last3Usage = responseLast3.usage()

            // Remember after successful reply
            currentInterview.remember(userPrompt, responseFull)

            SubmitResult(
                replyText = fullText,
                usage = fullUsage,
                comparison = MemoryComparison(
                    fullMemoryResponse = fullText,
                    fullMemoryUsage = fullUsage,
                    last3Response = last3Text,
                    last3Usage = last3Usage,
                )
            )
        } else {
            val response = currentInterview.ask(userPrompt, Memory.FULL)
            val replyText = response.text ?: throw IllegalStateException("Failed to get response from model")
            val usage = response.usage()

            // CRITICAL: Call remember() ONLY after a successful reply
            currentInterview.remember(userPrompt, response)

            SubmitResult(
                replyText = replyText,
                usage = usage,
            )
        }
    }
}
