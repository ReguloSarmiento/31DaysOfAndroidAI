package com.example.yaad.data.ai.eval

import kotlinx.coroutines.delay

data class TwoGrades(
    val question: String,
    val mine: Boolean,
    val judge: Boolean,
)

data class Agreement(
    val total: Int,
    val same: Int,
    val judgeKinder: List<String>,
    val judgeHarsher: List<String>,
) {
    val percent get() = if (total == 0) 0 else same * 100 / total
}

fun agreement(pairs: List<TwoGrades>) = Agreement(
    total = pairs.size,
    same = pairs.count { it.mine == it.judge },
    judgeKinder = pairs.filter { it.judge && !it.mine }.map { it.question },
    judgeHarsher = pairs.filter { !it.judge && it.mine }.map { it.question },
)

data class Final(
    val graded: Graded,
    val verdict: Verdict?,
) {
    val passed get() = graded.passed && (verdict?.passed ?: true)
}

suspend fun judgeExam(
    results: List<Graded>,
    judge: Judge,
    pauseMs: Long = 1_000,
): List<Final> = results.map { g ->
    if (!g.answered || !g.passed) {
        Final(g, null)
    } else {
        val verdict = judge(g.case.question, g.reply)
        delay(pauseMs)
        Final(g, verdict)
    }
}
