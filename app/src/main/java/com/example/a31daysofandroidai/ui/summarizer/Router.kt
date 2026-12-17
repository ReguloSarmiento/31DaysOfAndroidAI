package com.example.a31daysofandroidai.ui.summarizer

import com.example.a31daysofandroidai.data.ai.NO_INTERNET_MESSAGE
import com.example.a31daysofandroidai.data.ai.defaultRequestOptions
import com.example.a31daysofandroidai.data.ai.retryStreamBeforeFirstText
import com.google.mlkit.genai.common.GenAiException
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

sealed interface Route {
    data object OnDevice : Route
    data class Cloud(val why: String) : Route
    data class Blocked(val why: String) : Route
}

sealed interface Event {
    data class Source(val label: String) : Event
    data class Piece(val text: String) : Event
    data object Reset : Event
}

fun estimateTokens(text: String) = text.length / 4

fun chooseRoute(text: String, nanoReady: Boolean, cloudAllowed: Boolean): Route {
    if (text.length < 400) return Route.Blocked("Too short. Paste at least a few paragraphs.")
    val why = when {
        !nanoReady -> "Gemini Nano isn't available on this phone"
        estimateTokens(text) > 3_500 -> "Too long for on-device (limit about 4,000 tokens)"
        else -> return Route.OnDevice
    }
    return if (cloudAllowed) Route.Cloud(why) else Route.Blocked("$why, and the cloud is off.")
}

private val cloudModel = Firebase.ai(backend = GenerativeBackend.googleAI())
    .generativeModel(
        modelName = "gemini-3.5-flash-lite",
        requestOptions = defaultRequestOptions(),
    )

fun summarizeInCloud(text: String): Flow<String> =
    retryStreamBeforeFirstText {
        cloudModel.generateContentStream(
            "Summarise this in up to three short bullets. Start each bullet with \"* \". " +
                "Use only facts from the text.\n\n" + text
        ).map { it.text.orEmpty() }
    }

fun fallbackReason(e: GenAiException): String? = when {
    e.message?.contains("busy", ignoreCase = true) == true -> "Gemini Nano was busy"
    e.message?.contains("quota", ignoreCase = true) == true -> "On-device quota used up"
    e.message?.contains("large", ignoreCase = true) == true -> "Too long for on-device"
    else -> "On-device error ${e.message}"
}

fun summarizeWithFallback(
    text: String,
    nano: NanoSummarizer,
    cloudAllowed: Boolean,
    isOnline: () -> Boolean = { true },
) = flow {
    emit(Event.Source("On this phone · Gemini Nano"))
    try {
        nano.summarize(text).collect { emit(Event.Piece(it)) }
    } catch (e: GenAiException) {
        val why = fallbackReason(e)
        if (why == null || !cloudAllowed) throw e
        if (!isOnline()) throw IOException(NO_INTERNET_MESSAGE)
        emit(Event.Reset)
        emit(Event.Source("Cloud · $why"))
        summarizeInCloud(text).collect { emit(Event.Piece(it)) }
    }
}
