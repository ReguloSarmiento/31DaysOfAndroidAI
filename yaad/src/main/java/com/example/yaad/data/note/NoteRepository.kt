package com.example.yaad.data.note

import kotlinx.coroutines.flow.Flow

/**
 * Repository interface defining data operations for notes.
 */
interface NoteRepository {
    suspend fun insert(note: Note): Long
    fun all(): Flow<List<Note>>
    suspend fun list(): List<Note>
    suspend fun byId(id: Long): Note?
    suspend fun deleteById(id: Long)
}

/**
 * Concrete implementation of [NoteRepository] backed by [NoteDao].
 *
 * @property noteDao The Room DAO for database interactions.
 */
class DefaultNoteRepository(private val noteDao: NoteDao) : NoteRepository {
    override suspend fun insert(note: Note): Long = noteDao.insert(note)
    override fun all(): Flow<List<Note>> = noteDao.all()
    override suspend fun list(): List<Note> = noteDao.list()
    override suspend fun byId(id: Long): Note? = noteDao.byId(id)
    override suspend fun deleteById(id: Long) = noteDao.deleteById(id)
}
