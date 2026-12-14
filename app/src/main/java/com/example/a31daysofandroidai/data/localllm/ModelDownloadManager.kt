package com.example.a31daysofandroidai.data.localllm

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.a31daysofandroidai.ui.localllm.ModelState
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

const val MODEL_WORK_NAME = "model-download"

fun startModelDownload(
    context: Context,
    wifiOnly: Boolean = true,
    replace: Boolean = true,
) {
    val workManager = WorkManager.getInstance(context)
    if (replace) {
        workManager.cancelUniqueWork(MODEL_WORK_NAME)
    }

    val request = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
        .setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(
                    if (wifiOnly) NetworkType.CONNECTED else NetworkType.CONNECTED
                )
                .setRequiresStorageNotLow(true)
                .build()
        )
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
        .build()

    workManager.enqueueUniqueWork(
        MODEL_WORK_NAME,
        if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
        request,
    )
}

fun cancelModelDownload(context: Context) {
    WorkManager.getInstance(context).cancelUniqueWork(MODEL_WORK_NAME)
}

fun modelState(context: Context): Flow<ModelState> {
    val target = modelFile(context)
    if (target.exists()) {
        return flowOf(ModelState.Ready)
    }
    return try {
        WorkManager.getInstance(context)
            .getWorkInfosForUniqueWorkFlow(MODEL_WORK_NAME)
            .map { infos ->
                val info = infos.firstOrNull()
                when {
                    target.exists() -> ModelState.Ready
                    info == null -> ModelState.NotDownloaded
                    info.state == WorkInfo.State.ENQUEUED || info.state == WorkInfo.State.BLOCKED ->
                        ModelState.Downloading(0, DEFAULT_MODEL_SPEC.sizeBytes / 1_000_000)
                    info.state == WorkInfo.State.RUNNING ->
                        if (info.progress.getString("stage") == "checking")
                            ModelState.Checking
                        else ModelState.Downloading(
                            info.progress.getLong("done", 0) / 1_000_000,
                            DEFAULT_MODEL_SPEC.sizeBytes / 1_000_000,
                        )
                    info.state == WorkInfo.State.FAILED ->
                        ModelState.Failed(
                            info.outputData.getString("error") ?: "Unknown error"
                        )
                    else -> ModelState.NotDownloaded
                }
            }
    } catch (_: Exception) {
        flowOf(if (target.exists()) ModelState.Ready else ModelState.NotDownloaded)
    }
}
