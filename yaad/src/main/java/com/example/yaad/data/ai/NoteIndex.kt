package com.example.yaad.data.ai

import com.example.yaad.data.note.Chunk
import com.example.yaad.data.note.ChunkDao
import com.example.yaad.data.note.NoteDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Manages semantic indexing, vector search, keyword search, and hybrid search using Reciprocal Rank Fusion.
 */
open class NoteIndex(
    private val notes: NoteDao,
    private val chunks: ChunkDao,
    private val embedder: Embedder,
) {
    suspend fun add(note: com.example.yaad.data.note.Note) {
        val rows = chunkText("${note.title}\n${note.text}\n${note.todos}").map { piece ->
            Chunk(
                noteId = note.id,
                text = piece,
                vector = embedder.forDocument(note.title, piece).toBytes(),
                modelId = embedder.modelId,
            )
        }
        chunks.replace(note.id, rows)
    }

    /** Index every note that isn't indexed yet. Safe to run repeatedly. */
    suspend fun catchUp() {
        chunks.deleteOtherModels(embedder.modelId)
        val done = chunks.indexedNotes().toSet()
        notes.list().filter { it.id !in done }.forEach { add(it) }
    }

    private val smallWords = ("the and for are was what when where which who how does did can you your " +
            "have has this that with from about there").split(" ").toSet()

    data class Hit(val noteId: Long, val text: String, val cosine: Float, val words: Int)

    private suspend fun score(query: String): List<Hit> = withContext(Dispatchers.Default) {
        val q = embedder.forQuery(query)
        val words = query.lowercase().split(Regex("[^\\p{L}\\p{M}\\p{N}]+"))
            .filter { it.length > 2 && it !in smallWords }
            .toSet()
        chunks.all().map { c ->
            val text = c.text.lowercase()
            Hit(c.noteId, c.text, dot(q, c.vector.toFloats()), words.count { it in text })
        }
    }

    suspend fun byMeaning(query: String, k: Int = 5): List<Hit> =
        score(query).sortedByDescending { it.cosine }.take(k)

    suspend fun byWords(query: String, k: Int = 5): List<Hit> =
        score(query).filter { it.words > 0 }.sortedByDescending { it.words }.take(k)

    open suspend fun search(query: String, k: Int = 5): List<Hit> {
        val hits = score(query)
        val meaning = hits.sortedByDescending { it.cosine }.take(20)
        val words = hits.filter { it.words > 0 }.sortedByDescending { it.words }.take(20)

        // Reciprocal rank fusion
        val points = HashMap<Hit, Double>()
        for (list in listOf(meaning, words)) {
            list.forEachIndexed { place, hit ->
                points.merge(hit, 1.0 / (60 + place + 1), Double::plus)
            }
        }
        return points.entries.sortedByDescending { it.value }.take(k).map { it.key }
    }
}

data class Probe(val question: String, val noteId: Long)

/** Evaluates search recall at top 5. */
suspend fun recallAt5(probes: List<Probe>, searchFn: suspend (String) -> List<NoteIndex.Hit>): Float {
    if (probes.isEmpty()) return 0f
    val found = probes.count { p ->
        searchFn(p.question).take(5).any { it.noteId == p.noteId }
    }
    return found.toFloat() / probes.size
}
