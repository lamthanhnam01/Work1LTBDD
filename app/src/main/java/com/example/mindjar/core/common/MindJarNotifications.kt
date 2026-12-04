package com.example.mindjar.core.common

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.mindjar.MainActivity
import com.example.mindjar.core.data.LocalUserState
import com.example.mindjar.core.data.NotificationAccess
import com.example.mindjar.core.firebase.firebaseAuth
import java.util.Calendar

internal object MindJarNotifications {
    const val DAILY_ACTION = "com.example.mindjar.DAILY_REMINDER"

    fun update(context: Context, access: NotificationAccess) {
        dailyReminder(context, access.daily)
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!access.daily) manager.cancel(1)
        if (!access.booking) manager.cancel(2)
    }

    fun dailyReminder(context: Context, enabled: Boolean) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        val request = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, ReminderReceiver::class.java).setAction(DAILY_ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (enabled) {
            val now = System.currentTimeMillis()
            val next = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 20)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
            }
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, request)
        } else {
            alarm.cancel(request)
        }
    }

    fun showDaily(context: Context) = show(
        context, "mindjar_daily", "Nhắc ghi cảm xúc", 1,
        "Đến lúc dành một phút để ghi nhận cảm xúc hôm nay."
    )

    fun showBooking(context: Context) = show(
        context, "mindjar_bookings", "Thông báo lịch hẹn", 2,
        "Lịch hẹn mẫu đã được lưu trong mục Cá nhân."
    )

    private fun show(context: Context, channel: String, title: String, id: Int, body: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        if (!manager.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(channel, title, NotificationManager.IMPORTANCE_DEFAULT))
        }
        val openApp = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openApp)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .build()
        manager.notify(id, notification)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val uid = firebaseAuth(context)?.currentUser?.uid
        val enabled = LocalUserState.notificationAccess(context, uid).daily
        if (!enabled) return
        if (intent.action == MindJarNotifications.DAILY_ACTION) MindJarNotifications.showDaily(context)
        MindJarNotifications.dailyReminder(context, enabled = true)
    }
}
