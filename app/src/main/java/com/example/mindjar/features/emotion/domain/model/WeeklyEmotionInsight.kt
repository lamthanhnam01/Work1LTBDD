package com.example.mindjar.features.emotion.domain.model

import com.example.mindjar.core.common.shiftDay
import com.example.mindjar.features.home.domain.model.EmotionType
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class EmotionWeek(
    val start: Long,
    val end: Long,
    val recordedDays: Int,
    val counts: Map<EmotionType, Int>
) {
    val total: Int get() = counts.values.sum()
    fun percent(emotion: EmotionType): Int =
        if (total == 0) 0 else (100.0 * counts.getOrDefault(emotion, 0) / total).roundToInt()
}

internal data class WeeklyEmotionInsight(
    val weeks: List<EmotionWeek>,
    val observation: String,
    val comparison: String?,
    val suggestion: String
) {
    val total: Int get() = weeks.sumOf { it.total }
}

internal fun weeklyInsight(history: EmotionHistory): WeeklyEmotionInsight {
    val weeks = (3 downTo 0).map { index ->
        val start = shiftDay(history.today, -index * 7 - 6)
        val dates = (0..6).map { shiftDay(start, it) }
        val trackedDays = dates.mapNotNull { history.byDay[it] }
        EmotionWeek(start, dates.last(), trackedDays.size, trackedDays.flatten().groupingBy { it.emotion }.eachCount())
    }
    val totals = EmotionType.entries.associateWith { emotion -> weeks.sumOf { it.counts.getOrDefault(emotion, 0) } }
    val total = totals.values.sum()
    val recordedDays = weeks.sumOf { it.recordedDays }
    val maxCount = totals.values.max()
    val leading = totals.filterValues { it == maxCount }.keys
    val dominant = leading.singleOrNull()
    val observation = when {
        total == 0 -> "Chưa có cảm xúc nào được ghi trong 4 tuần gần nhất."
        dominant != null -> "${dominant.label} được ghi nhiều nhất, $maxCount trong $total lần."
        else -> leading.joinToString(", ") { it.label } + " cùng được ghi nhiều nhất, mỗi cảm xúc $maxCount lần."
    }
    val previous = weeks[2]
    val recent = weeks[3]
    val comparison = if (previous.recordedDays >= 3 && recent.recordedDays >= 3) {
        val biggestChange = EmotionType.entries.maxBy { abs(recent.percent(it) - previous.percent(it)) }
        val before = previous.percent(biggestChange)
        val after = recent.percent(biggestChange)
        if (abs(after - before) < 10) {
            "Tỷ lệ các cảm xúc ghi nhận ở hai tuần gần nhất khá gần nhau."
        } else {
            "${biggestChange.label} chiếm $after% số lần ghi ở tuần gần nhất, so với $before% ở tuần trước."
        }
    } else {
        null
    }
    val suggestion = if (recordedDays < 3) {
        "Thử ghi cảm xúc vào vài ngày khác nhau. Bạn có thể thêm một dòng về chuyện xảy ra lúc đó để dễ xem lại."
    } else {
        when (dominant) {
            EmotionType.HAPPY, EmotionType.CALM ->
                "Xem lại hoạt động nào thường đi cùng cảm xúc dễ chịu và thử dành thời gian cho một hoạt động đó trong tuần tới."
            EmotionType.SAD ->
                "Thử ghi lại một điều giúp bạn thấy dễ chịu hơn, chẳng hạn nghỉ một lúc hoặc nói chuyện với người bạn tin tưởng."
            EmotionType.ANXIOUS ->
                "Chọn một việc nhỏ bạn có thể làm hôm nay, rồi ghi lại cảm xúc trước và sau khi làm để xem có gì thay đổi."
            EmotionType.STRESSED ->
                "Thử nghỉ ngắn sau một việc cần tập trung, rồi ghi lại tình huống nào thường đi cùng cảm giác căng thẳng."
            null ->
                "Khi ghi cảm xúc tuần tới, hãy thử thêm thời điểm hoặc nguyên nhân để nhận ra tình huống nào thường lặp lại."
        }
    }
    return WeeklyEmotionInsight(weeks, observation, comparison, suggestion)
}
