package com.example.a31daysofandroidai.data.interview

import com.example.a31daysofandroidai.data.ai.defaultRequestOptions
import com.example.a31daysofandroidai.data.ai.withRetry
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content

const val TOTAL_INTERVIEW_QUESTIONS = 5

data class Usage(val input: Int, val output: Int) {
    // gemini-3.5-flash-lite, paid tier, December 2026
    val usd get() = (input * 0.30 + output * 2.50) / 1_000_000
}

data class MemoryComparison(
    val fullMemoryResponse: String,
    val fullMemoryUsage: Usage,
    val last3Response: String,
    val last3Usage: Usage,
)

fun GenerateContentResponse.usage() = Usage(
    input = usageMetadata?.promptTokenCount ?: 0,
    output = (usageMetadata?.candidatesTokenCount ?: 0) +
        (usageMetadata?.thoughtsTokenCount ?: 0),
)

fun interviewer(topic: String, level: String) = """
    You are a senior Android interviewer and mentor: calm, fair, and educational.
    Topic: $topic. Level: $level.
    Rules:
    - Ask one question at a time, under 40 words.
    - Build on my earlier answers. If one was vague, incomplete, or incorrect, provide a clear explanation of the correct concept and ideal answer so I can learn, before asking the next question or concluding.
    - The app labels my answers, for example "Answer 2 of $TOTAL_INTERVIEW_QUESTIONS".
    - After "Answer $TOTAL_INTERVIEW_QUESTIONS of $TOTAL_INTERVIEW_QUESTIONS", stop asking and write only this:
      Score: n/10
      Strongest: the answer number and why, in one line
      Weakest: the answer number and why, with the correct explanation/solution in one line
      Study next: one topic
    - Judge only the answers you can see. Name any that are missing.
""".trimIndent()

fun modelFor(topic: String, level: String): GenerativeModel =
    Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = content { text(interviewer(topic, level)) },
            requestOptions = defaultRequestOptions(),
        )

enum class Memory { FULL, LAST_3 }

class Interview(private val model: GenerativeModel) {
    private val history = mutableListOf<Content>()

    fun visibleHistory(memory: Memory): List<Content> = when (memory) {
        Memory.FULL -> history.toList()
        Memory.LAST_3 -> history.takeLast(6) // 3 user messages + 3 model replies
    }

    suspend fun ask(message: String, memory: Memory): GenerateContentResponse {
        val visible = visibleHistory(memory)
        return withRetry {
            model.startChat(visible).sendMessage(message)
        }
    }

    fun remember(message: String, reply: GenerateContentResponse) {
        val replyContent = reply.candidates.firstOrNull()?.content ?: return
        history += content("user") { text(message) }
        history += replyContent
    }
}
