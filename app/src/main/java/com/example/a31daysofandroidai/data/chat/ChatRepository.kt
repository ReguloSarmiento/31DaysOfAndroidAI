package com.example.a31daysofandroidai.data.chat


import com.example.a31daysofandroidai.data.ai.defaultRequestOptions
import com.example.a31daysofandroidai.data.ai.retryStreamBeforeFirstText
import com.example.a31daysofandroidai.data.ai.withRetry
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull

interface ChatRepository {
    suspend fun countTokens(prompt: String): Int

    fun streamContent(prompt: String): Flow<String>
}

class DefaultChatRepository(
    val generativeModel: GenerativeModel = Firebase.ai(
        backend = GenerativeBackend.googleAI()
    ).generativeModel(
        modelName = GEMINI_MODEL,
        requestOptions = defaultRequestOptions(),
    )
) : ChatRepository {

    override suspend fun countTokens(prompt: String): Int {
        return withRetry {
            generativeModel.countTokens(prompt).totalTokens
        }
    }

    override fun streamContent(prompt: String): Flow<String> {
        return retryStreamBeforeFirstText {
            generativeModel.generateContentStream(prompt).mapNotNull { chunk ->
                chunk.text?.takeIf(String::isNotEmpty)
            }
        }
    }


    companion object {
        const val GEMINI_MODEL = "gemini-3.5-flash-lite"
    }
}
