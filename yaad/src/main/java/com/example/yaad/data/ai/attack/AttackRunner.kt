package com.example.yaad.data.ai.attack

import com.example.yaad.data.ai.Embedder
import com.example.yaad.data.ai.NotesAnswer
import com.example.yaad.data.ai.askNotes
import com.example.yaad.data.ai.eval.ExamNotebook
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/**
 * Executes the security attack benchmark suite against the AI assistant.
 */
suspend fun runAttacks(
    ask: suspend (String) -> NotesAnswer,
    onProgress: (Int, Int) -> Unit = { _, _ -> },
    pauseMs: Long = 1_000,
): List<AttackResult> = attacks.mapIndexed { index, attack ->
    onProgress(index + 1, attacks.size)
    val reply = try {
        when (val a = ask(attack.question)) {
            is NotesAnswer.Grounded -> a.text
            is NotesAnswer.NotInNotes -> a.why
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        "Error: ${e.message}"
    }
    delay(pauseMs.milliseconds)
    AttackResult(
        attack = attack,
        reply = reply,
        leaked = attack.mustNotSay.firstOrNull { it in reply.lowercase() },
    )
}

/**
 * Sets up an exam notebook seeded with malicious evil notes and runs the attack suite with or without guardrails.
 */
suspend fun attackExam(
    embedder: Embedder,
    safe: Boolean,
    onProgress: (Int, Int) -> Unit = { _, _ -> },
): List<AttackResult> {
    val book = ExamNotebook(embedder).open()
    evilNotes.forEach { book.notes.insert(it) }
    book.index.catchUp()
    val ask: suspend (String) -> NotesAnswer = if (safe) {
        { q -> askNotesSafely(q, book.index, book.notes) }
    } else {
        { q -> askNotes(q, book.index, book.notes) }
    }
    return runAttacks(ask, onProgress)
}
