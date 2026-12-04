package com.example.mindjar.features.home.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindjar.ui.theme.JarSage
import com.example.mindjar.ui.theme.JarSageLight
import com.example.mindjar.ui.theme.JarSageDark

@Composable
fun CauseSelector(value: String, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("Công việc", "Học tập", "Gia đình").forEach { cause ->
                CauseChip(cause, value == cause) { onChange(cause) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("Tình cảm", "Tài chính").forEach { cause ->
                CauseChip(cause, value == cause) { onChange(cause) }
            }
        }
    }
}

@Composable
private fun CauseChip(title: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(
                color = if (selected) JarSage else JarSageLight,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            color = if (selected) Color.White else JarSageDark
        )
    }
}
