package com.example.mindjar.features.emotion.domain.model

import com.example.mindjar.core.common.localDay
import com.example.mindjar.core.common.shiftDay
import com.example.mindjar.features.home.domain.model.EmotionRecord
import com.example.mindjar.features.home.domain.model.EmotionType
import org.junit.Assert.*
import org.junit.Test

class EmotionHistoryTest {
    @Test
    fun recentWeekUsesLocalCalendarDatesAndReportsOnlyAggregates() {
        val today = localDay(1_800_000_000_000L)
        val records = listOf(
            record(shiftDay(today, -7), EmotionType.SAD),
            record(shiftDay(today, -6), EmotionType.ANXIOUS),
            record(shiftDay(today, -2), EmotionType.CALM),
            record(shiftDay(today, -1), EmotionType.HAPPY),
            record(shiftDay(today, -1) + 60_000, EmotionType.HAPPY)
        )
        val history = EmotionHistory(records, today)
        assertEquals(7, history.week.size)
        assertEquals(shiftDay(today, -6), history.week.first())
        assertEquals(4, history.weekCount)
        assertEquals(2, history.streak())
        assertTrue(history.weekReport().contains("Vui vẻ ×2"))
        assertFalse(history.weekReport().contains("nội dung riêng"))
        assertFalse(history.weekReport().contains("Buồn bã"))
    }

    private fun record(time: Long, emotion: EmotionType) =
        EmotionRecord(time, emotion, "Công việc", "nội dung riêng", time)
}
