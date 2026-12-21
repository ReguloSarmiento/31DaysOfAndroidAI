package com.example.yaad.data.ai.tool

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

class ApprovalGate {
    class Request(val text: String, val answer: CompletableDeferred<Boolean>)
    val pending = MutableStateFlow<Request?>(null)

    suspend fun ask(text: String): Boolean {
        val request = Request(text, CompletableDeferred())
        pending.value = request
        try {
            return request.answer.await()
        } finally {
            pending.value = null
        }
    }
}
