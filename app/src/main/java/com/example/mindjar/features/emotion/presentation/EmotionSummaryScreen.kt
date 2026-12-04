package com.example.mindjar.features.emotion.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindjar.features.emotion.domain.model.DailyEmotionSummary
import com.example.mindjar.features.home.domain.model.EmotionType
import com.example.mindjar.ui.theme.tint

private val PageBackground = Color(0xFFF7F7F8)
private val Ink = Color(0xFF293631)
private val MutedInk = Color(0xFF78827E)
private val JarGreen = Color(0xFF80A18C)
private val CalmTeal = Color(0xFFA8D9D9)
private val Violet = Color(0xFF9C4DE0)

/** Daily emotion summary screen based on page 2 of the MindJar design. */
@Composable
internal fun EmotionSummaryScreen(
    summary: DailyEmotionSummary,
    onShare: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(PageBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        val verticalScale = (maxHeight.value / 520f).coerceIn(1f, 1.5f)
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp * verticalScale),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tổng kết ngày ${summary.dateLabel}",
                    color = Ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                RoundAction(label = "Chia sẻ", symbol = "↗", onClick = onShare)
                Spacer(Modifier.width(14.dp))
                RoundAction(label = "Đóng", symbol = "×", onClick = onClose)
            }

            Spacer(Modifier.height(4.dp * verticalScale))
            JarSummaryCard(summary, verticalScale)
            Spacer(Modifier.height(8.dp * verticalScale))
            MoodInsightCard(summary, verticalScale)
            Spacer(Modifier.height(10.dp * verticalScale))
            Text(
                text = "Lời khuyên cho bạn",
                color = Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp * verticalScale))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecommendationCard(
                    verticalScale = verticalScale,
                    width = 240,
                    accent = CalmTeal,
                    title = "Bài tập thở 4-7-8",
                    description = "3 phút · Giảm căng thẳng nhanh",
                    action = "Tập ngay"
                )
                RecommendationCard(
                    verticalScale = verticalScale,
                    width = 240,
                    accent = Violet,
                    title = "Nhạc sóng thư giãn",
                    description = "Âm thanh nhẹ nhàng",
                    action = "Phát nhạc"
                )
            }
        }
    }
}
@Composable
private fun RoundAction(label: String, symbol: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(34.dp)
            .semantics { contentDescription = label }
            .shadow(5.dp, CircleShape)
            .background(Color.White, CircleShape)
    ) {
        Text(text = symbol, color = Ink, fontSize = 19.sp, lineHeight = 20.sp)
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun JarSummaryCard(summary: DailyEmotionSummary, verticalScale: Float) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp * verticalScale),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            JarIllustration(
                emotions = summary.emotions.takeLast(10),
                modifier = Modifier.size(width = 126.dp * verticalScale, height = 136.dp * verticalScale),
                verticalScale = verticalScale
            )
            Spacer(Modifier.height(4.dp * verticalScale))
            if (summary.shares.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(8.dp * verticalScale).clip(CircleShape)
                ) {
                    summary.shares.forEach { share ->
                        Box(Modifier.weight(share.count.toFloat()).fillMaxSize().background(share.emotion.tint()))
                    }
                }
                Spacer(Modifier.height(7.dp * verticalScale))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    summary.shares.forEach { share ->
                        LegendItem(share.emotion.tint(), "${share.emotion.label} ${share.percent}%")
                    }
                }
            }
        }
    }
}

