package com.example.yaad

import com.example.yaad.data.ai.PhotoResult
import com.example.yaad.data.ai.parseNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteParserTest {

    @Test
    fun parseNote_parsesCompleteBillPayload() {
        val json = """
            {
              "readable": true,
              "kind": "bill",
              "title": "BESCOM electricity bill",
              "text": "Account 12345\nTotal due 1840\nPay by 2026-12-18",
              "date": "2026-12-18",
              "amount": 1840.0,
              "todos": ["Pay electricity bill", "Download receipt"],
              "unsure": ["customer no."]
            }
        """.trimIndent()

        val result = parseNote(json, "/files/photo-1.jpg")

        assertTrue(result is PhotoResult.Read)
        val read = result as PhotoResult.Read
        assertEquals("bill", read.note.kind)
        assertEquals("BESCOM electricity bill", read.note.title)
        assertEquals("2026-12-18", read.note.date)
        assertEquals(1840.0, read.note.amount!!, 0.001)
        assertEquals("Pay electricity bill\nDownload receipt", read.note.todos)
        assertEquals("/files/photo-1.jpg", read.note.photoPath)
        assertEquals(listOf("customer no."), read.unsure)
    }

    @Test
    fun parseNote_keepsJsonNullFieldsAsKotlinNull() {
        val json = """
            {
              "readable": true,
              "kind": "whiteboard",
              "title": "Sprint retro",
              "text": "Keep shipping small PRs",
              "date": null,
              "amount": null,
              "todos": [],
              "unsure": []
            }
        """.trimIndent()

        val result = parseNote(json, null) as PhotoResult.Read

        assertNull(result.note.date)
        assertNull(result.note.amount)
        assertEquals("", result.note.todos)
        assertTrue(result.unsure.isEmpty())
    }

    @Test
    fun parseNote_dropsLiteralNullDateImpossibleDateAndNonPositiveAmount() {
        val json = """
            {
              "readable": true,
              "kind": "unknown_kind",
              "title": "   ",
              "text": "Some readable notes",
              "date": "2026-02-30",
              "amount": -15.0,
              "todos": ["", "Check meter"],
              "unsure": ["  "]
            }
        """.trimIndent()

        val result = parseNote(json, null) as PhotoResult.Read

        assertEquals("other", result.note.kind)
        assertEquals("Untitled", result.note.title)
        assertNull(result.note.date)
        assertNull(result.note.amount)
        assertEquals("Check meter", result.note.todos)
        assertTrue(result.unsure.isEmpty())
    }

    @Test
    fun parseNote_dropsLiteralNullStringDateAndZeroAmount() {
        val json = """
            {
              "readable": true,
              "kind": "handwritten",
              "title": "Grocery list",
              "text": "Milk and eggs",
              "date": "null",
              "amount": 0,
              "todos": [],
              "unsure": []
            }
        """.trimIndent()

        val result = parseNote(json, null) as PhotoResult.Read

        assertNull(result.note.date)
        assertNull(result.note.amount)
    }

    @Test
    fun parseNote_returnsUnreadableWhenFlagFalseOrTextBlank() {
        val blurryJson = """
            {
              "readable": false,
              "kind": "other",
              "title": "Blurry",
              "text": "unreadable",
              "date": null,
              "amount": null,
              "todos": [],
              "unsure": []
            }
        """.trimIndent()
        val emptyTextJson = """
            {
              "readable": true,
              "kind": "other",
              "title": "Blank",
              "text": "   ",
              "date": null,
              "amount": null,
              "todos": [],
              "unsure": []
            }
        """.trimIndent()

        assertTrue(parseNote(blurryJson, null) is PhotoResult.Unreadable)
        assertTrue(parseNote(emptyTextJson, null) is PhotoResult.Unreadable)
    }
}
