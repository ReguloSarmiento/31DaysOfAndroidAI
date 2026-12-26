package com.example.yaad.data.ai.observability

import com.example.yaad.data.ai.cost.CostMeter
import com.example.yaad.data.ai.cost.cost
import com.google.firebase.ai.type.GenerateContentResponse
import kotlin.coroutines.cancellation.CancellationException

/**
 * Wraps an AI model call with latency measurement, outcome classification, and metric logging.
 */
suspend fun observed(
    feature: String,
    model: String,
    log: AiLog = globalRecentCalls,
    meter: CostMeter? = null,
    call: suspend () -> GenerateContentResponse,
): GenerateContentResponse {
    val finish = log.start(feature)
    val start = System.currentTimeMillis()

    fun done(outcome: Outcome, reply: GenerateContentResponse? = null, error: String? = null) {
        val u = reply?.usageMetadata
        val cost = u?.cost(feature, model)
        finish(
            AiCall(
                feature = feature,
                model = model,
                ms = System.currentTimeMillis() - start,
                outcome = outcome,
                inputTokens = u?.promptTokenCount ?: 0,
                outputTokens = cost?.output ?: 0,
                cachedTokens = u?.cachedContentTokenCount ?: 0,
                usd = cost?.usd ?: 0.0,
                error = error,
            )
        )
        if (cost != null) meter?.record(cost)
    }

    return try {
        meter?.check()
        val reply = call()
        val outcome = when {
            reply.promptFeedback?.blockReason != null -> Outcome.BLOCKED
            reply.text.isNullOrBlank() -> Outcome.EMPTY
            else -> Outcome.OK
        }
        done(outcome, reply)
        reply
    } catch (e: CancellationException) {
        throw e
    } catch (e: com.example.yaad.data.ai.cost.OverBudget) {
        done(Outcome.OVER_BUDGET, error = "budget")
        throw e
    } catch (e: Exception) {
        done(Outcome.ERROR, error = e::class.simpleName ?: "Exception")
        throw e
    }
}
