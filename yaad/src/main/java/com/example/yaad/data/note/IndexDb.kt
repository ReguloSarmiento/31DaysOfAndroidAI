package com.example.yaad.data.note

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction

/**
 * Room entity representing an indexed text chunk of a note with its embedding vector.
 */
@Entity(tableName = "chunks", indices = [Index("noteId")])
class Chunk(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val text: String,
    val vector: ByteArray,
    val modelId: String,
)

/**
 * Data Access Object for managing text chunks and embedding vectors in `index.db`.
 */
@Dao
interface ChunkDao {
    @Insert
    suspend fun insert(chunks: List<Chunk>)

    @Query("DELETE FROM chunks WHERE noteId = :noteId")
    suspend fun deleteNote(noteId: Long)

    @Query("DELETE FROM chunks WHERE modelId != :modelId")
    suspend fun deleteOtherModels(modelId: String)

    @Query("SELECT DISTINCT noteId FROM chunks")
    suspend fun indexedNotes(): List<Long>

    @Query("SELECT * FROM chunks")
    suspend fun all(): List<Chunk>

    @Transaction
    suspend fun replace(noteId: Long, chunks: List<Chunk>) {
        deleteNote(noteId)
        insert(chunks)
    }
}

/**
 * Room database instance for semantic search indexes (`index.db`).
 */
@Database(entities = [Chunk::class], version = 1, exportSchema = false)
abstract class IndexDb : RoomDatabase() {
    abstract fun chunks(): ChunkDao
}
