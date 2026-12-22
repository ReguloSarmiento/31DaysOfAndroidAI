package com.example.yaad.data.ai.tool

import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.Schema
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class Remember(private val memory: Memory) : YaadTool {
    override val name = "remember"
    override val changesThings = true
    override val declaration = FunctionDeclaration(
        name,
        "Save one lasting fact or preference about the user, like \"prefers reminders at 8 am\". Not for tasks, dates or anything already in the notes.",
        mapOf("fact" to Schema.string("One short sentence")),
    )
    override fun describe(args: Map<String, JsonElement>) = "Remember: ${args.textOrNull("fact")}"

    override suspend fun run(args: Map<String, JsonElement>): JsonObject {
        memory.add(args.text("fact").take(200))
        return buildJsonObject { put("status", "saved") }
    }
}
