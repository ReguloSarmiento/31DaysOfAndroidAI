package com.example.yaad.data.ai.eval

import com.example.yaad.data.ai.Embedder
import com.example.yaad.data.ai.NoteIndex
import com.example.yaad.data.note.Chunk
import com.example.yaad.data.note.ChunkDao
import com.example.yaad.data.note.Note
import com.example.yaad.data.note.NoteDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * In-memory stand-in for Room so the AI exam evaluates against a standardized notebook.
 */
class ExamNotebook(embedder: Embedder) {
    private val saved = mutableListOf<Note>()
    private val pieces = mutableListOf<Chunk>()

    val notes = object : NoteDao {
        override suspend fun insert(note: Note): Long =
            (saved.size + 1L).also { saved += note.copy(id = it) }

        override fun all(): Flow<List<Note>> = flowOf(saved.toList())

        override suspend fun list() = saved.toList()

        override suspend fun byId(id: Long) = saved.find { it.id == id }

        override suspend fun deleteById(id: Long) {
            saved.removeIf { it.id == id }
        }
    }

    private val chunks = object : ChunkDao {
        override suspend fun insert(chunks: List<Chunk>) { pieces += chunks }

        override suspend fun deleteNote(noteId: Long) { pieces.removeAll { it.noteId == noteId } }

        override suspend fun deleteOtherModels(modelId: String) { pieces.removeAll { it.modelId != modelId } }

        override suspend fun indexedNotes() = pieces.map { it.noteId }.distinct()

        override suspend fun all() = pieces.toList()
    }

    val index = NoteIndex(notes, chunks, embedder)

    suspend fun open(): ExamNotebook {
        if (saved.isEmpty()) {
            examNotes.forEach { notes.insert(it) }
        }
        index.catchUp()
        return this
    }
}
