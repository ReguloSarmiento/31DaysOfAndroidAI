package com.example.yaad.data.ai.agent

import com.example.yaad.data.ai.tool.ToolRunner
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.JsonPrimitive

/**
 * Core Agent loop runner that coordinates the model [Brain] and [ToolRunner] over multiple steps,
 * tracking token limits, change history, and stuck tool call detection.
 */
class Agent(
    private val brain: Brain,
    private val runner: ToolRunner,
    private val maxSteps: Int = 8,
    private val maxTokens: Int = 40_000,
) {
    fun run(goal: String): Flow<Step> = flow {
        val changes = mutableListOf<String>()
        val seen = HashMap<String, Int>()
        var tokens = 0
        var message = content { text(goal) }

        for (step in 1..maxSteps) {
            val turn = try {
                brain.send(message)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emit(Step.Stopped("Couldn't reach the model: ${e.message}", changes))
                return@flow
            }

            tokens += turn.tokens
            if (turn.calls.isEmpty()) {
                emit(Step.Answer(turn.text.orEmpty(), changes, step, tokens))
                return@flow
            }
            if (tokens > maxTokens) {
                emit(Step.Stopped("Token limit reached ($tokens)", changes))
                return@flow
            }

            val results = turn.calls.map { call ->
                val key = "${call.name} ${call.args}"
                val times = (seen[key] ?: 0) + 1
                seen[key] = times
                if (times > 2) {
                    emit(Step.Stopped("Stuck: called ${call.name} $times times with the same input", changes))
                    return@flow
                }
                emit(Step.Calling(call.name, call.args.toString()))
                val result = runner.run(call)
                val ok = "error" !in result
                val tool = runner.tools.find { it.name == call.name }
                val already = result["status"] == JsonPrimitive("already exists")
                if (ok && !already && tool?.changesThings == true) {
                    changes += tool.describe(call.args)
                    seen.clear()
                    seen[key] = times
                }
                emit(Step.Result(call.name, ok, result.toString()))
                FunctionResponsePart(call.name, result, call.id)
            }
            message = content { results.forEach { part(it) } }
        }
        emit(Step.Stopped("Stopped after $maxSteps steps", changes))
    }
}
