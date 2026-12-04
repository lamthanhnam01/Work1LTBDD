package com.example.mindjar.features.emotion.domain.model

import com.example.mindjar.core.common.dateLabel
import com.example.mindjar.core.common.localDay
import com.example.mindjar.core.common.shiftDay
import com.example.mindjar.features.home.domain.model.EmotionRecord

internal class EmotionHistory(records: List<EmotionRecord>, now: Long = System.currentTimeMillis()) {
    val today = localDay(now)
    val byDay = records.sortedByDescending { it.createdAt }.groupBy { localDay(it.createdAt) }
    val week = (6 downTo 0).map { shiftDay(today, -it) }
    val weekCount = week.sumOf { byDay[it].orEmpty().size }

    fun streak(): Int {
        var day = if (today in byDay) today else shiftDay(today, -1)
        var count = 0
        while (day in byDay) {
            count++
            day = shiftDay(day, -1)
        }
        return count
    }

    fun weekReport(): String = buildString {
        appendLine("Hũ cảm xúc 7 ngày · " + dateLabel(week.first(), "dd/MM") + " – " + dateLabel(today, "dd/MM"))
        append("$weekCount lần ghi nhận")
        week.forEach { day ->
            val entries = byDay[day].orEmpty()
            if (entries.isNotEmpty()) {
                val counts = entries.groupingBy { it.emotion }.eachCount()
                append("\n" + dateLabel(day, "dd/MM") + " · ")
                append(counts.entries.joinToString(", ") { entry -> entry.key.label + " ×" + entry.value })
            }
        }
    }
}
