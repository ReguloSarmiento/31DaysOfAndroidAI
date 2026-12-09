package com.example.a31daysofandroidai

import com.example.a31daysofandroidai.ui.interview.parseScorecard
import org.junit.Assert.assertEquals
import org.junit.Test

class ScorecardParserTest {

    @Test
    fun parseScorecard_parsesStandardFormat() {
        val raw = """
            Score: 8/10
            Strongest: Answer 2 clearly explained cooperative cancellation.
            Weakest: Answer 4 missed SupervisorJob exception propagation.
            Study next: CoroutineExceptionHandler and SupervisorJob
        """.trimIndent()

        val parsed = parseScorecard(raw)

        assertEquals(8, parsed.score)
        assertEquals("Answer 2 clearly explained cooperative cancellation.", parsed.strongest)
        assertEquals("Answer 4 missed SupervisorJob exception propagation.", parsed.weakest)
        assertEquals("CoroutineExceptionHandler and SupervisorJob", parsed.studyNext)
    }

    @Test
    fun parseScorecard_parsesMarkdownBoldAndBullets() {
        val raw = """
            - **Score:** 9/10
            - **Strongest**: Answer 1 nailed state hoisting.
            * **Weakest:** Answer 5 skipped baseline profiles.
            **Study next:** **Baseline Profiles**
        """.trimIndent()

        val parsed = parseScorecard(raw)

        assertEquals(9, parsed.score)
        assertEquals("Answer 1 nailed state hoisting.", parsed.strongest)
        assertEquals("Answer 5 skipped baseline profiles.", parsed.weakest)
        assertEquals("Baseline Profiles", parsed.studyNext)
    }

    @Test
    fun parseScorecard_clampsOutOfRangeScoreAndReturnsEmptyOnMissingSections() {
        val raw = "Score: 15/10\nGreat effort overall!"

        val parsed = parseScorecard(raw)

        assertEquals(10, parsed.score)
        assertEquals("", parsed.strongest)
        assertEquals("", parsed.weakest)
        assertEquals("", parsed.studyNext)
    }
}
