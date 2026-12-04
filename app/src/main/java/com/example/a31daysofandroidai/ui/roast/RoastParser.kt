package com.example.a31daysofandroidai.ui.roast

data class ParsedRoast(
    val roast: String,
    val fix: String,
    val score: Int,
)

private enum class Section { ROAST, FIX, SCORE }

private val SCORE_NUMBER_REGEX = Regex("""(\d+)""")

/**
 * Parses lines starting with "Roast:", "Fix:" (which may span multiple lines), and "Score:".
 * Returns null when any required label is missing so the UI can display the plain reply instead.
 */
fun parseRoastResponse(response: String): ParsedRoast? {
    var currentSection: Section? = null
    val roastLines = mutableListOf<String>()
    val fixLines = mutableListOf<String>()
    val scoreLines = mutableListOf<String>()

    for (rawLine in response.lines()) {
        val trimmed = rawLine.trimStart()
        when {
            trimmed.startsWith("Roast:", ignoreCase = true) -> {
                currentSection = Section.ROAST
                val value = trimmed.substringAfter(":").trim()
                if (value.isNotEmpty()) roastLines += value
            }

            trimmed.startsWith("Fix:", ignoreCase = true) -> {
                currentSection = Section.FIX
                val value = rawLine.substringAfter(":").trimStart()
                if (value.isNotEmpty()) fixLines += value
            }

            trimmed.startsWith("Score:", ignoreCase = true) -> {
                currentSection = Section.SCORE
                val value = trimmed.substringAfter(":").trim()
                if (value.isNotEmpty()) scoreLines += value
            }

            else -> when (currentSection) {
                Section.ROAST -> roastLines += rawLine
                Section.FIX -> fixLines += rawLine
                Section.SCORE -> scoreLines += rawLine
                null -> Unit
            }
        }
    }

    val roast = roastLines.joinToString("\n").trim()
    val fix = stripCodeFences(fixLines.joinToString("\n").trim())
    val scoreText = scoreLines.joinToString(" ").trim()
    val score = SCORE_NUMBER_REGEX.find(scoreText)?.groupValues?.get(1)?.toIntOrNull()

    if (roast.isEmpty() || fix.isEmpty() || score == null) return null

    return ParsedRoast(
        roast = roast,
        fix = fix,
        score = score.coerceIn(0, 10),
    )
}

private fun stripCodeFences(text: String): String {
    val lines = text.lines()
    if (lines.size >= 2 && lines.first().trim().startsWith("```") && lines.last().trim() == "```") {
        return lines.subList(1, lines.size - 1).joinToString("\n").trim()
    }
    return if (text.startsWith("```") && text.endsWith("```") && text.length >= 6) {
        text.removePrefix("```").removeSuffix("```").trim()
    } else {
        text
    }
}
