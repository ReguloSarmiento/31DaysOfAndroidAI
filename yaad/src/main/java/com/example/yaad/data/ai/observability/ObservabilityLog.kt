package com.example.yaad.data.ai.observability

/**
 * In-memory log keeping the recent AI calls for debugging.
 */
class RecentCalls(private val max: Int = 100) : AiLog {
    private val calls = ArrayDeque<AiCall>()

    override fun start(feature: String): (AiCall) -> Unit = { call ->
        synchronized(calls) {
            calls.addLast(call)
            if (calls.size > max) calls.removeFirst()
        }
    }

    fun all(): List<AiCall> = synchronized(calls) { calls.toList() }
}

/**
 * Broadcasts AI calls to multiple underlying logs.
 */
class BothLogs(private vararg val logs: AiLog) : AiLog {
    override fun start(feature: String): (AiCall) -> Unit {
        val ends = logs.map { it.start(feature) }
        return { call -> ends.forEach { it(call) } }
    }
}

data class Health(
    val calls: Int,
    val errorRate: Double,
    val p50Ms: Long,
    val p90Ms: Long,
    val usd: Double,
)

fun health(calls: List<AiCall>): Health {
    val ms = calls.map { it.ms }.sorted()
    fun pct(p: Double) = if (ms.isEmpty()) 0L else ms[((ms.size - 1) * p).toInt()]
    val bad = calls.count { it.outcome != Outcome.OK }
    return Health(
        calls = calls.size,
        errorRate = if (calls.isEmpty()) 0.0 else bad.toDouble() / calls.size,
        p50Ms = pct(0.5),
        p90Ms = pct(0.9),
        usd = calls.sumOf { it.usd },
    )
}

val globalRecentCalls = RecentCalls()
