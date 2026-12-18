package com.example.yaad.data.ai

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.EmbeddingEngine
import com.google.ai.edge.litertlm.EmbeddingEngineConfig
import com.google.ai.edge.litertlm.InputData
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Manages LiteRT embedding model execution with concurrency control and prompt prefixing.
 */
class Embedder(private val model: File, private val cacheDir: File) {
    private var engine: EmbeddingEngine? = null
    private val lock = Mutex()

    val modelId = "${model.name}:${model.length()}"

    private fun readyEngine(): EmbeddingEngine {
        if (!model.exists()) {
            throw java.io.FileNotFoundException("Embedding model file not found: ${model.absolutePath}")
        }
        return engine ?: EmbeddingEngine(
            EmbeddingEngineConfig(
                modelPath = model.absolutePath,
                backend = Backend.CPU(),
                cacheDir = cacheDir.absolutePath,
            ),
        ).also { it.initialize(); engine = it }
    }

    private suspend fun embed(input: String): FloatArray = withContext(Dispatchers.Default) {
        lock.withLock {
            normalize(readyEngine().computeEmbedding(listOf(InputData.Text(input))).embedding)
        }
    }

    suspend fun forSimilarity(text: String): FloatArray =
        embed("task: sentence similarity | query: ${text.trim()}")

    suspend fun forQuery(text: String): FloatArray =
        embed("task: search result | query: ${text.trim()}")

    suspend fun forDocument(title: String, text: String): FloatArray =
        embed("title: ${title.ifBlank { "none" }} | text: ${text.trim()}")

    suspend fun close() = lock.withLock {
        engine?.close()
        engine = null
    }

    companion object {
        const val MODEL_FILENAME = "embeddinggemma-2-text-270m.litertlm"

        fun getModelFile(context: Context): File {
            return try {
                context.getExternalFilesDir(null)?.let { File(it, MODEL_FILENAME) }
                    ?: File(context.filesDir, MODEL_FILENAME)
            } catch (_: Exception) {
                try {
                    File(context.filesDir, MODEL_FILENAME)
                } catch (_: Exception) {
                    File(MODEL_FILENAME)
                }
            }
        }
    }
}
