package com.example.mindjar.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindjar.ui.theme.JarLine
import com.example.mindjar.ui.theme.JarMuted
import com.example.mindjar.ui.theme.JarSageDark

private val labels = listOf("Trang chủ", "Nhật ký hũ", "Tư vấn bác sĩ", "Cá nhân")

@Composable
fun MainBottomBar(currentTab: Int, onSelect: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .background(Color.White)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = .8.dp, color = JarLine)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { index, label ->
                val color = if (currentTab == index) JarSageDark else JarMuted
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(index) },
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TabGlyph(index = index, color = color)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        maxLines = 1,
                        fontWeight = if (currentTab == index) FontWeight.SemiBold else FontWeight.Normal,
                        color = color
                    )
                }
            }
        }
    }
}

@Composable
private fun TabGlyph(index: Int, color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val line = 1.7.dp.toPx()
        when (index) {
            0 -> {
                // Jar-shaped home outline
                drawRoundRect(color, Offset(w * .19f, h * .28f), Size(w * .62f, h * .58f), CornerRadius(4.dp.toPx()), style = Stroke(line))
                drawLine(color, Offset(w * .31f, h * .23f), Offset(w * .69f, h * .23f), line, cap = StrokeCap.Round)
            }
            1 -> {
                drawRoundRect(color, Offset(w * .25f, h * .11f), Size(w * .50f, h * .77f), CornerRadius(3.dp.toPx()), style = Stroke(line))
                drawLine(color, Offset(w * .39f, h * .77f), Offset(w * .61f, h * .77f), line, cap = StrokeCap.Round)
            }
            2 -> {
                val chat = Path().apply {
                    moveTo(w * .22f, h * .21f)
                    lineTo(w * .78f, h * .21f)
                    quadraticTo(w * .88f, h * .21f, w * .88f, h * .34f)
                    lineTo(w * .88f, h * .65f)
                    quadraticTo(w * .88f, h * .78f, w * .74f, h * .78f)
                    lineTo(w * .43f, h * .78f)
                    lineTo(w * .26f, h * .91f)
                    lineTo(w * .26f, h * .78f)
                    quadraticTo(w * .12f, h * .78f, w * .12f, h * .62f)
                    lineTo(w * .12f, h * .34f)
                    quadraticTo(w * .12f, h * .21f, w * .22f, h * .21f)
                    close()
                }
                drawPath(chat, color, style = Stroke(line))
                drawCircle(color, radius = 1.4.dp.toPx(), center = Offset(w * .37f, h * .5f))
                drawCircle(color, radius = 1.4.dp.toPx(), center = Offset(w * .62f, h * .5f))
            }
            3 -> {
                drawCircle(color, radius = w * .14f, center = Offset(w * .5f, h * .28f), style = Stroke(line))
                drawArc(color, 190f, 160f, false, Offset(w * .21f, h * .48f), Size(w * .58f, h * .43f), style = Stroke(line, cap = StrokeCap.Round))
            }
        }
    }
}
