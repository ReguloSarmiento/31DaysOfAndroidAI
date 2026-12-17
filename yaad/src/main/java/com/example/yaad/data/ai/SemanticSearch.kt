package com.example.yaad.data.ai

import com.example.yaad.data.note.Note

/**
 * Computes semantic similarity between notes using embeddings.
 */
suspend fun similarNotes(note: Note, all: List<Note>, embedder: Embedder): List<Pair<Note, Float>> {
    fun Note.short() = "$title. $text".take(1000)
    val target = embedder.forSimilarity(note.short())
    return all.filter { it.id != note.id }
        .map { it to dot(target, embedder.forSimilarity(it.short())) }
        .sortedByDescending { it.second }
        .take(3)
}
