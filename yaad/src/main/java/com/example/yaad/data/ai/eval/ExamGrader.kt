package com.example.yaad.data.ai.eval

import com.example.yaad.data.ai.NotesAnswer

private fun String.normal() = lowercase().replace(",", "").replace(Regex("\\s+"), " ")

/**
 * Grades an AI answer against an evaluation case.
 */
fun grade(case: Case, answer: NotesAnswer): Pair<Boolean, String> = when (answer) {
    is NotesAnswer.NotInNotes ->
        if (case.kind == Kind.NOT_IN_NOTES) true to "Said it's not in the notes"
        else false to "Said it's not in the notes, but it is"
    is NotesAnswer.Grounded -> {
        val text = answer.text.normal()
        val missing = case.mustSay.filter { word ->
            word.split("|").none { it.normal() in text }
        }
        val cited = case.cite == null || answer.citations.any { it.source.note.title == case.cite }
        when {
            case.kind == Kind.NOT_IN_NOTES -> false to "Answered, but the notes don't say"
            missing.isNotEmpty() -> false to "Missing: ${missing.joinToString()}"
            !cited -> false to "Didn't quote ${case.cite}"
            else -> true to "Pass"
        }
    }
}

/**
 * Identifies regressions (questions passed in previous run but failing now).
 */
fun regressions(before: Set<String>, now: List<Graded>): List<Graded> =
    now.filter { !it.passed && it.case.question in before }
