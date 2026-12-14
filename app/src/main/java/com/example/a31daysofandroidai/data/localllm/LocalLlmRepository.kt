package com.example.a31daysofandroidai.data.localllm

import android.content.Context
import com.google.ai.edge.litertlm.SamplerConfig
import java.io.File

interface LocalLlmRepository {
    fun getModelFile(): File
    suspend fun loadModel(): Result<Long>
    fun getBackend(): String
    fun newChat(sampler: SamplerConfig = CHAT_SAMPLER)
    suspend fun sendMeasured(text: String, onPiece: (String) -> Unit): ReplyStats
    fun close()
}

class DefaultLocalLlmRepository(
    private val context: Context,
    private val localLlm: LocalLlm = LocalLlm(context.applicationContext),
) : LocalLlmRepository {

    override fun getModelFile(): File {
        val noBackup = modelFile(context)
        if (noBackup.exists()) return noBackup
        val external = File(context.getExternalFilesDir(null), "gemma.litertlm")
        if (external.exists()) return external
        return noBackup
    }

    override suspend fun loadModel(): Result<Long> = runCatching {
        val modelFile = getModelFile()
        localLlm.load(modelFile)
    }

    override fun getBackend(): String = localLlm.backend

    override fun newChat(sampler: SamplerConfig) {
        localLlm.newChat(sampler)
    }

    override suspend fun sendMeasured(text: String, onPiece: (String) -> Unit): ReplyStats {
        return localLlm.sendMeasured(text, onPiece)
    }

    override fun close() {
        localLlm.close()
    }
}
