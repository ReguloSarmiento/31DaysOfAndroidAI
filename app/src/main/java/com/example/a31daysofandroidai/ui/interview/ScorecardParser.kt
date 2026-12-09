package com.example.a31daysofandroidai.ui.interview

data class ParsedScorecard(
    val score: Int,
    val strongest: String,
    val weakest: String,
    val studyNext: String,
)

private val SCORE_REGEX = Regex("""score\**\s*:\s*\**\s*(\d+)""", RegexOption.IGNORE_CASE)
private val LEADING_LIST_OR_BOLD_REGEX = Regex("""^[\s*\-•]+""")

fun parseScorecard(text: String): ParsedScorecard {
    val score = SCORE_REGEX.find(text)
        ?.groupValues
        ?.getOrNull(1)
        ?.toIntOrNull()
        ?.coerceIn(0, 10)
        ?: 0

    return ParsedScorecard(
        score = score,
        strongest = parseSection(text, "Strongest"),
        weakest = parseSection(text, "Weakest"),
        studyNext = parseSection(text, "Study next"),
    )
}

private fun parseSection(text: String, label: String): String {
    val sectionRegex = Regex("""(?i)\b${Regex.escape(label)}\**\s*:\s*\**\s*(.+)$""")
    for (rawLine in text.lines()) {
        val cleanedLine = rawLine.trim().replace(LEADING_LIST_OR_BOLD_REGEX, "")
        val match = sectionRegex.find(cleanedLine)
        if (match != null) {
            return match.groupValues[1]
                .trim()
                .removePrefix("**")
                .removeSuffix("**")
                .trim()
        }
    }
    return ""
}
