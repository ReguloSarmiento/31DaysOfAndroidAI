package com.example.yaad.data.ai

import android.annotation.SuppressLint
import android.content.Context
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.yaad.data.note.AppDatabase
import com.example.yaad.data.note.IndexDb
import com.example.yaad.data.note.NoteDao

/**
 * Singleton container for managing background indexing and search index access.
 */
@SuppressLint("StaticFieldLeak")
object YaadIndexApp {
    private lateinit var app: Context

    fun init(context: Context) {
        app = context.applicationContext
    }

    val notes: NoteDao by lazy {
        AppDatabase.getInstance(app).noteDao()
    }

    val embedder: Embedder by lazy {
        Embedder(
            Embedder.getModelFile(app),
            app.cacheDir,
        )
    }

    val index: NoteIndex by lazy {
        val db = Room.databaseBuilder(app, IndexDb::class.java, "index.db").build()
        NoteIndex(notes, db.chunks(), embedder)
    }
}

/**
 * WorkManager worker that background-indexes unindexed notes into vector chunks.
 */
class IndexWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        YaadIndexApp.init(applicationContext)
        val modelFile = Embedder.getModelFile(applicationContext)
        if (!modelFile.exists()) {
            return Result.success()
        }
        try {
            YaadIndexApp.index.catchUp()
        } catch (_: Exception) {
        }
        return Result.success()
    }
}

/** Enqueues a one-time work request to index notes soon. */
fun indexSoon(context: Context) {
    WorkManager.getInstance(context).enqueueUniqueWork(
        "index",
        ExistingWorkPolicy.APPEND_OR_REPLACE,
        OneTimeWorkRequestBuilder<IndexWorker>().build(),
    )
}
