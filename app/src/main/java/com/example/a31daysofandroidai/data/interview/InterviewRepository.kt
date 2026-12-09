package com.example.a31daysofandroidai.data.interview

import com.google.firebase.ai.GenerativeModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

data class SubmitResult(
    val replyText: String,
    val usage: Usage,
    val comparison: MemoryComparison? = null,
)

interface InterviewRepository {
    suspend fun start(topic: String, level: String): Pair<String, Usage>
    suspend fun submit(answer: String, questionIndex: Int): SubmitResult
    fun reset()
}

class DefaultInterviewRepository(
    private val modelFactory: (topic: String, level: String) -> GenerativeModel = ::modelFor
) : InterviewRepository {
    @Volatile
    private var interview: Interview? = null

    companion object {
        private const val INITIAL_PROMPT = "I'm ready. Ask question 1."
    }

    override suspend fun start(topic: String, level: String): Pair<String, Usage> = withContext(Dispatchers.IO) {
        val newInterview = Interview(modelFactory(topic, level))

        val response = newInterview.ask(INITIAL_PROMPT, Memory.FULL)
        val questionText = response.text ?: throw IllegalStateException("Failed to get initial question")
        val usage = response.usage()

        // Commit session and history only after a successful response
        newInterview.remember(INITIAL_PROMPT, response)
        interview = newInterview

        Pair(questionText, usage)
    }

    override suspend fun submit(answer: String, questionIndex: Int): SubmitResult = withContext(Dispatchers.IO) {
        val currentInterview = interview ?: throw IllegalStateException("Interview has not been started.")
        val userPrompt = "Answer $questionIndex of $TOTAL_INTERVIEW_QUESTIONS: $answer"

        if (questionIndex >= TOTAL_INTERVIEW_QUESTIONS) {
            coroutineScope {
                val fullDeferred = async { currentInterview.ask(userPrompt, Memory.FULL) }
                val last3Deferred = async {
                    try {
                        currentInterview.ask(userPrompt, Memory.LAST_3)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                }

                val responseFull = fullDeferred.await()
                val fullText = responseFull.text ?: throw IllegalStateException("Failed to get response from model")
                val fullUsage = responseFull.usage()

                val responseLast3 = last3Deferred.await()
                val last3Text = responseLast3?.text.orEmpty()
                val last3Usage = responseLast3?.usage() ?: Usage(0, 0)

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
            }
        } else {
            val response = currentInterview.ask(userPrompt, Memory.FULL)
            val replyText = response.text ?: throw IllegalStateException("Failed to get response from model")
            val usage = response.usage()

            currentInterview.remember(userPrompt, response)

            SubmitResult(
                replyText = replyText,
                usage = usage,
            )
        }
    }

    override fun reset() {
        interview = null
    }
}
