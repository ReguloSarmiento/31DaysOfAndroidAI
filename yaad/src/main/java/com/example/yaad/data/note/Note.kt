package com.example.yaad.data.note

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity representing a saved note in the Room database.
 */
@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String, // bill, invite, whiteboard, handwritten, other
    val title: String,
    val text: String, // everything readable in the photo
    val date: String?, // "2026-12-18", or null if the photo doesn't say
    val amount: Double?,
    val todos: String, // one per line
    val photoPath: String?,
    val createdAt: Long = System.currentTimeMillis(),
)
