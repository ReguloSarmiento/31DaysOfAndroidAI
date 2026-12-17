package com.example.a31daysofandroidai.data.harness

import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import com.example.a31daysofandroidai.data.ai.defaultRequestOptions
import com.example.a31daysofandroidai.data.ai.retryStreamBeforeFirstText
import com.example.a31daysofandroidai.data.localllm.GREEDY_SAMPLER
import com.example.a31daysofandroidai.data.localllm.LocalLlm
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout

enum class Where { DEVICE, CLOUD }

interface InferenceEngine {
    val name: String
    val where: Where
    suspend fun prepare()
    fun generate(prompt: String): Flow<String>
    fun close()
}

data class Task(val name: String, val prompt: String)

class DeviceEngine(
    context: Context, private val file: File,
) : InferenceEngine {
    private val llm = LocalLlm(context)
    override val name get() = "Device · ${file.nameWithoutExtension} (${llm.backend})"
    override val where = Where.DEVICE
    override suspend fun prepare() { llm.load(file) }
    override fun generate(prompt: String): Flow<String> {
        llm.newChat(GREEDY_SAMPLER)
        return llm.send(prompt)
    }
    override fun close() = llm.close()
}

class CloudEngine(
    private val modelName: String = "gemini-3.5-flash-lite",
    private val enableRetry: Boolean = true,
) : InferenceEngine {
    private val model =
        Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel(
                modelName = modelName,
                requestOptions = defaultRequestOptions(),
            )
    override val name get() = "Cloud · $modelName"
    override val where = Where.CLOUD
    override suspend fun prepare() = Unit
    override fun generate(prompt: String): Flow<String> =
        if (enableRetry) {
            retryStreamBeforeFirstText {
                model.generateContentStream(prompt).map { it.text.orEmpty() }
            }
        } else {
            model.generateContentStream(prompt).map { it.text.orEmpty() }
        }
    override fun close() = Unit
}

data class RunResult(
    val engine: String, val task: String,
    val ttftMs: Long?, val totalMs: Long,
    val tokensPerSecond: Double?, val outTokens: Int,
    val error: String?, val thermal: Int,
)

suspend fun measure(
    context: Context, engine: InferenceEngine, task: Task,
): RunResult {
    val start = SystemClock.elapsedRealtime()
    var first = 0L
    var chars = 0
    var firstChars = 0
    val error = try {
        withTimeout(60_000) {
            engine.generate(task.prompt).collect { piece ->
                if (first == 0L) {
                    first = SystemClock.elapsedRealtime()
                    firstChars = piece.length
                }
                chars += piece.length
            }
        }
        null
    } catch (e: TimeoutCancellationException) {
        "timeout"
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        e.javaClass.simpleName
    }
    val end = SystemClock.elapsedRealtime()
    val decodeS = (end - first).coerceAtLeast(1) / 1000.0
    return RunResult(
        engine = engine.name, task = task.name,
        ttftMs = if (first > 0) first - start else null,
        totalMs = end - start,
        tokensPerSecond = if (first > 0)
            ((chars - firstChars) / 4.0) / decodeS else null,
        outTokens = chars / 4,
        error = error,
        thermal = context.getSystemService(
            PowerManager::class.java).currentThermalStatus,
    )
}

val TASKS = listOf(
    Task("short", "In one sentence, what does a ViewModel do in Android?"),
    Task("summary", "Summarise in three bullets: Android's WorkManager is an API that makes it easy to schedule deferrable, asynchronous background work that is expected to run even if the app exits or the device restarts."),
    Task("json", "Reply with only JSON with keys name, city, date: 'Priya flies to Pune on 14 March.'"),
)

data class EngineReport(
    val engine: String, val prepareMs: Long,
    val runs: List<RunResult>,
)

suspend fun runHarness(
    context: Context, engines: List<InferenceEngine>,
    runs: Int = 5, onProgress: (String) -> Unit,
): List<EngineReport> = engines.map { engine ->
    val t0 = SystemClock.elapsedRealtime()
    engine.prepare()
    val prepareMs = SystemClock.elapsedRealtime() - t0
    try {
        val results = mutableListOf<RunResult>()
        for (task in TASKS) {
            measure(context, engine, task) // warm-up
            repeat(runs) { i ->
                onProgress("${engine.name} · ${task.name} · run ${i + 1} of $runs")
                results += measure(context, engine, task)
            }
        }
        EngineReport(engine.name, prepareMs, results)
    } finally {
        engine.close()
    }
}

fun <T : Comparable<T>> List<T>.pct(p: Double): T? =
    if (isEmpty()) null
    else sorted()[((size - 1) * p).roundToInt()]

data class Row(
    val engine: String, val task: String,
    val ttftMedian: Long?, val ttftP90: Long?,
    val tpsMedian: Double?, val totalMedian: Long?,
    val errors: Int, val runs: Int,
)

fun EngineReport.rows(): List<Row> =
    runs.groupBy { it.task }.map { (task, rs) ->
        val ok = rs.filter { it.error == null }
        Row(
            engine, task,
            ttftMedian = ok.mapNotNull { it.ttftMs }.pct(0.5),
            ttftP90 = ok.mapNotNull { it.ttftMs }.pct(0.9),
            tpsMedian = ok.mapNotNull { it.tokensPerSecond }.pct(0.5),
            totalMedian = ok.map { it.totalMs }.pct(0.5),
            errors = rs.size - ok.size, runs = rs.size,
        )
    }

fun List<EngineReport>.toCsv(): String =
    "engine,task,ttft_ms,total_ms,tokens_per_s,out_tokens,error,thermal\n" +
        flatMap { it.runs }.joinToString("\n") {
            "${it.engine},${it.task},${it.ttftMs ?: ""}," +
                "${it.totalMs}," +
                "${it.tokensPerSecond?.let { s -> "%.1f".format(s) } ?: ""}," +
                "${it.outTokens},${it.error ?: ""},${it.thermal}"
        }
