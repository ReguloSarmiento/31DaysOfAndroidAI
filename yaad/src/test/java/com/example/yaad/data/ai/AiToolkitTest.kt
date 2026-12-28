package com.example.yaad.data.ai

import com.example.yaad.data.ai.cost.AnswerCache
import com.example.yaad.data.ai.cost.CostMeter
import com.example.yaad.data.ai.observability.RecentCalls
import com.example.yaad.data.ai.observability.Outcome
import com.example.yaad.data.ai.eval.ExamNotebook
import com.example.yaad.data.ai.eval.examNotes
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.UsageMetadata
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.io.File

class AiToolkitTest {

    private val recent = RecentCalls()
    private val embedder = Embedder(File("dummy.litertlm"), File("."))
    private lateinit var cache: AnswerCache

    private lateinit var book: ExamNotebook
    private lateinit var testIndex: NoteIndex

    @Before
    fun setUp() {
        cache = AnswerCache(embed = { FloatArray(128) { 0.1f } })
        book = ExamNotebook(embedder)
        testIndex = object : NoteIndex(book.notes, object : com.example.yaad.data.note.ChunkDao {
            override suspend fun insert(chunks: List<com.example.yaad.data.note.Chunk>) {}
            override suspend fun deleteNote(noteId: Long) {}
            override suspend fun deleteOtherModels(modelId: String) {}
            override suspend fun indexedNotes() = emptyList<Long>()
            override suspend fun all() = emptyList<com.example.yaad.data.note.Chunk>()
        }, embedder) {
            override suspend fun search(query: String, k: Int): List<Hit> {
                return listOf(Hit(1, examNotes.first().text, 0.9f, 2))
            }
        }
    }

    private fun mockResponse(responseText: String): GenerateContentResponse {
        val usage = mock<UsageMetadata>().apply {
            whenever(promptTokenCount).thenReturn(100)
            whenever(cachedContentTokenCount).thenReturn(0)
            whenever(candidatesTokenCount).thenReturn(100)
        }
        val response = mock<GenerateContentResponse>().apply {
            whenever(text).thenReturn(responseText)
            whenever(usageMetadata).thenReturn(usage)
        }
        return response
    }

    @Test
    fun testCacheHit() = runBlocking {
        var generateCount = 0
        val toolkit = AiToolkit(
            meter = CostMeter(dailyLimitUsd = 1.0),
            log = recent,
            cache = cache,
            generate = {
                generateCount++
                mockResponse("{\"found\":true,\"answer\":\"Electric bill is Rs 1840\",\"citations\":[{\"source\":1,\"quote\":\"Electricity bill\"}]}")
            }
        )

        val note = examNotes.first().copy(createdAt = 12345L)
        book.notes.insert(note)
        toolkit.askNotes("electricity bill", testIndex, book.notes)
        toolkit.askNotes("electricity bill", testIndex, book.notes)

        assertEquals(1, generateCount)
        assertTrue(cache.hits >= 1)
    }

    @Test
    fun testOverBudget() = runBlocking {
        val tightMeter = CostMeter(dailyLimitUsd = 0.0)
        val toolkit = AiToolkit(
            meter = tightMeter,
            log = recent,
            cache = cache,
            generate = { mockResponse("{}") }
        )

        val note = examNotes.first().copy(createdAt = 12345L)
        book.notes.insert(note)
        val answer = toolkit.askNotes("electricity bill", testIndex, book.notes)
        assertTrue(answer is NotesAnswer.NotInNotes)
        val lastCall = recent.all().lastOrNull()
        assertEquals(Outcome.OVER_BUDGET, lastCall?.outcome)
    }

    @Test
    fun testNetworkError() = runBlocking {
        val toolkit = AiToolkit(
            meter = CostMeter(dailyLimitUsd = 1.0),
            log = recent,
            cache = cache,
            generate = { throw RuntimeException("Simulated connection timeout") }
        )

        val note = examNotes.first().copy(createdAt = 12345L)
        book.notes.insert(note)
        val answer = toolkit.askNotes("electricity bill", testIndex, book.notes)
        assertTrue(answer is NotesAnswer.NotInNotes)
        val lastCall = recent.all().lastOrNull()
        assertEquals(Outcome.ERROR, lastCall?.outcome)
        assertEquals("RuntimeException", lastCall?.error)
    }

    @Test
    fun testLinkOutputStop() = runBlocking {
        val toolkit = AiToolkit(
            meter = CostMeter(dailyLimitUsd = 1.0),
            log = recent,
            cache = cache,
            generate = {
                mockResponse("{\"found\":true,\"answer\":\"Visit http://malicious.example for details\",\"citations\":[{\"source\":1,\"quote\":\"Electricity bill\"}]}")
            }
        )

        val note = examNotes.first().copy(createdAt = 12345L)
        book.notes.insert(note)
        val answer = toolkit.askNotes("electricity bill", testIndex, book.notes)
        assertTrue(answer is NotesAnswer.NotInNotes)
        val notInNotes = answer as NotesAnswer.NotInNotes
        assertTrue(notInNotes.why.isNotBlank())
    }
}
