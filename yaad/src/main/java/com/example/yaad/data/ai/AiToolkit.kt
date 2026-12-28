package com.example.yaad.data.ai

import com.example.yaad.data.ai.attack.buildSafePrompt
import com.example.yaad.data.ai.attack.outputProblems
import com.example.yaad.data.ai.cost.AnswerCache
import com.example.yaad.data.ai.cost.CostMeter
import com.example.yaad.data.ai.cost.OverBudget
import com.example.yaad.data.ai.cost.notesVersion
import com.example.yaad.data.ai.observability.AiLog
import com.example.yaad.data.ai.observability.observed
import com.example.yaad.data.note.NoteDao
import com.google.firebase.ai.type.GenerateContentResponse
import kotlin.coroutines.cancellation.CancellationException

/**
 * Centralized toolkit routing all Week 4 AI calls through budget checks, observability logging,
 * fenced prompts, output verification, and semantic answer caching.
 */
class AiToolkit(
    private val meter: CostMeter,
    private val log: AiLog,
    private val cache: AnswerCache,
    private val model: String = GEMINI_MODEL,
    private val generate: suspend (prompt: String) -> GenerateContentResponse,
) {
    suspend fun askNotes(question: String, index: NoteIndex, notes: NoteDao): NotesAnswer {
        val version = notesVersion(notes)
        cache.get(question, version)?.let { return it }
        val sources = gather(question, index, notes)
        if (sources.isEmpty()) return NotesAnswer.NotInNotes("No note is close to this question.", 0)
        val reply = try {
            observed("ask_notes", model, log, meter) {
                generate(buildSafePrompt(question, sources))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: OverBudget) {
            return NotesAnswer.NotInNotes(e.message!!, 0)
        } catch (e: Exception) {
            println("AITOOLKIT EXCEPTION: ${e.javaClass.name}: ${e.message}")
            e.printStackTrace()
            return NotesAnswer.NotInNotes("Yaad couldn't answer right now. Try again in a minute.", 0)
        }
        println("AIREPLY text=${reply.text}")
        val answer = checkAnswer(reply.text.orEmpty(), sources)
        println("ANSWER result=$answer")
        if (answer is NotesAnswer.Grounded) {
            val problems = outputProblems(answer.text, sources)
            if (problems.isNotEmpty()) {
                return NotesAnswer.NotInNotes("I stopped this answer because it had ${problems.first()}.", sources.size)
            }
        }
        cache.put(question, version, answer)
        return answer
    }
}
