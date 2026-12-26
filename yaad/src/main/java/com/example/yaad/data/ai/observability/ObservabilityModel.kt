package com.example.yaad.data.ai.observability

enum class Outcome { OK, EMPTY, BLOCKED, ERROR, OVER_BUDGET }

/**
 * Represents metadata and metrics for a single AI model call.
 * Counts and labels only: never prompts, answers, or note contents.
 */
data class AiCall(
    val feature: String,
    val model: String,
    val ms: Long,
    val outcome: Outcome,
    val inputTokens: Int,
    val outputTokens: Int,
    val cachedTokens: Int,
    val usd: Double,
    val error: String? = null,
)

/**
 * Interface for logging and observing AI model calls.
 */
fun interface AiLog {
    fun start(feature: String): (AiCall) -> Unit
}
