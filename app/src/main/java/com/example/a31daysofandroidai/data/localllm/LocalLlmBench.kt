package com.example.a31daysofandroidai.data.localllm

import android.content.Context
import android.os.Debug
import com.google.ai.edge.litertlm.SamplerConfig
import java.io.File

data class Probe(
    val question: String,
    val mustContain: List<String>,
)

val PROBES = listOf(
    Probe("What is the capital of Australia? One word.", listOf("canberra")),
    Probe("What is 17 times 23? Only the number.", listOf("391")),
    Probe("How many days are in a leap year? Only the number.", listOf("366")),
    Probe("Translate 'thank you' into French.", listOf("merci")),
    Probe("Is Kotlin statically typed? Answer yes or no.", listOf("yes")),
    Probe("Reply with only this JSON: {\"ok\": true}", listOf("\"ok\"", "true")),
    Probe("Which Android API runs deferrable background work that must survive a reboot? Two words or less.", listOf("workmanager")),
    Probe("Spell the word Android backwards, letters only.", listOf("diordna")),
)

const val SPEED_PROMPT = "Explain in about 120 words how an Android app should handle a slow network."

val CHAT_SAMPLER = SamplerConfig(topK = 40, topP = 0.95, temperature = 0.7)
val GREEDY_SAMPLER = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.1)

data class Bench(
    val name: String,
    val fileMb: Long,
    val loadMs: Long,
    val ramMb: Int,
    val passed: Int,
    val total: Int,
    val tokensPerSecond: Double,
    val backend: String,
)

fun pssMb(): Int = Debug.MemoryInfo()
    .also { Debug.getMemoryInfo(it) }.totalPss / 1024

suspend fun bench(context: Context, file: File, onProgress: (String) -> Unit = {}): Bench {
    val llm = LocalLlm(context)
    val before = pssMb()
    onProgress("Loading ${file.name}...")
    val loadMs = llm.load(file)
    val ramMb = pssMb() - before
    try {
        var passed = 0
        for ((index, probe) in PROBES.withIndex()) {
            onProgress("Benching ${file.name}... probe ${index + 1} of ${PROBES.size}")
            llm.newChat(GREEDY_SAMPLER)
            val answer = StringBuilder()
            llm.sendMeasured(probe.question) { answer.append(it) }
            if (probe.mustContain.all { answer.contains(it, ignoreCase = true) }) {
                passed++
            }
        }
        onProgress("Measuring speed for ${file.name}...")
        val speeds = List(3) {
            llm.newChat(GREEDY_SAMPLER)
            llm.sendMeasured(SPEED_PROMPT) {}.tokensPerSecond
        }.sorted()
        return Bench(
            name = file.name,
            fileMb = file.length() / 1_000_000,
            loadMs = loadMs,
            ramMb = ramMb.coerceAtLeast(0),
            passed = passed,
            total = PROBES.size,
            tokensPerSecond = speeds[1],
            backend = llm.backend,
        )
    } finally {
        llm.close()
    }
}
