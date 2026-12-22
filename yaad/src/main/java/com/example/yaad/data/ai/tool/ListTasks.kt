package com.example.yaad.data.ai.tool

import com.example.yaad.data.task.TaskDao
import com.google.firebase.ai.type.FunctionDeclaration
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

class ListTasks(private val tasks: TaskDao) : YaadTool {
    override val name = "listTasks"
    override val changesThings = false
    override val declaration = FunctionDeclaration(
        name,
        "List the user's open tasks. Use it before adding tasks, and after, to check your work.",
        emptyMap(),
    )
    override fun describe(args: Map<String, JsonElement>) = "List tasks"

    override suspend fun run(args: Map<String, JsonElement>): JsonObject {
        val open = tasks.open()
        return buildJsonObject {
            putJsonArray("tasks") {
                open.forEach { t ->
                    add(buildJsonObject {
                        put("title", t.title)
                        put("due", t.due ?: "")
                    })
                }
            }
        }
    }
}
