package com.example.mindjar.core.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

internal data class NotificationAccess(val daily: Boolean = false, val booking: Boolean = false)

internal data class LocalProfile(
    val name: String,
    val joinedAt: Long,
    val active: Boolean,
    val dailyReminder: Boolean,
    val bookingAlerts: Boolean,
    val vipPlan: Int
) {
    val hasVip: Boolean get() = active && vipPlan > 0
    val notifications: NotificationAccess
        get() = if (hasVip) NotificationAccess(dailyReminder, bookingAlerts) else NotificationAccess()
}

internal data class SampleAppointment(
    val doctorName: String,
    val slot: String,
    val method: String,
    val scheduledAt: Long
)

internal data class LocalMessage(val text: String, val sentAt: Long, val isReport: Boolean)

/** Local demo data. Emotion records keep their existing storage and format. */
internal class LocalUserState(
    context: Context,
    accountId: String? = null,
    defaultName: String = "Nam"
) {
    private val preferences = context.applicationContext.getSharedPreferences(
        accountStorageName(PREFERENCES, accountId), Context.MODE_PRIVATE
    )

    var profile by mutableStateOf(
        LocalProfile(
            name = preferences.getString("name", defaultName) ?: defaultName,
            joinedAt = preferences.getLong("joinedAt", System.currentTimeMillis()),
            active = accountId != null || preferences.getBoolean(ACTIVE, true),
            dailyReminder = preferences.getBoolean(DAILY_REMINDER, false),
            bookingAlerts = preferences.getBoolean(BOOKING_ALERTS, false),
            vipPlan = preferences.getInt(VIP_PLAN, 0)
        ).normalizeNotifications()
    )
        private set

    var appointments by mutableStateOf(readArray("appointments") { item ->
        SampleAppointment(
            item.getString("doctor"),
            item.getString("slot"),
            item.getString("method"),
            item.getLong("scheduledAt")
        )
    })
        private set

    init {
        if (!preferences.contains("joinedAt")) {
            preferences.edit().putLong("joinedAt", profile.joinedAt).apply()
        }
    }

    fun saveProfile(next: LocalProfile) {
        val updated = next.normalizeNotifications()
        preferences.edit()
            .putString("name", updated.name)
            .putBoolean(ACTIVE, updated.active)
            .putBoolean(DAILY_REMINDER, updated.dailyReminder)
            .putBoolean(BOOKING_ALERTS, updated.bookingAlerts)
            .putInt(VIP_PLAN, updated.vipPlan)
            .apply()
        profile = updated
    }

    fun book(appointment: SampleAppointment) {
        appointments = (appointments.filterNot { it.doctorName == appointment.doctorName } + appointment)
            .sortedBy { it.scheduledAt }
        val data = JSONArray()
        appointments.forEach { entry ->
            data.put(JSONObject()
                .put("doctor", entry.doctorName)
                .put("slot", entry.slot)
                .put("method", entry.method)
                .put("scheduledAt", entry.scheduledAt))
        }
        preferences.edit().putString("appointments", data.toString()).apply()
    }

    fun conversation(doctorName: String): List<LocalMessage> = readArray("chat:" + doctorName) { item ->
        LocalMessage(item.getString("text"), item.getLong("sentAt"), item.optBoolean("report"))
    }

    fun send(doctorName: String, text: String, isReport: Boolean = false): List<LocalMessage> {
        val messages = conversation(doctorName) + LocalMessage(text, System.currentTimeMillis(), isReport)
        val data = JSONArray()
        messages.forEach { message ->
            data.put(JSONObject()
                .put("text", message.text)
                .put("sentAt", message.sentAt)
                .put("report", message.isReport))
        }
        preferences.edit().putString("chat:" + doctorName, data.toString()).apply()
        return messages
    }

    private fun <T> readArray(key: String, decode: (JSONObject) -> T): List<T> {
        val array = runCatching { JSONArray(preferences.getString(key, "[]")) }.getOrNull()
            ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            runCatching { decode(array.getJSONObject(index)) }.getOrNull()
        }
    }

    companion object {
        private const val PREFERENCES = "mindjar_local_user_v1"
        private const val ACTIVE = "active"
        private const val DAILY_REMINDER = "dailyReminder"
        private const val BOOKING_ALERTS = "bookingAlerts"
        private const val VIP_PLAN = "vipPlan"

        fun notificationAccess(context: Context, accountId: String?): NotificationAccess {
            val prefs = context.getSharedPreferences(accountStorageName(PREFERENCES, accountId), Context.MODE_PRIVATE)
            if (!prefs.getBoolean(ACTIVE, true) || prefs.getInt(VIP_PLAN, 0) <= 0) return NotificationAccess()
            return NotificationAccess(
                daily = prefs.getBoolean(DAILY_REMINDER, false),
                booking = prefs.getBoolean(BOOKING_ALERTS, false)
            )
        }
    }
}

private fun LocalProfile.normalizeNotifications(): LocalProfile =
    if (hasVip) this else copy(dailyReminder = false, bookingAlerts = false)
