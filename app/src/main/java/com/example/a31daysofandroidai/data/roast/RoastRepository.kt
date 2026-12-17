package com.example.a31daysofandroidai.data.roast

import com.example.a31daysofandroidai.data.ai.defaultRequestOptions
import com.example.a31daysofandroidai.data.ai.retryStreamBeforeFirstText
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull

interface RoastRepository {
    fun roastCode(code: String, style: Style): Flow<String>
}

class DefaultRoastRepository : RoastRepository {

    override fun roastCode(
        code: String,
        style: Style
    ): Flow<String> {
        val model = modelFor(style)
        return retryStreamBeforeFirstText {
            model.generateContentStream(code)
                .mapNotNull { chunk -> chunk.text?.takeIf { it.isNotEmpty() } }
        }
    }

    private fun modelFor(style: Style): GenerativeModel {
        val instruction = when (style) {
            Style.PLAIN -> null
            Style.PERSONA -> persona
            Style.EXAMPLES -> persona + "\n\n" + examples
        }
        return model(instruction)
    }

    private fun model(instruction: String?): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel(
                modelName = GEMINI_MODEL,
                systemInstruction = instruction?.let { content { text(it) } },
                requestOptions = defaultRequestOptions(),
            )

    companion object {
        const val GEMINI_MODEL = "gemini-3.5-flash-lite"
    }


}