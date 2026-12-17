package com.example.a31daysofandroidai.data.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

const val SAFE_TIMEOUT_MS: Long = 30_000L
const val NO_INTERNET_MESSAGE: String = "No internet. Connect and tap Retry."

fun defaultRequestOptions(): RequestOptions = RequestOptions(timeoutInMillis = SAFE_TIMEOUT_MS)

/**
 * Classifies AI failures into temporary (worth retrying automatically) and permanent
 * (fail fast with a user-understandable message).
 */
sealed interface AiError {
    val message: String
    val retry: Boolean

    data class Temporary(
        override val message: String,
    ) : AiError {
        override val retry: Boolean = true
    }

    data class Permanent(
        override val message: String,
    ) : AiError {
        override val retry: Boolean = false
    }
}

fun Throwable.toAiError(): AiError = when {
    this is IOException || cause is IOException ->
        AiError.Temporary(NO_INTERNET_MESSAGE)
    this is QuotaExceededException ->
        AiError.Temporary("Lots of people here. Trying again…")
    this is ServerException ->
        AiError.Temporary("The AI is busy. Trying again…")
    this is RequestTimeoutException ->
        AiError.Temporary("Taking too long. Check your internet.")
    this is PromptBlockedException ->
        AiError.Permanent("That was blocked. Try other words.")
    this is ResponseStoppedException ->
        AiError.Permanent("The AI stopped early. Try again.")
    this is InvalidAPIKeyException || this is ServiceDisabledException ->
        AiError.Permanent("App isn't set up right. Update it.")
    else ->
        AiError.Permanent("Something went wrong. Tap Retry.")
}

/**
 * Whether showing a manual Retry button makes sense for this failure.
 * Blocked prompts and misconfigured API keys/services cannot succeed by repeating the same request.
 */
fun Throwable.canManuallyRetry(): Boolean = when (this) {
    is PromptBlockedException,
    is InvalidAPIKeyException,
    is ServiceDisabledException -> false
    else -> true
}

/**
 * Executes [block] up to [times] attempts with exponential backoff and random jitter
 * for temporary errors. Permanent errors and [CancellationException] are rethrown immediately.
 */
suspend fun <T> withRetry(
    times: Int = 3,
    delayFn: suspend (Long) -> Unit = ::delay,
    jitterProvider: () -> Long = { Random.nextLong(250) },
    block: suspend () -> T,
): T {
    require(times >= 1) { "times must be at least 1" }
    var wait = 1_000L
    repeat(times - 1) {
        try {
            return block()
        } catch (e: Throwable) {
            if (e is CancellationException || !e.toAiError().retry) throw e
            delayFn(wait + jitterProvider())
            wait *= 2
        }
    }
    return block()
}

/**
 * Collects a streaming response with exponential backoff retries ONLY when a temporary error
 * occurs before any non-empty text chunk has been emitted. Once text starts arriving, errors
 * propagate immediately so the streamed answer never restarts mid-reply.
 */
fun retryStreamBeforeFirstText(
    times: Int = 3,
    delayFn: suspend (Long) -> Unit = ::delay,
    jitterProvider: () -> Long = { Random.nextLong(250) },
    streamFactory: () -> Flow<String>,
): Flow<String> = flow {
    require(times >= 1) { "times must be at least 1" }
    var wait = 1_000L
    var attempt = 0
    while (true) {
        var emittedAny = false
        try {
            streamFactory().collect { chunk ->
                if (chunk.isNotEmpty()) {
                    emittedAny = true
                }
                emit(chunk)
            }
            return@flow
        } catch (e: Throwable) {
            if (e is CancellationException ||
                emittedAny ||
                !e.toAiError().retry ||
                attempt >= times - 1
            ) {
                throw e
            }
            delayFn(wait + jitterProvider())
            wait *= 2
            attempt++
        }
    }
}

fun Context.isOnline(): Boolean {
    val cm = getSystemService(ConnectivityManager::class.java) ?: return false
    val activeNet = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(activeNet) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
