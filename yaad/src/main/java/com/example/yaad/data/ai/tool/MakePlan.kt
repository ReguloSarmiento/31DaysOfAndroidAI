package com.example.yaad.data.ai.tool

import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.Schema
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

class MakePlan(private val onPlan: (List<String>) -> Unit) : YaadTool {
    override val name = "makePlan"
    override val changesThings = false
    override val declaration = FunctionDeclaration(
        name,
        "Show the user your plan. Call this first when a goal needs more than one step.",
        mapOf("steps" to Schema.array(Schema.string(), "2 to 5 short steps")),
    )
    override fun describe(args: Map<String, JsonElement>) = "Show the plan"

    override suspend fun run(args: Map<String, JsonElement>): JsonObject {
        val steps = (args["steps"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        if (steps.size !in 2..5) throw ToolError("Give 2 to 5 steps")
        onPlan(steps)
        return buildJsonObject { put("status", "shown") }
    }
}
