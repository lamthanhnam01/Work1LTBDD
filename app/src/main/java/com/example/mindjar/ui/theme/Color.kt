package com.example.mindjar.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.mindjar.features.home.domain.model.EmotionType

val JarBackground = Color(0xFFF9FAF9)
val JarSage = Color(0xFF7EA18A)
val JarSageDark = Color(0xFF6E957C)
val JarSageLight = Color(0xFFE8F1EB)
val JarInk = Color(0xFF243A31)
val JarMuted = Color(0xFF91A099)
val JarLine = Color(0xFFE6EBE7)
val JarYellow = Color(0xFFF3C331)
val JarTeal = Color(0xFF91CDD0)
val JarBlue = Color(0xFF4B96D8)
val JarPurple = Color(0xFF9B55CA)
val JarCoral = Color(0xFFD86A52)

fun EmotionType.tint(): Color = when (this) {
    EmotionType.HAPPY -> JarYellow
    EmotionType.CALM -> JarTeal
    EmotionType.SAD -> JarBlue
    EmotionType.ANXIOUS -> JarPurple
    EmotionType.STRESSED -> JarCoral
}
