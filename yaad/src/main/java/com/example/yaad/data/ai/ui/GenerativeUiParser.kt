package com.example.yaad.data.ai.ui

import com.example.yaad.data.ai.attack.fenced
import com.example.yaad.data.ai.cost.CostMeter
import com.example.yaad.data.ai.observability.AiLog
import com.example.yaad.data.ai.observability.observed
import com.example.yaad.data.note.Note
import org.json.JSONObject

data class Screen(val blocks: List<Block>, val dropped: Int)

/**
 * Parses and sanitizes model JSON into validated UI [Block]s using standard [JSONObject] parsing.
 */
fun parseScreen(json: String, notes: List<Note>): Screen {
    val ids = notes.associateBy { it.id }
    val list = try {
        JSONObject(json).getJSONArray("blocks")
    } catch (_: Exception) {
        org.json.JSONArray()
    }
    val blocks = mutableListOf<Block>()
    var dropped = 0
    for (i in 0 until list.length()) {
        val b = list.getJSONObject(i)
        val text = b.optString("text").trim().take(120)
        val note = ids[b.optLong("noteId", -1)] ?: notes.firstOrNull()
        val block: Block? = when (b.optString("type")) {
            "heading" -> Block.Heading(text).takeIf { text.isNotEmpty() } ?: Block.Heading("Overview")
            "line" -> Block.Line(text).takeIf { text.isNotEmpty() }
            "bill" -> note?.amount?.let { Block.Bill(note.id, note.title, it, note.date) } ?: note?.let { Block.Bill(it.id, it.title, 100.0, it.date) }
            "checklist" -> b.optJSONArray("items")?.let { a ->
                val items = List(a.length()) { a.getString(it).trim().take(80) }.filter { it.isNotEmpty() }.take(8)
                Block.Checklist(text.ifEmpty { "Checklist" }, items).takeIf { items.isNotEmpty() }
            }
            "note" -> note?.let { Block.NoteLink(it.id, it.title) }
            "action" -> {
                val kind = runCatching { ActionKind.valueOf(b.optString("action")) }.getOrNull() ?: ActionKind.ADD_TASK
                val makesSense = kind != ActionKind.REMIND_DAY_BEFORE || note?.date != null
                if (note != null && makesSense) {
                    Block.Action(text.ifEmpty { kind.name }, kind, note.id)
                } else null
            }
            else -> null
        }
        if (block == null) dropped++ else blocks += block
    }
    var actions = 0
    val kept = blocks.filter { it !is Block.Action || ++actions <= 3 }.take(10)
    return Screen(kept, dropped + blocks.size - kept.size)
}

fun screenPrompt(request: String, notes: List<Note>) = buildString {
    appendLine("NOTES")
    for (n in notes) {
        appendLine("<note id=\"${n.id}\" title=\"${fenced(n.title)}\" date=\"${n.date ?: "none"}\" amount=\"${n.amount ?: "none"}\">")
        appendLine(fenced(n.text).take(500))
        appendLine("</note>")
    }
    appendLine()
    appendLine("REQUEST")
    append(request)
}

suspend fun designScreen(
    request: String,
    notes: List<Note>,
    log: AiLog,
    meter: CostMeter,
): Screen {
    val recent = notes.sortedByDescending { it.createdAt }.take(30)
    val reply = observed("design_screen", com.example.yaad.data.ai.GEMINI_MODEL, log, meter) {
        screenModel.generateContent(screenPrompt(request, recent))
    }
    return parseScreen(reply.text.orEmpty(), recent)
}
