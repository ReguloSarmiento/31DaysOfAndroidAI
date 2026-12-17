package com.example.yaad

import com.example.yaad.data.ai.AiError
import com.example.yaad.data.ai.NO_INTERNET_MESSAGE
import com.example.yaad.data.ai.toAiError
import com.example.yaad.data.ai.withRetry
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeTest {

    @Test
    fun toAiError_classifiesIoAndWrappedIoAsTemporary() {
        val direct = IOException("timeout").toAiError()
        assertTrue(direct is AiError.Temporary)
        assertTrue(direct.retry)
        assertEquals(NO_INTERNET_MESSAGE, direct.message)

        val wrapped = RuntimeException("wrapper", IOException("reset")).toAiError()
        assertTrue(wrapped is AiError.Temporary)
        assertTrue(wrapped.retry)
        assertEquals(NO_INTERNET_MESSAGE, wrapped.message)
    }

    @Test
    fun toAiError_classifiesUnknownAsPermanent() {
        val unknown = IllegalStateException("unexpected").toAiError()
        assertTrue(unknown is AiError.Permanent)
        assertFalse(unknown.retry)
        assertEquals("Something went wrong. Tap Retry.", unknown.message)
    }

    @Test
    fun withRetry_retriesTemporaryWithExponentialBackoffAndSucceedsOnThirdAttempt() = runTest {
        var attempts = 0
        val delays = mutableListOf<Long>()

        val result = withRetry(
            times = 3,
            delayFn = { delays += it },
            jitterProvider = { 100L },
        ) {
            attempts++
            if (attempts < 3) throw IOException("transient")
            "ok"
        }

        assertEquals("ok", result)
        assertEquals(3, attempts)
        assertEquals(listOf(1_100L, 2_100L), delays)
    }

    @Test
    fun withRetry_throwsAfterMaxAttempts() = runTest {
        var attempts = 0
        val delays = mutableListOf<Long>()

        val thrown = runCatching {
            withRetry(
                times = 3,
                delayFn = { delays += it },
                jitterProvider = { 50L },
            ) {
                attempts++
                throw IOException("still down")
            }
        }.exceptionOrNull()

        assertTrue(thrown is IOException)
        assertEquals(3, attempts)
        assertEquals(listOf(1_050L, 2_050L), delays)
    }

    @Test
    fun withRetry_doesNotRetryPermanentOrCancellation() = runTest {
        var permanentAttempts = 0
        val delays = mutableListOf<Long>()

        val permError = runCatching {
            withRetry(
                times = 3,
                delayFn = { delays += it },
                jitterProvider = { 0L },
            ) {
                permanentAttempts++
                throw IllegalArgumentException("bad input")
            }
        }.exceptionOrNull()

        assertTrue(permError is IllegalArgumentException)
        assertEquals(1, permanentAttempts)
        assertTrue(delays.isEmpty())

        var cancelAttempts = 0
        val cancelError = runCatching {
            withRetry(
                times = 3,
                delayFn = { delays += it },
                jitterProvider = { 0L },
            ) {
                cancelAttempts++
                throw CancellationException("cancelled")
            }
        }.exceptionOrNull()

        assertTrue(cancelError is CancellationException)
        assertEquals(1, cancelAttempts)
        assertTrue(delays.isEmpty())
    }
}
