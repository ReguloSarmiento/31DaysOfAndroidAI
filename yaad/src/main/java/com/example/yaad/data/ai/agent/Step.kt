package com.example.yaad.data.ai.agent

/**
 * Sealed interface representing the discrete execution steps emitted by the [Agent] flow.
 */
sealed interface Step {
    data class Calling(val tool: String, val args: String) : Step
    data class Result(val tool: String, val ok: Boolean, val text: String) : Step
    data class Answer(val text: String, val changes: List<String>, val steps: Int, val tokens: Int) : Step
    data class Stopped(val why: String, val changes: List<String>) : Step
}
