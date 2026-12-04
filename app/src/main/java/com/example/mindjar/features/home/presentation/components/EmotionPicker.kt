package com.example.mindjar.features.home.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindjar.features.home.domain.model.EmotionType
import com.example.mindjar.ui.theme.JarInk
import com.example.mindjar.ui.theme.tint

@Composable
fun EmotionPicker(onEmotionSelected: (EmotionType) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        EmotionType.entries.forEach { emotion ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onEmotionSelected(emotion) }
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(47.dp)
                        .background(emotion.tint(), CircleShape)
                ) {
                    Box(
                        Modifier
                            .padding(start = 10.dp, top = 7.dp)
                            .size(width = 19.dp, height = 9.dp)
                            .background(Color.White.copy(alpha = .36f), CircleShape)
                    )
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    text = emotion.label,
                    fontSize = 10.sp,
                    color = JarInk,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}
