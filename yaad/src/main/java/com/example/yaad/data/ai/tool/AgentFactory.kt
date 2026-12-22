package com.example.yaad.data.ai.tool

import android.content.Context
import com.example.yaad.data.ai.agent.Agent
import com.example.yaad.data.ai.agent.GeminiBrain
import com.example.yaad.data.task.TaskDao

fun newAgent(
    context: Context,
    tasks: TaskDao,
    memory: Memory,
    gate: ApprovalGate,
    onPlan: (List<String>) -> Unit,
): Agent {
    val tools = listOf(
        MakePlan(onPlan),
        SearchNotes(),
        ListTasks(tasks),
        CreateTask(tasks),
        SetReminder(context),
        Remember(memory),
    )
    val chat = toolModel(tools, agentRules(memory)).startChat()
    return Agent(GeminiBrain(chat), ToolRunner(tools, gate::ask))
}

fun agentRules(memory: Memory) = """
    Work towards the user's goal in small steps:
    1. If it needs more than one step, call makePlan first.
    2. Look things up before you act. Act on facts from the notes, not guesses.
    3. If a tool returns an error, read it and fix the input, or tell the user. Don't repeat the same call.
    4. After you add tasks, call listTasks and check they are right.
    5. Finish with a short summary: what you did, what you skipped and why.
    What you remember about the user:
    ${memory.facts().joinToString("; ").ifEmpty { "nothing yet" }}
""".trimIndent()
