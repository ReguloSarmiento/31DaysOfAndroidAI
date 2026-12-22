package com.example.yaad.data.ai.agent

import com.google.firebase.ai.Chat
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FunctionCallPart

/**
 * Represents a single turn/response from the model during an agent execution loop.
 */
data class Turn(
    val text: String?,
    val calls: List<FunctionCallPart>,
    val tokens: Int,
)

/**
 * Abstraction layer for model communication, enabling unit testing with a fake brain.
 */
fun interface Brain {
    suspend fun send(message: Content): Turn
}

class GeminiBrain(private val chat: Chat) : Brain {
    override suspend fun send(message: Content): Turn {
        val reply = chat.sendMessage(message)
        return Turn(
            text = reply.text,
            calls = reply.functionCalls,
            tokens = reply.usageMetadata?.totalTokenCount ?: 0,
        )
    }
}
