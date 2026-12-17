package com.example.a31daysofandroidai.data.router

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.PowerManager
import android.os.SystemClock
import com.example.a31daysofandroidai.data.ai.canManuallyRetry
import com.example.a31daysofandroidai.data.ai.toAiError
import com.example.a31daysofandroidai.data.harness.InferenceEngine
import com.example.a31daysofandroidai.data.harness.Where
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Represents the semantic classification of an AI request. */
enum class Kind { SHORT, SUMMARY, JSON }

/** Defines user preferences regarding when cloud inference is permitted. */
enum class CloudPolicy { NEVER, WIFI_ONLY, ALLOWED }

/**
 * Encapsulates an incoming AI generation request.
 *
 * @property kind The semantic task classification.
 * @property prompt The natural language prompt text.
 * @property private Whether the prompt contains sensitive user data requiring on-device execution.
 */
data class AiRequest(
    val kind: Kind,
    val prompt: String,
    val private: Boolean = false,
)

/**
 * Encapsulates the current hardware, network, and device state conditions.
 */
data class Conditions(
    val deviceReady: Boolean,
    val online: Boolean,
    val metered: Boolean,
    val powerSave: Boolean,
    val thermal: Int,
    val cloudPolicy: CloudPolicy,
)

/**
 * Reads and evaluates current device conditions including network connectivity, power saver mode, and thermal status.
 *
 * @param context Application context used to query system services.
 * @param deviceReady Whether the local on-device model file is downloaded and ready.
 * @param policy User-configured cloud usage policy.
 * @return A populated [Conditions] instance representing current device telemetry.
 */
fun readConditions(
    context: Context,
    deviceReady: Boolean,
    policy: CloudPolicy,
): Conditions {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    val activeNet = cm?.activeNetwork
    val caps = activeNet?.let { cm.getNetworkCapabilities(it) }
    val pm = context.getSystemService(PowerManager::class.java)
    return Conditions(
        deviceReady = deviceReady,
        online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true,
        metered = cm?.isActiveNetworkMetered == true,
        powerSave = pm?.isPowerSaveMode == true,
        thermal = pm?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE,
        cloudPolicy = policy,
    )
}

/**
 * Defines static routing heuristics and capability limits.
 */
data class RoutingRules(
    val deviceMaxInputTokens: Int = 900,
    val deviceWins: Set<Kind> = setOf(Kind.SHORT, Kind.JSON),
)

/**
 * Evaluates whether cloud inference is permitted under current request constraints and device conditions.
 */
fun cloudOk(req: AiRequest, c: Conditions): Boolean =
    !req.private && c.online && when (c.cloudPolicy) {
        CloudPolicy.NEVER -> false
        CloudPolicy.WIFI_ONLY -> !c.metered
        CloudPolicy.ALLOWED -> true
    }

/**
 * Evaluates whether on-device inference is capable of handling the request within token and model constraints.
 */
fun deviceOk(
    req: AiRequest,
    c: Conditions,
    rules: RoutingRules,
): Boolean =
    c.deviceReady && req.prompt.length / 4 <= rules.deviceMaxInputTokens

/**
 * Represents stream events emitted during hybrid router execution.
 */
sealed interface Event {
    data class Source(val label: String) : Event
    data class Piece(val text: String) : Event
    data object Reset : Event
    data class Blocked(
        val why: String,
        val canRetry: Boolean = false,
    ) : Event
}

/**
 * Records a routing execution decision for analytics and observability logs.
 */
data class Decision(
    val kind: Kind,
    val route: String,
    val why: String,
    val fellBack: Boolean,
    val totalMs: Long,
)

/** Generates a human-readable source chip label explaining the routing decision. */
fun label(engine: InferenceEngine, why: String) =
    (if (engine.where == Where.DEVICE) "On this phone" else "Cloud") + " · " + why

/** Represents the determined routing target and rationale. */
sealed interface Route {
    val why: String
    data class Device(override val why: String) : Route
    data class Cloud(override val why: String) : Route
    data class Blocked(override val why: String) : Route
}

/**
 * Determines whether an AI request should be processed on-device or in the cloud, or if it must be blocked.
 *
 * @param req The incoming AI request.
 * @param c Current device telemetry conditions.
 * @param rules Routing heuristics and limits.
 * @return The selected [Route] target and reason.
 */
fun route(
    req: AiRequest,
    c: Conditions,
    rules: RoutingRules,
): Route {
    val cloud = cloudOk(req, c)
    val device = deviceOk(req, c, rules)
    return when {
        !device && !cloud -> Route.Blocked(
            if (!c.deviceReady) "The on-device model isn't downloaded yet, and the cloud isn't available."
            else "Too long for the on-device model, and the cloud isn't available."
        )
        !cloud -> Route.Device(
            when {
                req.private -> "private, stays on this phone"
                !c.online -> "offline"
                else -> "cloud is off in settings"
            }
        )
        !device -> Route.Cloud(
            if (!c.deviceReady) "on-device model not ready"
            else "too long for on-device"
        )
        c.thermal >= PowerManager.THERMAL_STATUS_SEVERE -> Route.Cloud("phone is hot")
        c.powerSave -> Route.Cloud("battery saver is on")
        req.kind in rules.deviceWins -> Route.Device("faster here for this task")
        else -> Route.Cloud("better in the cloud for this task")
    }
}

/**
 * Executes the hybrid routing strategy, streaming generation tokens and handling automatic fallback.
 *
 * @param req The AI request.
 * @param c Current conditions.
 * @param rules Routing rules.
 * @param device Local device inference engine.
 * @param cloud Cloud inference engine.
 * @param onDecision Callback invoked with the final routing decision telemetry.
 * @return A [Flow] of [Event] items representing streaming generation progress.
 */
fun answer(
    req: AiRequest,
    c: Conditions,
    rules: RoutingRules,
    device: InferenceEngine,
    cloud: InferenceEngine,
    onDecision: (Decision) -> Unit,
): Flow<Event> = flow {
    val start = SystemClock.elapsedRealtime()
    val r = route(req, c, rules)
    if (r is Route.Blocked) {
        emit(Event.Blocked(r.why))
        return@flow
    }
    val (first, backup) = if (r is Route.Device) {
        device to cloud.takeIf { cloudOk(req, c) }
    } else {
        cloud to device.takeIf { deviceOk(req, c, rules) }
    }
    var fellBack = false
    emit(Event.Source(label(first, r.why)))
    try {
        first.prepare()
        first.generate(req.prompt).collect { piece ->
            emit(Event.Piece(piece))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (backup == null) {
            emit(Event.Blocked(why = e.toAiError().message, canRetry = e.canManuallyRetry()))
            return@flow
        }
        fellBack = true
        emit(Event.Reset)
        emit(Event.Source(label(backup, if (first.where == Where.DEVICE) "on-device failed" else "cloud failed")))
        try {
            backup.prepare()
            backup.generate(req.prompt).collect { piece ->
                emit(Event.Piece(piece))
            }
        } catch (backupE: CancellationException) {
            throw backupE
        } catch (backupE: Exception) {
            emit(Event.Blocked(why = backupE.toAiError().message, canRetry = backupE.canManuallyRetry()))
            return@flow
        }
    } finally {
        try { first.close() } catch (_: Exception) {}
        try { backup?.close() } catch (_: Exception) {}
    }
    onDecision(
        Decision(
            kind = req.kind,
            route = first.where.name,
            why = r.why,
            fellBack = fellBack,
            totalMs = SystemClock.elapsedRealtime() - start,
        )
    )
}
