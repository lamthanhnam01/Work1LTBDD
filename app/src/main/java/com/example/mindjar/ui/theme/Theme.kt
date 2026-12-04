package com.example.mindjar.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MindJarColorScheme = lightColorScheme(
    primary = JarSage,
    onPrimary = Color.White,
    secondary = JarSageDark,
    onSecondary = Color.White,
    background = JarBackground,
    onBackground = JarInk,
    surface = Color.White,
    onSurface = JarInk,
    surfaceVariant = JarSageLight,
    onSurfaceVariant = JarInk,
    outline = JarLine
)

@Composable
fun MindJarTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MindJarColorScheme,
        typography = Typography,
        content = content
    )
}
