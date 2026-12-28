package com.example.yaad.data.ai

import com.example.yaad.data.note.NoteDao

const val MIN_SCORE = 0.35f

/**
 * Responsible for retrieving and ranking relevant note sources for a given query.
 * Refactored using Extract Class principle (refactoring.guru).
 */
class NotesRetriever(
    private val indexProvider: () -> NoteIndex = { YaadIndexApp.index },
    private val notesProvider: () -> NoteDao = { YaadIndexApp.notes },
) {
    suspend fun gather(question: String): List<Source> {
        val hits = try {
            indexProvider().search(question, k = 5)
                .filter { it.cosine >= MIN_SCORE || it.words >= 2 }
        } catch (e: Exception) {
            println("GATHER SEARCH EXCEPTION: ${e.message}")
            emptyList()
        }
        println("GATHER hits=$hits")
        return hits.mapNotNull { hit ->
            val note = notesProvider().byId(hit.noteId)
            println("GATHER hit.noteId=${hit.noteId}, foundNote=$note")
            note?.let { it to hit.text }
        }.mapIndexed { i, (note, text) -> Source(i + 1, note, text) }
    }
}

suspend fun gather(
    question: String,
    index: NoteIndex = YaadIndexApp.index,
    notes: NoteDao = YaadIndexApp.notes,
): List<Source> = NotesRetriever(indexProvider = { index }, notesProvider = { notes }).gather(question)
