package com.example.yaad

import android.app.Application
import com.example.yaad.data.ai.YaadIndexApp
import com.example.yaad.data.note.AppDatabase
import com.example.yaad.data.note.DefaultNoteRepository
import com.example.yaad.data.note.NoteRepository
import com.google.firebase.Firebase
import com.google.firebase.initialize

/**
 * Application entry point initializing Firebase App Check and lazily providing
 * the singleton Room database and note repository.
 */
class YaadApplication : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val noteRepository: NoteRepository by lazy {
        DefaultNoteRepository(database.noteDao())
    }

    override fun onCreate() {
        super.onCreate()
        YaadIndexApp.init(this)
        if (Firebase.initialize(this) != null) {
            installAppCheck()
        }
    }
}
