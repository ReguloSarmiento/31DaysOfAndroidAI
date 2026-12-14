package com.example.a31daysofandroidai.ui.localllm

import com.example.a31daysofandroidai.data.localllm.Bench
import com.example.a31daysofandroidai.data.localllm.ReplyStats
import java.io.File

enum class Sender {
    USER, MODEL
}

enum class LocalLlmScreenMode {
    CHAT, BENCH
}

data class ChatMessage(
    val id: String,
    val sender: Sender,
    val text: String,
    val stats: ReplyStats? = null,
)

sealed interface ModelLoadStatus {
    data object NotLoaded : ModelLoadStatus
    data object Loading : ModelLoadStatus
    data class Loaded(val backend: String, val loadTimeMs: Long) : ModelLoadStatus
    data class Error(val message: String, val isMissingFile: Boolean = false) : ModelLoadStatus
}

data class LocalLlmUiState(
    val loadStatus: ModelLoadStatus = ModelLoadStatus.NotLoaded,
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val isStreaming: Boolean = false,
    val errorMessage: String? = null,
    val adbPushCommand: String = "adb push Gemma3-1B-IT_multi-prefill-seq_q4_ekv4096.litertlm /sdcard/Android/data/com.example.a31daysofandroidai/files/gemma.litertlm",
    val screenMode: LocalLlmScreenMode = LocalLlmScreenMode.CHAT,
    val modelFiles: List<File> = emptyList(),
    val selectedFiles: Set<String> = emptySet(),
    val isBenchmarking: Boolean = false,
    val benchProgressText: String = "",
    val benchResults: List<Bench> = emptyList(),
    val modelState: ModelState = ModelState.NotDownloaded,
)
