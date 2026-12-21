package com.example.yaad.data.ai.tool

import com.google.firebase.ai.type.FunctionCallPart
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class ToolRunner(val tools: List<YaadTool>, private val approve: suspend (String) -> Boolean) {
    suspend fun run(call: FunctionCallPart): JsonObject {
        val tool = tools.find { it.name == call.name }
            ?: return error("There is no tool called ${call.name}")
        return try {
            if (tool.changesThings && !approve(tool.describe(call.args))) {
                error("The user said no. Don't try it again.")
            } else {
                tool.run(call.args)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ToolError) {
            error(e.message!!)
        } catch (e: Exception) {
            error("The tool failed. Tell the user.")
        }
    }

    private fun error(text: String) = buildJsonObject { put("error", text) }
}
