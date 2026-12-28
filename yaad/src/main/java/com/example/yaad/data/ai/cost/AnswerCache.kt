package com.example.yaad.data.ai.cost

import com.example.yaad.data.ai.NotesAnswer
import com.example.yaad.data.ai.cosine
import com.example.yaad.data.note.NoteDao

/**
 * Caches semantic Q&A results to achieve zero token cost on cache hits.
 */
class AnswerCache(
    private val embed: suspend (String) -> FloatArray,
    private val threshold: Float = 0.92f,
    private val max: Int = 50,
) {
    private class Entry(val vector: FloatArray, val notesVersion: Long, val answer: NotesAnswer)
    private val entries = ArrayDeque<Entry>()

    var hits = 0
        private set

    suspend fun get(question: String, notesVersion: Long): NotesAnswer? {
        val v = embed(question)
        val best = entries.filter { it.notesVersion == notesVersion }.maxByOrNull { cosine(v, it.vector) }
        val cosineSim = best?.let { cosine(v, it.vector) } ?: -1f
        println("CACHE GET: q=$question, v=$notesVersion, entries=${entries.size}, bestCosine=$cosineSim, threshold=$threshold")
        return best?.takeIf { cosineSim >= threshold }?.answer?.also { hits++ }
    }

    suspend fun put(question: String, notesVersion: Long, answer: NotesAnswer) {
        println("CACHE PUT: q=$question, v=$notesVersion, answer=$answer")
        if (answer !is NotesAnswer.Grounded) return
        entries.addLast(Entry(embed(question), notesVersion, answer))
        if (entries.size > max) entries.removeFirst()
    }
}

suspend fun notesVersion(notes: NoteDao): Long =
    notes.list().let { all -> all.size * 1_000_003L + (all.maxOfOrNull { it.createdAt } ?: 0L) }
