package com.example.uthtodo.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.uthtodo.MainActivity
import com.example.uthtodo.R
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.util.concurrent.TimeUnit

internal const val ReminderTaskId = "task_id"
private const val Owner = "owner"
private const val Trigger = "trigger"
private const val ReminderChannel = "uth_due"

private fun reminderKey(owner: String, taskId: String) = "reminder_${owner}_$taskId"

class ReminderScheduler(private val context: Context) {
    private val manager by lazy { WorkManager.getInstance(context) }

    fun reconcile(owner: String, task: Task, changed: Boolean = false) {
        val now = System.currentTimeMillis()
        val trigger = task.reminderAt()
        if (trigger == null || trigger <= now) {
            if (changed) cancel(owner, task.id)
            return
        }
        val key = reminderKey(owner, task.id)
        if (changed) NotificationManagerCompat.from(context).cancel(key, 0)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInputData(workDataOf(Owner to owner, ReminderTaskId to task.id, Trigger to trigger))
            .setInitialDelay(trigger - now, TimeUnit.MILLISECONDS)
            .build()
        val policy = if (changed) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP
        manager.enqueueUniqueWork(key, policy, request)
    }

    fun cancel(owner: String, taskId: String) {
        val key = reminderKey(owner, taskId)
        manager.cancelUniqueWork(key)
        NotificationManagerCompat.from(context).cancel(key, 0)
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val owner = inputData.getString(Owner) ?: return Result.failure()
        val id = inputData.getString(ReminderTaskId) ?: return Result.failure()
        val ctx = applicationContext
        val store = TodoStore(ctx)
        val task = try {
            val currentOwner = firebaseAuthOrNull()?.currentUser?.ownerKey()
                ?: GuestOwner.takeIf { store.preferences.first().guest }
            if (owner != currentOwner) return Result.success()
            store.find(owner, id) ?: return Result.success()
        } catch (_: IOException) {
            return Result.retry()
        }
        if (task.reminderAt() != inputData.getLong(Trigger, -1)) return Result.success()
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                ctx, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return Result.success()
        val manager = NotificationManagerCompat.from(ctx)
        if (!manager.areNotificationsEnabled()) return Result.success()
        if (Build.VERSION.SDK_INT >= 26) {
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(ReminderChannel, "Hạn công việc", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val intent = Intent(ctx, MainActivity::class.java)
            .setData(Uri.Builder().scheme("uthtodo").authority("reminder").appendPath(id).build())
            .putExtra(ReminderTaskId, id)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val action = PendingIntent.getActivity(
            ctx, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(ctx, ReminderChannel)
            .setSmallIcon(R.drawable.ic_reminder)
            .setContentTitle(task.title)
            .setContentText("Hạn chót · ${task.dueLabel()}")
            .setContentIntent(action)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(reminderKey(owner, id), 0, notification)
        } catch (_: SecurityException) {
            // Permission can be revoked after the initial check.
        }
        return Result.success()
    }
}
