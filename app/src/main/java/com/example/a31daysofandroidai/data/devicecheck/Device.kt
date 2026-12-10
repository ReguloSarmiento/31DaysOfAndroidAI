package com.example.a31daysofandroidai.data.devicecheck

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import android.util.Log
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.generationConfig
import com.google.mlkit.genai.prompt.modelConfig
import com.google.mlkit.genai.prompt.ModelReleaseStage
import com.google.mlkit.genai.prompt.ModelPreference
import kotlin.coroutines.cancellation.CancellationException

data class DeviceFacts(
    val name: String,
    val chip: String,
    val android: Int,
    val totalRamGb: Double,
    val freeRamGb: Double,
    val freeStorageGb: Double,
    val lowRam: Boolean,
)

fun readDeviceFacts(context: Context): DeviceFacts {
    val am = context.getSystemService(ActivityManager::class.java)
    val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
    val gb = 1_000_000_000.0
    return DeviceFacts(
        name = "${Build.MANUFACTURER} ${Build.MODEL}",
        chip = if (Build.VERSION.SDK_INT >= 31) "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}" else "Unknown",
        android = Build.VERSION.SDK_INT,
        totalRamGb = mem.totalMem / gb,
        freeRamGb = mem.availMem / gb,
        freeStorageGb = StatFs(context.filesDir.path).availableBytes / gb,
        lowRam = am.isLowRamDevice,
    )
}

enum class NanoStatus(val label: String) {
    AVAILABLE("Ready on this phone"),
    DOWNLOADABLE("Supported. AICore will download it on first use"),
    DOWNLOADING("Supported. Downloading now"),
    UNAVAILABLE("Not supported on this phone. Use the cloud"),
}

private data class ModelCandidate(
    val label: String,
    val stage: Int,
    val preference: Int,
)

private val nanoCandidates = listOf(
    ModelCandidate("Preview Fast", ModelReleaseStage.PREVIEW, ModelPreference.FAST),
    ModelCandidate("Preview Full", ModelReleaseStage.PREVIEW, ModelPreference.FULL),
    ModelCandidate("Stable Full", ModelReleaseStage.STABLE, ModelPreference.FULL),
)

/**
 * Checks Gemini Nano / AICore feature availability across all candidate model configurations
 * (Preview Fast, Preview Full, Stable Full) without triggering model downloads.
 */
suspend fun checkNano(): NanoStatus {
    var bestStatus = FeatureStatus.UNAVAILABLE

    for (candidate in nanoCandidates) {
        val model = try {
            Generation.getClient(
                generationConfig {
                    modelConfig = modelConfig {
                        releaseStage = candidate.stage
                        preference = candidate.preference
                    }
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("DeviceCheck", "${candidate.label} client creation failed: ${e.message}")
            continue
        }

        try {
            val status = model.checkStatus()
            Log.d("DeviceCheck", "${candidate.label} status: $status")

            when (status) {
                FeatureStatus.AVAILABLE -> {
                    bestStatus = FeatureStatus.AVAILABLE
                    break
                }
                FeatureStatus.DOWNLOADABLE, FeatureStatus.DOWNLOADING -> {
                    if (bestStatus == FeatureStatus.UNAVAILABLE) {
                        bestStatus = status
                    }
                }
            }
        } catch (e: CancellationException) {
            try { model.close() } catch (_: Exception) {}
            throw e
        } catch (e: Exception) {
            Log.d("DeviceCheck", "${candidate.label} checkStatus failed: ${e.message}")
        } finally {
            try { model.close() } catch (_: Exception) {}
        }
    }

    return when (bestStatus) {
        FeatureStatus.AVAILABLE -> NanoStatus.AVAILABLE
        FeatureStatus.DOWNLOADABLE -> NanoStatus.DOWNLOADABLE
        FeatureStatus.DOWNLOADING -> NanoStatus.DOWNLOADING
        else -> NanoStatus.UNAVAILABLE
    }
}

data class LocalModel(val name: String, val fileGb: Double, val measured: String)

val catalogue = listOf(
    LocalModel("Google Gemini Nano (FunctionGemma 270M)", 0.29, "not published"),
    LocalModel("Google Gemini Nano 4 Fast (Gemma 3 1B)", 1.0, "33 tokens/s, Galaxy S24 Ultra CPU"),
    LocalModel("Google Gemini Nano 4 Full (Gemma 4 E2B)", 2.58, "47 tokens/s, Galaxy S26 Ultra CPU"),
    LocalModel("Google Gemini Nano 4 Full (Gemma 4 E4B)", 3.65, "18 tokens/s, Galaxy S26 Ultra CPU"),
)

enum class Fit { FITS, TIGHT, NO_ROOM }

fun fitOf(model: LocalModel, device: DeviceFacts): Fit {
    if (model.fileGb * 1.2 > device.freeStorageGb) return Fit.NO_ROOM
    val needGb = model.fileGb * 1.3
    return when {
        device.lowRam -> Fit.NO_ROOM
        needGb <= device.totalRamGb * 0.35 -> Fit.FITS
        needGb <= device.totalRamGb * 0.5 -> Fit.TIGHT
        else -> Fit.NO_ROOM
    }
}
