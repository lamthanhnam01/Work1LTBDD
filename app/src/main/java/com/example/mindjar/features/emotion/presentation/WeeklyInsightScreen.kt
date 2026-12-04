package com.example.mindjar.features.emotion.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindjar.core.common.dateLabel
import com.example.mindjar.features.emotion.domain.model.EmotionWeek
import com.example.mindjar.features.emotion.domain.model.WeeklyEmotionInsight
import com.example.mindjar.features.home.domain.model.EmotionType
import com.example.mindjar.ui.theme.*

@Composable
internal fun WeeklyInsightScreen(insight: WeeklyEmotionInsight, onClose: () -> Unit) {
    Column(Modifier.fillMaxSize().background(JarBackground).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose, modifier = Modifier.semantics { contentDescription = "Quay lại" }) {
                Text("‹", color = JarInk, fontSize = 28.sp)
            }
            Text("Tổng kết & đánh giá", color = JarInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InsightCard("4 tuần gần nhất") {
                Text("${insight.total} lần ghi nhận", color = JarMuted, fontSize = 13.sp)
                insight.weeks.forEach { WeekRow(it) }
            }
            InsightCard("Nhận xét từ nhật ký") {
                Text(insight.observation, color = JarInk, fontSize = 14.sp)
                insight.comparison?.let { Text(it, color = JarInk, fontSize = 14.sp) }
            }
            InsightCard("Gợi ý cho tuần tới") {
                Text(insight.suggestion, color = JarInk, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun InsightCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(title, color = JarInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun WeekRow(week: EmotionWeek) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                dateLabel(week.start, "dd/MM") + " – " + dateLabel(week.end, "dd/MM"),
                Modifier.weight(1f),
                color = JarInk,
                fontSize = 13.sp
            )
            Text("${week.recordedDays}/7 ngày · ${week.total} lần", color = JarMuted, fontSize = 12.sp)
        }
        val segments = EmotionType.entries.filter { it in week.counts }
        Row(
            Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(JarLine)
        ) {
            segments.forEach { emotion ->
                Box(Modifier.weight(week.counts.getValue(emotion).toFloat()).fillMaxHeight().background(emotion.tint()))
            }
        }
        if (week.total > 0) {
            Text(
                segments.joinToString(" · ") { "${it.label} ${week.counts.getValue(it)}" },
                color = JarMuted,
                fontSize = 11.sp
            )
        }
    }
}
