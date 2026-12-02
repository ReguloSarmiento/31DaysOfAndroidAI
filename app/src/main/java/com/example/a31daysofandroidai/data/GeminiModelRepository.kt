package com.example.a31daysofandroidai.data


import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull

interface GeminiModelRepository {
    suspend fun countTokens(prompt: String): Int

    fun streamContent(prompt: String): Flow<String>
}

class DefaultGeminiModelRepository(
    val generativeModel: GenerativeModel = Firebase.ai(
        backend = GenerativeBackend.googleAI()
    ).generativeModel(GEMINI_MODEL)
) : GeminiModelRepository {

    override suspend fun countTokens(prompt: String): Int {
        return generativeModel.countTokens(prompt).totalTokens
    }

    override fun streamContent(prompt: String): Flow<String> {
        return generativeModel.generateContentStream(prompt).mapNotNull { chunk ->
            chunk.text?.takeIf(String::isNotEmpty)
        }
    }


    companion object {
        const val GEMINI_MODEL = "gemini-3.5-flash-lite"
    }
}
