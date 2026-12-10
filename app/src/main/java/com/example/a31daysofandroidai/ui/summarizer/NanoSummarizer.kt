package com.example.a31daysofandroidai.ui.summarizer

import android.util.Log
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.generationConfig
import com.google.mlkit.genai.prompt.modelConfig
import com.google.mlkit.genai.prompt.ModelReleaseStage
import com.google.mlkit.genai.prompt.ModelPreference
import com.google.mlkit.genai.common.FeatureStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class NanoSummarizer {
    private var model: GenerativeModel? = null

    private data class ModelCandidate(
        val label: String,
        val stage: Int,
        val preference: Int
    )

    private val candidates = listOf(
        ModelCandidate("Preview Fast", ModelReleaseStage.PREVIEW, ModelPreference.FAST),
        ModelCandidate("Preview Full", ModelReleaseStage.PREVIEW, ModelPreference.FULL),
        ModelCandidate("Stable Full", ModelReleaseStage.STABLE, ModelPreference.FULL),
    )

    private fun clientFor(c: ModelCandidate): GenerativeModel =
        Generation.getClient(
            generationConfig {
                modelConfig = modelConfig {
                    releaseStage = c.stage
                    preference = c.preference
                }
            }
        )

    suspend fun ensureReady(onProgress: (Float) -> Unit): Result<Boolean> {
        return try {
            onProgress(0.1f)
            var selectedModel: GenerativeModel? = null
            var selectedCandidate: ModelCandidate? = null

            for (candidate in candidates) {
                val candidateModel = clientFor(candidate)
                val status = try {
                    candidateModel.checkStatus()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("NanoDebug", "${candidate.label} failed: ${e.message}")
                    candidateModel.close()
                    continue
                }

                when (status) {
                    FeatureStatus.AVAILABLE, FeatureStatus.DOWNLOADABLE, FeatureStatus.DOWNLOADING -> {
                        Log.d("NanoDebug", "Using ${candidate.label} (status=$status)")
                        selectedModel = candidateModel
                        selectedCandidate = candidate
                        break
                    }
                    else -> {
                        Log.d("NanoDebug", "${candidate.label} unavailable")
                        candidateModel.close()
                    }
                }
            }

            if (selectedModel == null) {
                return Result.failure(IllegalStateException("No Gemini Nano model candidate available on this device"))
            }

            model = selectedModel
            onProgress(0.4f)

            val finalStatus = model?.checkStatus() ?: FeatureStatus.UNAVAILABLE
            if (finalStatus == FeatureStatus.DOWNLOADABLE) {
                onProgress(0.5f)
                Log.d("NanoDebug", "Downloading ${selectedCandidate?.label} model...")
                model?.download()?.collect { _ -> }
            }

            onProgress(0.8f)
            model?.warmup()
            onProgress(1f)
            Log.d("NanoDebug", "Gemini Nano generative model ready (${selectedCandidate?.label}).")
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.i("NanoDebug", "Gemini Nano not available: ${e.message}")
            Result.failure(e)
        }
    }

    fun summarize(text: String): Flow<String> = flow {
        val currentModel = model ?: throw IllegalStateException("Model not initialized")
        val prompt = "Summarise this in up to three short bullets. Start each bullet with \"* \". Use only facts from the text.\n\n$text"
        currentModel.generateContentStream(prompt).collect { response ->
            response.candidates.firstOrNull()?.text?.let { emit(it) }
        }
    }

    fun close() {
        model?.close()
        model = null
    }
}
