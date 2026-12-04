package com.example.mindjar.features.emotion.domain.model

import com.example.mindjar.features.home.domain.model.EmotionRecord
import com.example.mindjar.features.home.domain.model.EmotionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal data class EmotionShare(val emotion: EmotionType, val count: Int, val percent: Int)

internal data class DailyEmotionSummary(
    val dateLabel: String,
    val emotions: List<EmotionType>,
    val shares: List<EmotionShare>
) {
    val total: Int get() = emotions.size

    fun shareText(): String = buildString {
        appendLine("Tổng kết cảm xúc MindJar ngày $dateLabel")
        if (total == 0) {
            append("Chưa có ghi nhận cảm xúc.")
        } else {
            append("$total lần ghi nhận cảm xúc")
            shares.forEach { share ->
                append("\n${share.emotion.label}: ${share.count} lần (${share.percent}%)")
            }
        }
    }
}

internal fun summarizeDay(
    records: List<EmotionRecord>,
    now: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault()
): DailyEmotionSummary {
    val today = Calendar.getInstance(timeZone).apply { timeInMillis = now }
    val dateLabel = SimpleDateFormat("dd/MM", Locale.forLanguageTag("vi-VN")).apply {
        this.timeZone = timeZone
    }.format(Date(now))
    val year = today.get(Calendar.YEAR)
    val day = today.get(Calendar.DAY_OF_YEAR)
    val recordDate = Calendar.getInstance(timeZone)
    val emotions = records.mapNotNull { record ->
        recordDate.timeInMillis = record.createdAt
        record.emotion.takeIf {
            recordDate.get(Calendar.YEAR) == year && recordDate.get(Calendar.DAY_OF_YEAR) == day
        }
    }
    if (emotions.isEmpty()) return DailyEmotionSummary(dateLabel, emotions, emptyList())

    val counts = EmotionType.entries.map { emotion -> emotions.count { it == emotion } }
    val quotients = counts.map { it * 100L / emotions.size }
    // Assign leftover percentage points to the largest remainders so the legend totals 100%.
    val roundUp = counts.indices
        .sortedByDescending { counts[it] * 100L % emotions.size }
        .take(100 - quotients.sum().toInt())
        .toSet()
    val shares = counts.indices.filter { counts[it] > 0 }.map { index ->
        EmotionShare(
            emotion = EmotionType.entries[index],
            count = counts[index],
            percent = quotients[index].toInt() + if (index in roundUp) 1 else 0
        )
    }
    return DailyEmotionSummary(dateLabel, emotions, shares)
}