@Composable
private fun JarIllustration(emotions: List<EmotionType>, modifier: Modifier, verticalScale: Float) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val jarLeft = canvasWidth * .15f
            val jarRight = canvasWidth * .85f
            val neckLeft = canvasWidth * .23f
            val neckRight = canvasWidth * .77f
            val bodyTop = canvasHeight * .18f
            val jarShortening = 10.dp.toPx()
            val bodyBottom = canvasHeight * .94f - jarShortening
            val topCorner = (22.dp * verticalScale).toPx()
            val bottomCorner = (12.dp * verticalScale).toPx()

            // Soft contact shadow beneath the flat glass base.
            drawOval(
                color = Color(0x2452736A),
                topLeft = Offset(jarLeft - 8.dp.toPx(), bodyBottom - 2.dp.toPx()),
                size = Size(jarRight - jarLeft + 16.dp.toPx(), 13.dp.toPx())
            )

            // The body has its own rounded top edge; the separate neck rests on that edge.
            val jarPath = Path().apply {
                moveTo(jarLeft + topCorner, bodyTop)
                lineTo(jarRight - topCorner, bodyTop)
                quadraticTo(jarRight, bodyTop, jarRight, bodyTop + topCorner)
                lineTo(jarRight, bodyBottom - bottomCorner)
                quadraticTo(jarRight, bodyBottom, jarRight - bottomCorner, bodyBottom)
                lineTo(jarLeft + bottomCorner, bodyBottom)
                quadraticTo(jarLeft, bodyBottom, jarLeft, bodyBottom - bottomCorner)
                lineTo(jarLeft, bodyTop + topCorner)
                quadraticTo(jarLeft, bodyTop, jarLeft + topCorner, bodyTop)
                close()
            }
            drawPath(
                path = jarPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFF7FBF9), Color(0xFFDCEAE6)),
                    startY = canvasHeight * .16f,
                    endY = bodyBottom
                )
            )
            drawPath(path = jarPath, color = Color(0xFFD2E1DC), style = Stroke(width = 1.5.dp.toPx()))

            // Short neck rim and glass reflections.
            drawLine(
                color = Color.White.copy(alpha = .88f),
                start = Offset(neckLeft + 2.dp.toPx(), bodyTop + 1.dp.toPx()),
                end = Offset(neckRight - 2.dp.toPx(), bodyTop + 1.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )
            drawLine(
                color = Color.White.copy(alpha = .82f),
                start = Offset(jarLeft + 9.dp.toPx(), canvasHeight * .42f),
                end = Offset(jarLeft + 9.dp.toPx(), canvasHeight * .76f),
                strokeWidth = 2.dp.toPx()
            )

            val slots = listOf(
                .42f to .874f, .58f to .874f, .26f to .874f, .74f to .874f,
                .50f to .747f, .34f to .747f, .66f to .747f,
                .42f to .620f, .58f to .620f, .50f to .493f
            )
            val radius = (9.dp * verticalScale).toPx()
            emotions.forEachIndexed { index, emotion ->
                val (x, y) = slots[index]
                val color = emotion.tint()
                val center = Offset(canvasWidth * x, canvasHeight * y - jarShortening)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = .72f), color, color.copy(alpha = .94f)),
                        center = center - Offset(radius * .3f, radius * .35f),
                        radius = radius * 1.6f
                    ),
                    radius = radius,
                    center = center
                )
                drawCircle(Color.White.copy(alpha = .63f), radius = radius * .22f, center = center - Offset(radius * .35f, radius * .4f))
            }
        }
        // The neck is a separate glass piece, partly hidden by the overlapping lid.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp * verticalScale)
                .width(68.dp * verticalScale)
                .height(19.dp * verticalScale)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFFF5FAF8), Color(0xFFE4EFEB)))
                )
                .border(1.dp, Color(0xFFD2E1DC), RoundedCornerShape(4.dp))
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp * verticalScale)
                .width(72.dp * verticalScale)
                .height(20.dp * (2f / 3f) * verticalScale)
                .shadow(2.dp, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(JarGreen)
        )
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(6.dp).background(color, CircleShape))
        Text(text = label, color = MutedInk, fontSize = 8.sp, maxLines = 1)
    }
}

@Composable
private fun MoodInsightCard(summary: DailyEmotionSummary, verticalScale: Float) {
    val highestCount = summary.shares.maxOfOrNull { it.count }
    val leadingEmotions = summary.shares.filter { it.count == highestCount }
    val title = when (leadingEmotions.size) {
        0 -> "Chưa có ghi nhận"
        1 -> leadingEmotions.single().emotion.label
        else -> "Nhiều cảm xúc nổi bật"
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp * verticalScale)) {
            Text("Cảm xúc ghi nhận nhiều nhất", color = MutedInk, fontSize = 10.sp)
            Spacer(Modifier.height(4.dp * verticalScale))
            Text(title, color = JarGreen, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp * verticalScale))
            Text(
                text = when (leadingEmotions.size) {
                    0 -> "Thêm một viên bi ở Trang chủ để bắt đầu tổng kết hôm nay."
                    1 -> "$highestCount trong ${summary.total} lần ghi nhận cảm xúc hôm nay."
                    else -> leadingEmotions.joinToString(" · ") { "${it.emotion.label} (${it.count} lần)" }
                },
                color = Ink,
                fontSize = 10.sp,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
private fun RecommendationCard(
    verticalScale: Float,
    width: Int,
    accent: Color,
    title: String,
    description: String,
    action: String
) {
    Card(
        modifier = Modifier.width(width.dp).height(106.dp * verticalScale),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp * verticalScale)) {
            Box(
                modifier = Modifier
                    .size(24.dp * verticalScale)
                    .background(accent.copy(alpha = .3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(9.dp * verticalScale).background(accent, CircleShape))
            }
            Spacer(Modifier.height(5.dp * verticalScale))
            Text(title, color = Ink, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(description, color = MutedInk, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f))
            Surface(color = JarGreen, shape = CircleShape) {
                Text(action, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp))
            }
        }
    }
}
