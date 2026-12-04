package com.example.mindjar.features.home.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.mindjar.features.home.domain.model.EmotionRecord
import com.example.mindjar.features.home.domain.model.EmotionType
import com.example.mindjar.ui.theme.JarSage
import com.example.mindjar.ui.theme.tint
import kotlin.math.min

@Composable
fun EmotionJar(
    records: List<EmotionRecord>,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val (jarW, jarH, lidH) = remember(canvasSize, density) {
        with(density) {
            val width = min(canvasSize.width * .64f, 230.dp.toPx())
            val height = min(canvasSize.height * .77f, 295.dp.toPx())
            Triple(width, height, min(26.dp.toPx(), height * .20f))
        }
    }
    if (jarW <= 0f || jarH <= 0f) {
        Spacer(modifier.onSizeChanged { canvasSize = it })
        return
    }

    val glassH = jarH - lidH * .95f
    val radius = with(density) { minOf(jarW * .103f, glassH * .080f, 23.dp.toPx()) }
    val recentRecords = remember(records) { records.takeLast(12) }
    val physics = remember(jarW, glassH, radius) {
        JarPhysics(height = glassH / jarW, radius = radius / jarW).apply {
            updateRecords(recentRecords)
        }
    }
    var positions by remember(physics) { mutableStateOf(physics.positions()) }
    var shakes by remember(physics) { mutableIntStateOf(0) }
    val marbleBrushes = remember(radius) {
        EmotionType.entries.associateWith { emotion ->
            val tone = emotion.tint()
            Brush.radialGradient(
                colors = listOf(tone.copy(alpha = .83f), tone),
                center = Offset(-radius * .3f, -radius * .4f),
                radius = radius * 1.6f
            )
        }
    }
    LaunchedEffect(physics, recentRecords, shakes) {
        physics.updateRecords(recentRecords)
        positions = physics.positions()
        if (physics.isMoving) {
            var previous = withFrameNanos { it }
            while (physics.isMoving) {
                val frame = withFrameNanos { it }
                physics.advance((frame - previous) / 1_000_000_000f)
                positions = physics.positions()
                previous = frame
            }
        }
    }

    val jarDrawing = Modifier.drawWithCache {
        val left = (size.width - jarW) / 2f
        val top = (size.height - jarH) / 2f
        val glassTop = top + lidH * 0.95f
        val bottom = top + jarH
        val right = left + jarW
        val bottomBend = physics.bottomBend * jarW

        val shadowBrush = Brush.radialGradient(
            colors = listOf(Color(0x290C4226), Color.Transparent),
            center = Offset(size.width * 0.5f, bottom + 5.dp.toPx()),
            radius = jarW * .77f
        )

        val jarOutline = Path().apply {
            moveTo(left + jarW * .29f, glassTop)
            lineTo(right - jarW * .29f, glassTop)
            cubicTo(
                right - jarW * .06f, glassTop,
                right, glassTop + glassH * .13f,
                right, glassTop + glassH * .23f
            )
            lineTo(right, bottom - bottomBend)
            cubicTo(
                right, bottom - bottomBend / 3f,
                right - jarW * .09f, bottom,
                right - jarW * .19f, bottom
            )
            lineTo(left + jarW * .19f, bottom)
            cubicTo(
                left + jarW * .09f, bottom,
                left, bottom - bottomBend / 3f,
                left, bottom - bottomBend
            )
            lineTo(left, glassTop + glassH * .23f)
            cubicTo(
                left, glassTop + glassH * .13f,
                left + jarW * .06f, glassTop,
                left + jarW * .29f, glassTop
            )
            close()
        }

        val glassBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFFF9FCFA), Color(0xFFE2F0EC)),
            startY = glassTop,
            endY = bottom
        )
        onDrawBehind {
            drawOval(
                brush = shadowBrush,
                topLeft = Offset(left - jarW * .11f, bottom - 17.dp.toPx()),
                size = Size(jarW * 1.22f, 45.dp.toPx())
            )
            drawPath(jarOutline, brush = glassBrush)
            clipPath(jarOutline) {
                positions.forEach { bead ->
                    translate(left + bead.x * jarW, glassTop + bead.y * jarW) {
                        drawCircle(
                            brush = marbleBrushes.getValue(bead.emotion),
                            radius = radius,
                            center = Offset.Zero
                        )
                        drawOval(
                            color = Color.White.copy(alpha = .42f),
                            topLeft = Offset(-radius * .52f, -radius * .67f),
                            size = Size(radius * .55f, radius * .30f)
                        )
                    }
                }
            }

            drawPath(jarOutline, color = Color(0xFFCADCD2), style = Stroke(1.65.dp.toPx()))
            drawLine(
                color = Color.White.copy(alpha = .77f),
                start = Offset(left + jarW * .105f, glassTop + glassH * .25f),
                end = Offset(left + jarW * .105f, glassTop + glassH * .66f),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = JarSage,
                topLeft = Offset(left + jarW * .15f, top),
                size = Size(jarW * .70f, lidH),
                cornerRadius = CornerRadius(17.dp.toPx())
            )
        }
    }
    Spacer(
        modifier
            .onSizeChanged { canvasSize = it }
            .semantics {
                contentDescription = "Hũ cảm xúc"
                stateDescription = if (recentRecords.isEmpty()) "Hũ trống" else "${recentRecords.size} viên bi"
            }
            .clickable(
                enabled = recentRecords.isNotEmpty(),
                interactionSource = null,
                indication = null,
                onClickLabel = "Lắc hũ cảm xúc",
                role = Role.Button
            ) {
                physics.shake()
                shakes++
            }
            .then(jarDrawing)
    )
}
