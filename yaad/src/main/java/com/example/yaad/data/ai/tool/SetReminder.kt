package com.example.yaad.data.ai.tool

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.Schema
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class SetReminder(private val context: Context) : YaadTool {
    override val name = "setReminder"
    override val changesThings = true
    override val declaration = FunctionDeclaration(
        name,
        "Show a notification on this phone at a date and time.",
        mapOf(
            "message" to Schema.string("The reminder text, under 12 words"),
            "when" to Schema.string("Local date and time as YYYY-MM-DDTHH:MM, for example 2026-12-18T09:00"),
        ),
    )
    override fun describe(args: Map<String, JsonElement>) =
        "Remind you: ${args.textOrNull("message")}, at ${args.textOrNull("when")?.replace('T', ' ')}"

    override suspend fun run(args: Map<String, JsonElement>): JsonObject {
        val message = args.text("message")
        val at = runCatching {
            LocalDateTime.parse(args.text("when"))
        }.getOrNull()
            ?: throw ToolError("when must look like 2026-12-18T09:00")
        val wait = Duration.between(LocalDateTime.now(), at)
        if (wait.isNegative) throw ToolError("$at is in the past. It is now ${LocalDateTime.now()}.")
        if (wait.toDays() > 366) throw ToolError("$at is more than a year away. Check the date with the user.")
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(wait.toMillis(), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("message" to message))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("reminder $at $message", ExistingWorkPolicy.KEEP, request)
        return buildJsonObject { put("status", "set"); put("when", at.toString()) }
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        val manager = NotificationManagerCompat.from(applicationContext)
        applicationContext.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
            NotificationChannel("reminders", "Reminders", NotificationManager.IMPORTANCE_HIGH)
        )
        if (manager.areNotificationsEnabled()) {
            val note = NotificationCompat.Builder(applicationContext, "reminders")
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("Yaad")
                .setContentText(inputData.getString("message"))
                .setAutoCancel(true)
                .build()
            manager.notify(id.hashCode(), note)
        }
        return Result.success()
    }
}
