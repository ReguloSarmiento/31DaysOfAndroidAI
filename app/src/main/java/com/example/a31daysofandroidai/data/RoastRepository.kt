package com.example.a31daysofandroidai.data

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

    private val models: Map<Style, Lazy<GenerativeModel>> =
        Style.entries.associateWith { style -> lazy { modelFor(style) } }

    override fun roastCode(
        code: String,
        style: Style
    ): Flow<String> {
        val model = models.getValue(style).value
        return model.generateContentStream(code)
            .mapNotNull { chunk -> chunk.text?.takeIf { it.isNotEmpty() } }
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
            )

    companion object {
        const val GEMINI_MODEL = "gemini-3.5-flash-lite"
    }


}