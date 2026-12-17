package com.example.yaad.data.ai

import com.example.yaad.data.note.Note
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Supported note classifications returned by the multimodal model and selectable during review.
 */
enum class NoteKind(val wireValue: String, val displayLabel: String) {
    BILL("bill", "Bill"),
    INVITE("invite", "Invite"),
    WHITEBOARD("whiteboard", "Whiteboard"),
    HANDWRITTEN("handwritten", "Handwritten"),
    OTHER("other", "Other");

    companion object {
        fun fromWire(value: String?): NoteKind {
            val normalized = value?.trim()?.lowercase()
            return entries.firstOrNull { it.wireValue == normalized } ?: OTHER
        }
    }
}

/**
 * Result of analyzing a photo into a structured [Note] draft.
 */
sealed interface PhotoResult {
    data class Read(val note: Note, val unsure: List<String>) : PhotoResult
    data object Unreadable : PhotoResult
}

/**
 * Parses and validates the JSON payload returned by Gemini before turning it into a [Note].
 *
 * Explicitly checks `isNull` before reading nullable fields so Android's `JSONObject` does not
 * coerce JSON `null` into the literal string `"null"`. Drops invalid dates and non-positive amounts.
 */
fun parseNote(json: String, photoPath: String?): PhotoResult {
    val o = JSONObject(json)
    val readable = o.optBoolean("readable", false)
    val rawText = if (o.isNull("text")) "" else o.optString("text", "")
    if (!readable || rawText.isBlank()) {
        return PhotoResult.Unreadable
    }

    val rawDate = if (o.isNull("date")) null else o.optString("date", "").trim()
    val validDate = rawDate?.takeIf {
        it.isNotEmpty() && !it.equals("null", ignoreCase = true) && isValidIsoDate(it)
    }

    val rawAmount = if (o.isNull("amount")) null else o.optDouble("amount", Double.NaN)
    val validAmount = rawAmount?.takeIf { it.isFinite() && it > 0.0 }

    val kind = NoteKind.fromWire(
        if (o.isNull("kind")) null else o.optString("kind", "")
    ).wireValue

    val title = (if (o.isNull("title")) "" else o.optString("title", ""))
        .trim()
        .ifBlank { "Untitled" }

    val todos = o.optJSONArray("todos")
        ?.strings()
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.joinToString("\n")
        .orEmpty()

    val unsure = o.optJSONArray("unsure")
        ?.strings()
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        .orEmpty()

    val note = Note(
        kind = kind,
        title = title,
        text = rawText.trim(),
        date = validDate,
        amount = validAmount,
        todos = todos,
        photoPath = photoPath,
    )
    return PhotoResult.Read(note = note, unsure = unsure)
}

fun isValidIsoDate(value: String): Boolean =
    runCatching { LocalDate.parse(value.trim()) }.isSuccess

fun parsePositiveAmount(value: String): Double? =
    value.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }

fun JSONArray.strings(): List<String> = List(length()) { index -> optString(index, "") }
