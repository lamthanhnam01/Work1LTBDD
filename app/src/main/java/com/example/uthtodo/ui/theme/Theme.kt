package com.example.uthtodo.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.uthtodo.data.AccentColor

private val LightColors = lightColorScheme(
    tertiary = Color(0xFF825125),
    tertiaryContainer = Color(0xFFFFEBD5),
    onTertiaryContainer = Color(0xFF60380D),
    background = Color(0xFFF3F5FB),
    surface = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEDF0F9),
    surfaceContainerHigh = Color(0xFFE7EBF7),
    onBackground = Color(0xFF19223A),
    onSurface = Color(0xFF19223A),
    onSurfaceVariant = Color(0xFF505971),
    outline = Color(0xFF6D7692),
    outlineVariant = Color(0xFFDCE2F0)
)

private val DarkColors = darkColorScheme(
    tertiaryContainer = Color(0xFF563819),
    onTertiaryContainer = Color(0xFFFFDFBC),
    background = Color(0xFF111522),
    surface = Color(0xFF1B2233),
    surfaceContainer = Color(0xFF20293C),
    surfaceContainerHigh = Color(0xFF29324A),
    onBackground = Color(0xFFE6EAF8),
    onSurface = Color(0xFFE6EAF8),
    onSurfaceVariant = Color(0xFFBEC7DD),
    outline = Color(0xFF929BB5),
    outlineVariant = Color(0xFF3C4561)
)

private data class AccentTones(
    val primary: Color,
    val container: Color,
    val onContainer: Color,
    val onPrimary: Color = Color.White
)

private data class AccentPalette(val sample: Color, val light: AccentTones, val dark: AccentTones)

private val palettes = mapOf(
    AccentColor.Blue to AccentPalette(
        Color(0xFF3159E6),
        AccentTones(Color(0xFF334CCB), Color(0xFFE4E9FF), Color(0xFF172D95)),
        AccentTones(Color(0xFFB8C4FF), Color(0xFF3046B0), Color(0xFFEDF0FF), Color(0xFF142B86))
    ),
    AccentColor.Teal to AccentPalette(
        Color(0xFF008673),
        AccentTones(Color(0xFF007567), Color(0xFFB9F4E5), Color(0xFF00382E)),
        AccentTones(Color(0xFF75DBC7), Color(0xFF005146), Color(0xFFB9F4E5), Color(0xFF00382E))
    ),
    AccentColor.Orange to AccentPalette(
        Color(0xFFD35A2A),
        AccentTones(Color(0xFFAC4418), Color(0xFFFFDBC8), Color(0xFF672200)),
        AccentTones(Color(0xFFFFB697), Color(0xFF87320C), Color(0xFFFFDBC8), Color(0xFF571C02))
    ),
    AccentColor.Purple to AccentPalette(
        Color(0xFF7C43DA),
        AccentTones(Color(0xFF7140BF), Color(0xFFEDDDFF), Color(0xFF4B208D)),
        AccentTones(Color(0xFFD7BAFF), Color(0xFF58319B), Color(0xFFEDDDFF), Color(0xFF3F156F))
    )
)

internal val AccentColor.swatchColor: Color get() = palettes.getValue(this).sample

private val TodoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun UTHTodoTheme(darkTheme: Boolean, accent: AccentColor, content: @Composable () -> Unit) {
    val colorScheme = remember(darkTheme, accent) {
        val palette = palettes.getValue(accent)
        val tones = if (darkTheme) palette.dark else palette.light
        val base = if (darkTheme) DarkColors else LightColors
        base.copy(
            primary = tones.primary,
            onPrimary = tones.onPrimary,
            primaryContainer = tones.container,
            onPrimaryContainer = tones.onContainer,
            inversePrimary = if (darkTheme) palette.light.primary else palette.dark.primary,
            secondary = tones.primary,
            onSecondary = tones.onPrimary,
            secondaryContainer = tones.container,
            onSecondaryContainer = tones.onContainer,
            surfaceTint = tones.primary
        )
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = TodoShapes,
        content = content
    )
}
