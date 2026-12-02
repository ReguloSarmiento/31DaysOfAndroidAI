package com.example.a31daysofandroidai.data


import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend

interface GeminiModelRepository {
    suspend fun send(prompt: String): ContentResponse
}

class DefaultGeminiModelRepository(
    val generativeModel: GenerativeModel = Firebase.ai(
        backend = GenerativeBackend.googleAI()
    ).generativeModel(GEMINI_MODEL)
) : GeminiModelRepository {
    override suspend fun send(prompt: String): ContentResponse {
        val reply = generativeModel.generateContent(prompt).text ?: "No answer provided"
        val tokens = generativeModel.countTokens(prompt).totalTokens
        return ContentResponse(
            reply = reply,
            totalTokens = tokens
        )
    }

    companion object {
        const val GEMINI_MODEL = "gemini-3.5-flash-lite"
    }
}