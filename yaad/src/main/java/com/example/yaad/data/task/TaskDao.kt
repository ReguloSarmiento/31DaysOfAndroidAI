package com.example.yaad.data.task

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    /** Returns -1 if a task with this title already exists. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(task: Task): Long

    @Query("SELECT * FROM tasks ORDER BY done ASC, due IS NULL, due")
    fun all(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE done = 0 ORDER BY due IS NULL, due")
    suspend fun open(): List<Task>

    @Query("UPDATE tasks SET done = :done WHERE id = :id")
    suspend fun updateDone(id: Long, done: Boolean)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)
}
