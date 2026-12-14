package com.example.a31daysofandroidai.data.localllm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class ModelDownloadWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "ModelDownloadWorker"
    }

    override suspend fun doWork(): Result {
        val target = modelFile(applicationContext)
        if (target.exists()) return Result.success()
        val part = File(target.parentFile, target.name + ".part")
        val needed = DEFAULT_MODEL_SPEC.sizeBytes - part.length() + 100_000_000L // 100 MB spare
        if (target.parentFile!!.usableSpace < needed) {
            Log.e(TAG, "Not enough space available")
            return Result.failure(
                workDataOf("error" to "Not enough space: free ${needed / 1_000_000} MB")
            )
        }
        setForeground(foregroundInfo(part.length()))
        return try {
            download(part)
            setProgress(workDataOf("stage" to "checking"))
            if (DEFAULT_MODEL_SPEC.sha256.isNotBlank() && sha256(part) != DEFAULT_MODEL_SPEC.sha256) {
                part.delete()
                Log.e(TAG, "SHA-256 hash mismatch")
                return Result.failure(
                    workDataOf("error" to "The file was damaged. Try again.")
                )
            }
            if (!part.renameTo(target)) throw IOException("Rename failed")
            Result.success()
        } catch (e: IOException) {
            Log.e(TAG, "Download failed (attempt $runAttemptCount): ${e.message}", e)
            if (runAttemptCount < 5) Result.retry()
            else Result.failure(
                workDataOf("error" to "Network problem: ${e.message}")
            )
        }
    }

    private suspend fun download(part: File) =
        withContext(Dispatchers.IO) {
            val have = part.length()
            if (have >= DEFAULT_MODEL_SPEC.sizeBytes) return@withContext

            var currentUrl = DEFAULT_MODEL_SPEC.url
            var conn: HttpURLConnection
            var redirects = 0

            while (true) {
                val url = URL(currentUrl)
                conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "Android-LiteRT-App")
                    if (have > 0) setRequestProperty("Range", "bytes=$have-")
                }
                val code = conn.responseCode
                Log.d(TAG, "URL: $currentUrl, Response Code: $code")
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (location != null && redirects < 5) {
                        currentUrl = if (location.startsWith("/")) {
                            "${url.protocol}://${url.host}$location"
                        } else {
                            location
                        }
                        redirects++
                        continue
                    } else {
                        throw IOException("Too many redirects or missing location")
                    }
                }
                break
            }

            try {
                val code = conn.responseCode
                val append = when (code) {
                    206 -> true
                    200 -> false
                    else -> {
                        val errorBody = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                        Log.e(TAG, "HTTP error $code: $errorBody")
                        throw IOException("HTTP $code")
                    }
                }
                var done = if (append) have else 0L
                var reported = done
                conn.inputStream.use { input ->
                    FileOutputStream(part, append).use { out ->
                        val buffer = ByteArray(256 * 1024)
                        while (true) {
                            ensureActive()
                            val n = input.read(buffer)
                            if (n < 0) break
                            out.write(buffer, 0, n)
                            done += n
                            if (done - reported >= 4_000_000) {
                                reported = done
                                setProgress(workDataOf("done" to done))
                                setForeground(foregroundInfo(done))
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        }

    private suspend fun sha256(file: File): String =
        withContext(Dispatchers.IO) {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(1024 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    digest.update(buffer, 0, n)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }

    private fun foregroundInfo(done: Long): ForegroundInfo {
        val ctx = applicationContext
        ctx.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(
                NotificationChannel(
                    "model", "Model download",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        val total = DEFAULT_MODEL_SPEC.sizeBytes.takeIf { it > 0 } ?: 584_417_280L
        val n = NotificationCompat.Builder(ctx, "model")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Downloading the AI model")
            .setContentText("${done / 1_000_000} of ${total / 1_000_000} MB")
            .setProgress(100, (done * 100 / total).toInt(), false)
            .setOngoing(true)
            .addAction(
                0, "Cancel",
                androidx.work.WorkManager.getInstance(ctx).createCancelPendingIntent(id)
            )
            .build()
        return if (Build.VERSION.SDK_INT >= 29)
            ForegroundInfo(42, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else ForegroundInfo(42, n)
    }
}
