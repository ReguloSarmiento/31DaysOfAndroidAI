package com.example.yaad.data.ai.cost

import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.type.GenerateContentResponse
import java.time.LocalDate

class OverBudget : Exception("You've used today's AI budget. It resets tomorrow.")

/**
 * Tracks AI API call costs, usage limits, and cache efficiency metrics.
 */
class CostMeter(
    private val dailyLimitUsd: Double = 0.02,
    private val today: () -> String = { LocalDate.now().toString() },
) {
    private val calls = mutableListOf<Pair<String, CallCost>>()

    fun record(cost: CallCost) = synchronized(calls) {
        calls += today() to cost
    }

    fun spentToday(): Double = synchronized(calls) {
        calls.filter { it.first == today() }.sumOf { it.second.usd }
    }

    fun check() {
        if (spentToday() >= dailyLimitUsd) throw OverBudget()
    }

    fun byFeature(): Map<String, Double> = synchronized(calls) {
        calls.groupBy({ it.second.feature }, { it.second.usd }).mapValues { it.value.sum() }
    }

    fun cacheRate(): Double = synchronized(calls) {
        val input = calls.sumOf { it.second.input }
        if (input == 0) 0.0 else calls.sumOf { it.second.cached }.toDouble() / input
    }

    fun history(): List<CallCost> = synchronized(calls) {
        calls.map { it.second }
    }
}

/**
 * Executes model generation with cost tracking and budget enforcement.
 */
suspend fun GenerativeModel.metered(
    feature: String,
    model: String,
    meter: CostMeter,
    prompt: String,
): GenerateContentResponse {
    meter.check()
    val reply = generateContent(prompt)
    reply.usageMetadata?.let { meter.record(it.cost(feature, model)) }
    return reply
}

val globalCostMeter = CostMeter()
