package com.example.mindjar.features.emotion.domain.model

import com.example.mindjar.features.home.domain.model.EmotionRecord
import com.example.mindjar.features.home.domain.model.EmotionType
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyEmotionSummaryTest {
    private val vietnamTime = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")

    @Test
    fun usesDeviceDayAcrossMidnightAndNewYear() {
        val startOfDay = Calendar.getInstance(vietnamTime).apply {
            clear()
            set(2026, Calendar.JANUARY, 1, 0, 0)
        }.timeInMillis
        val records = listOf(
            record(startOfDay - 1, EmotionType.SAD),
            record(startOfDay, EmotionType.CALM),
            record(startOfDay + 60_000, EmotionType.HAPPY)
        )

        val summary = summarizeDay(records, now = startOfDay + 90_000, timeZone = vietnamTime)

        assertEquals("01/01", summary.dateLabel)
        assertEquals(listOf(EmotionType.CALM, EmotionType.HAPPY), summary.emotions)
        assertEquals(listOf(50, 50), summary.shares.map { it.percent })
    }

    @Test
    fun percentagesTotalOneHundredAndSharingOmitsJournalNotes() {
        val now = 1_767_222_000_000L
        val records = listOf(
            record(now - 2, EmotionType.HAPPY),
            record(now - 1, EmotionType.CALM),
            record(now, EmotionType.ANXIOUS)
        )

        val summary = summarizeDay(records, now, vietnamTime)

        assertEquals(3, summary.total)
        assertEquals(100, summary.shares.sumOf { it.percent })
        assertEquals(listOf(34, 33, 33), summary.shares.map { it.percent })
        assertTrue(summary.shareText().contains("Vui vẻ: 1 lần (34%)"))
        assertFalse(summary.shareText().contains("Ghi chú riêng"))
    }

    @Test
    fun noRecordsProducesAnEmptySummary() {
        val summary = summarizeDay(emptyList(), now = 0L, timeZone = vietnamTime)

        assertEquals(0, summary.total)
        assertTrue(summary.shares.isEmpty())
        assertTrue(summary.shareText().contains("Chưa có ghi nhận cảm xúc."))
    }

    private fun record(time: Long, emotion: EmotionType) =
        EmotionRecord(time, emotion, "Học tập", "Ghi chú riêng", time)
}
