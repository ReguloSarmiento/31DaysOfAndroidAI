package com.example.yaad.data.ai

const val MIN_SCORE = 0.35f

/**
 * Responsible for retrieving and ranking relevant note sources for a given query.
 * Refactored using Extract Class principle (refactoring.guru).
 */
class NotesRetriever(
    private val indexProvider: () -> NoteIndex = { YaadIndexApp.index },
    private val notesProvider: () -> com.example.yaad.data.note.NoteDao = { YaadIndexApp.notes },
) {
    suspend fun gather(question: String): List<Source> {
        val hits = try {
            indexProvider().search(question, k = 5)
                .filter { it.cosine >= MIN_SCORE || it.words >= 2 }
        } catch (_: Exception) {
            emptyList()
        }
        return hits.mapNotNull { hit ->
            notesProvider().byId(hit.noteId)?.let { it to hit.text }
        }.mapIndexed { i, (note, text) -> Source(i + 1, note, text) }
    }
}

suspend fun gather(question: String): List<Source> = NotesRetriever().gather(question)
