package com.example.mindjar.core.firebase

import android.content.Context
import com.example.mindjar.core.common.MindJarNotifications
import com.example.mindjar.core.data.LocalUserState
import com.example.mindjar.core.data.NotificationAccess
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

internal object MindJarPush {
    private const val DAILY_TOPIC = "mindjar_vip_daily"
    private const val BOOKING_TOPIC = "mindjar_vip_bookings"

    fun access(context: Context): NotificationAccess {
        val uid = firebaseAuth(context)?.currentUser?.uid ?: return NotificationAccess()
        return LocalUserState.notificationAccess(context, uid)
    }

    @Synchronized
    fun sync(context: Context, refreshToken: Boolean = false) {
        if (firebaseAuth(context) == null) return
        val access = access(context)
        val messaging = FirebaseMessaging.getInstance()
        val enable = access.daily || access.booking
        if (messaging.isAutoInitEnabled != enable) messaging.isAutoInitEnabled = enable

        val queued = context.getSharedPreferences("mindjar_push_topics", Context.MODE_PRIVATE)
        val topics = mapOf(DAILY_TOPIC to access.daily, BOOKING_TOPIC to access.booking)
        topics.forEach { (topic, wanted) ->
            if (queued.getBoolean(topic, false) != wanted || (refreshToken && wanted)) {
                queued.edit().putBoolean(topic, wanted).apply()
                val task = if (wanted) messaging.subscribeToTopic(topic) else messaging.unsubscribeFromTopic(topic)
                task.addOnFailureListener {
                    if (queued.getBoolean(topic, false) == wanted) queued.edit().putBoolean(topic, !wanted).apply()
                }
            }
        }
    }
}

class MindJarMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        MindJarPush.sync(applicationContext, refreshToken = true)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // Only data messages reach the entitlement check in the background.
        if (message.notification != null) return
        val access = MindJarPush.access(applicationContext)
        when (message.data["kind"]) {
            "daily_reminder" -> if (access.daily) MindJarNotifications.showDaily(this)
            "booking_alert" -> if (access.booking) MindJarNotifications.showBooking(this)
        }
    }
}
