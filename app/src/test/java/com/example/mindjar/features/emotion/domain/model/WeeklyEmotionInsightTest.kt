package com.example.mindjar.features.emotion.domain.model

import com.example.mindjar.core.common.localDay
import com.example.mindjar.core.common.shiftDay
import com.example.mindjar.features.home.domain.model.EmotionRecord
import com.example.mindjar.features.home.domain.model.EmotionType
import org.junit.Assert.*
import org.junit.Test

class WeeklyEmotionInsightTest {
    private val today = localDay(1_800_000_000_000L)

    @Test
    fun reportUsesFourWeeksAndComparesRecordedEmotions() {
        val records = listOf(
            entry(-28, EmotionType.SAD),
            entry(-27, EmotionType.HAPPY),
            entry(-13, EmotionType.CALM),
            entry(-11, EmotionType.CALM),
            entry(-7, EmotionType.CALM),
            entry(-6, EmotionType.ANXIOUS),
            entry(-4, EmotionType.ANXIOUS),
            entry(-2, EmotionType.ANXIOUS),
            entry(0, EmotionType.ANXIOUS),
            entry(1, EmotionType.SAD)
        )
        val insight = weeklyInsight(EmotionHistory(records, today))
        assertEquals(4, insight.weeks.size)
        assertEquals(8, insight.total)
        assertEquals(listOf(1, 0, 3, 4), insight.weeks.map { it.total })
        assertTrue(insight.observation.contains("Lo âu"))
        assertTrue(insight.comparison.orEmpty().contains("100%") && insight.comparison.orEmpty().contains("0%"))
        assertFalse(insight.suggestion.contains("ghi chú riêng"))
    }

    @Test
    fun sparseHistoryDoesNotCompareWeeks() {
        val insight = weeklyInsight(EmotionHistory(listOf(entry(0, EmotionType.ANXIOUS)), today))
        assertNull(insight.comparison)
        assertTrue(insight.suggestion.contains("vài ngày khác nhau"))
    }

    private fun entry(offset: Int, emotion: EmotionType): EmotionRecord {
        val time = shiftDay(today, offset)
        return EmotionRecord(time, emotion, "Học tập", "ghi chú riêng", time)
    }
}
