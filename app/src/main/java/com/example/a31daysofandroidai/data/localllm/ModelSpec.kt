package com.example.a31daysofandroidai.data.localllm

import android.content.Context
import java.io.File

data class ModelSpec(
    val url: String,
    val sha256: String,
    val sizeBytes: Long,
    val fileName: String,
)

val DEFAULT_MODEL_SPEC = ModelSpec(
    url = "https://huggingface.co/litert-community/Gemma3-1B-IT/resolve/main/gemma3-1b-it-int4.litertlm",
    sha256 = "",
    sizeBytes = 584_417_280L,
    fileName = "gemma.litertlm",
)

fun modelFile(context: Context): File {
    return try {
        val noBackup = File(context.noBackupFilesDir, DEFAULT_MODEL_SPEC.fileName)
        if (noBackup.exists()) return noBackup
        val external = File(context.getExternalFilesDir(null), DEFAULT_MODEL_SPEC.fileName)
        if (external.exists()) return external
        noBackup
    } catch (_: Exception) {
        try {
            File(context.filesDir, DEFAULT_MODEL_SPEC.fileName)
        } catch (_: Exception) {
            File(DEFAULT_MODEL_SPEC.fileName)
        }
    }
}
