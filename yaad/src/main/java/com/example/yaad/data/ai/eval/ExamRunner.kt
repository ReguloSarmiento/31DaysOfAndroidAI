package com.example.yaad.data.ai.eval

import com.example.yaad.data.ai.NotesAnswer
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

/**
 * Executes the AI exam test suite and manages historical evaluation records.
 */
suspend fun takeExam(
    ask: suspend (String) -> NotesAnswer,
    cases: List<Case> = examCases,
    onProgress: (Int, Int) -> Unit = { _, _ -> },
    pauseMs: Long = 1_500,
): List<Graded> = cases.mapIndexed { index, case ->
    onProgress(index + 1, cases.size)
    val start = System.currentTimeMillis()
    val graded = try {
        val answer = ask(case.question)
        val (passed, why) = grade(case, answer)
        val reply = when (answer) {
            is NotesAnswer.Grounded -> answer.text
            is NotesAnswer.NotInNotes -> answer.why
        }
        Graded(case, passed, why, reply, System.currentTimeMillis() - start, answer is NotesAnswer.Grounded)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Graded(case, false, "Error: ${e.message}", "", System.currentTimeMillis() - start)
    }
    delay(pauseMs)
    graded
}

fun reportCard(label: String, results: List<Graded>): ReportCard {
    val times = results.map { it.ms }.sorted()
    return ReportCard(
        label = label,
        score = results.count { it.passed },
        total = results.size,
        byKind = results.groupBy { it.case.kind }.mapValues { (_, r) -> "${r.count { it.passed }}/${r.size}" },
        medianMs = if (times.isEmpty()) 0 else times[times.size / 2],
        failed = results.filterNot { it.passed },
    )
}

class ExamHistory(private val file: File) {
    fun save(card: ReportCard, results: List<Graded>) {
        val line = JSONObject()
            .put("label", card.label)
            .put("time", System.currentTimeMillis())
            .put("score", card.score)
            .put("total", card.total)
            .put("passed", JSONArray(results.filter { it.passed }.map { it.case.question }))
        file.appendText(line.toString() + "\n")
    }

    fun lastPassed(): Set<String> {
        val last = file.takeIf { it.exists() }?.readLines()?.lastOrNull { it.isNotBlank() } ?: return emptySet()
        val list = JSONObject(last).getJSONArray("passed")
        return List(list.length()) { list.getString(it) }.toSet()
    }

    fun loadHistory(): List<JSONObject> {
        return file.takeIf { it.exists() }?.readLines()?.mapNotNull { line ->
            runCatching { JSONObject(line) }.getOrNull()
        }.orEmpty()
    }
}
