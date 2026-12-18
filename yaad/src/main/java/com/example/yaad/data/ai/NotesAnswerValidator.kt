package com.example.yaad.data.ai

import org.json.JSONArray
import org.json.JSONObject

/**
 * Responsible for validating and grounding AI responses against retrieved sources.
 * Refactored using Extract Class principle (refactoring.guru).
 */
class NotesAnswerValidator {
    fun validate(json: String, sources: List<Source>): NotesAnswer {
        val sourcesCount = sources.size
        val o = try {
            JSONObject(json)
        } catch (_: Exception) {
            return NotesAnswer.NotInNotes("The AI output could not be parsed.", sourcesCount)
        }
        if (!o.has("found") || !o.getBoolean("found")) {
            return NotesAnswer.NotInNotes("Your notes don't answer this.", sourcesCount)
        }
        val list = o.optJSONArray("citations") ?: JSONArray()
        val real = List(list.length()) { list.getJSONObject(it) }.mapNotNull { c ->
            val source = sources.find { it.number == c.getInt("source") } ?: return@mapNotNull null
            val quote = c.getString("quote")
            val inSource = quote.plain().let { it.isNotEmpty() && it in "${source.note.title} ${source.note.date} ${source.text}".plain() }
            if (inSource) Citation(source, quote) else null
        }
        return if (real.isEmpty()) {
            NotesAnswer.NotInNotes("The answer had no source I could check.", sourcesCount)
        } else {
            NotesAnswer.Grounded(o.getString("answer"), real, sourcesCount)
        }
    }

    private fun String.plain() = lowercase().replace(Regex("[^\\p{L}\\p{M}\\p{N}]+"), " ").trim()
}
