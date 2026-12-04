package com.example.a31daysofandroidai

import com.example.a31daysofandroidai.ui.roast.parseRoastResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RoastParserTest {

    @Test
    fun parseRoastResponse_parsesSingleLineFields() {
        val raw = """
            Roast: Three !! in one line. That's a trust exercise.
            Fix: val name = user?.profile?.name ?: "Guest"
            Score: 2/10
        """.trimIndent()

        val parsed = parseRoastResponse(raw)

        assertNotNull(parsed)
        assertEquals("Three !! in one line. That's a trust exercise.", parsed?.roast)
        assertEquals("val name = user?.profile?.name ?: \"Guest\"", parsed?.fix)
        assertEquals(2, parsed?.score)
    }

    @Test
    fun parseRoastResponse_parsesMultiLineFixAndStripsCodeFences() {
        val raw = """
            Roast: GlobalScope will outlive the phone.
            Fix:
            ```kotlin
            viewModelScope.launch {
                loadUsers()
            }
            ```
            Score: 3/10
        """.trimIndent()

        val parsed = parseRoastResponse(raw)

        assertNotNull(parsed)
        assertEquals("GlobalScope will outlive the phone.", parsed?.roast)
        assertEquals("viewModelScope.launch {\n    loadUsers()\n}", parsed?.fix)
        assertEquals(3, parsed?.score)
    }

    @Test
    fun parseRoastResponse_returnsNullWhenAnyLabelIsMissing() {
        val plainReply = "Consider using safe calls instead of !!."
        val missingScore = """
            Roast: Looks risky.
            Fix: val x = y ?: 0
        """.trimIndent()
        val missingFix = """
            Roast: Looks risky.
            Score: 4/10
        """.trimIndent()

        assertNull(parseRoastResponse(plainReply))
        assertNull(parseRoastResponse(missingScore))
        assertNull(parseRoastResponse(missingFix))
    }
}
