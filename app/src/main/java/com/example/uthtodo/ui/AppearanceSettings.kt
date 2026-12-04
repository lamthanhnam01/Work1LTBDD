package com.example.uthtodo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uthtodo.data.AccentColor
import com.example.uthtodo.data.Appearance
import com.example.uthtodo.data.PreferencesState
import com.example.uthtodo.data.TextSize
import com.example.uthtodo.ui.theme.swatchColor
import kotlin.math.roundToInt

private val appearanceOptions = listOf(Appearance.Light, Appearance.Dark, Appearance.System)

@Composable
internal fun AppearanceSettings(
    preferences: PreferencesState,
    enabled: Boolean,
    onAppearance: (Appearance) -> Unit,
    onAccent: (AccentColor) -> Unit,
    onTextSize: (TextSize) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            appearanceOptions.forEach { appearance ->
                AppearanceOption(
                    appearance, preferences.appearance == appearance, enabled, Modifier.weight(1f)
                ) { onAppearance(appearance) }
            }
        }
        HorizontalDivider()
        AccentPicker(preferences.accentColor, enabled, onAccent)
        HorizontalDivider()
        TextSizePicker(preferences.textSize, enabled, onTextSize)
    }
}

@Composable
private fun AppearanceOption(
    option: Appearance,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    Column(
        modifier.clip(shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(bottom = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(66.dp),
            shape = shape,
            color = colors.surface,
            border = BorderStroke(
                if (selected) 2.dp else 1.dp,
                if (selected) colors.primary else colors.outlineVariant
            )
        ) {
            Row(Modifier.fillMaxSize().padding(3.dp)) {
                when (option) {
                    Appearance.Light -> AppearanceSample(false, Modifier.weight(1f))
                    Appearance.Dark -> AppearanceSample(true, Modifier.weight(1f))
                    Appearance.System -> {
                        AppearanceSample(false, Modifier.weight(1f))
                        AppearanceSample(true, Modifier.weight(1f))
                    }
                }
            }
        }
        Text(
            option.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun AppearanceSample(dark: Boolean, modifier: Modifier) {
    val background = if (dark) Color(0xFF171820) else Color(0xFFEEF0F5)
    val card = if (dark) Color(0xFF363740) else Color.White
    val line = if (dark) Color(0xFF7B7D88) else Color(0xFFBFC5D4)
    val shape = RoundedCornerShape(5.dp)
    Column(
        modifier.fillMaxSize().background(background, shape).padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.fillMaxWidth(0.48f).height(4.dp).background(line, CircleShape))
        repeat(2) {
            Box(Modifier.fillMaxWidth().height(13.dp).background(card, shape))
        }
    }
}

@Composable
private fun AccentPicker(selected: AccentColor, enabled: Boolean, onSelect: (AccentColor) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val rowFits = maxWidth / LocalDensity.current.fontScale >= 295.dp
        val swatches: @Composable () -> Unit = {
            Row(Modifier.selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                AccentColor.entries.forEach { option ->
                    AccentSwatch(option, option == selected, enabled) { onSelect(option) }
                }
            }
        }
        if (rowFits) {
            Row(
                Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Màu chủ đạo", style = MaterialTheme.typography.bodyMedium)
                swatches()
            }
        } else {
            Column {
                Text("Màu chủ đạo", style = MaterialTheme.typography.bodyMedium)
                swatches()
            }
        }
    }
}

@Composable
private fun AccentSwatch(option: AccentColor, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(48.dp).clip(CircleShape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = option.label },
        contentAlignment = Alignment.Center
    ) {
        val outline = if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
            else Modifier
        Box(Modifier.size(32.dp).then(outline).padding(4.dp)) {
            Box(Modifier.fillMaxSize().background(option.swatchColor, CircleShape))
        }
    }
}

@Composable
private fun TextSizePicker(textSize: TextSize, enabled: Boolean, onSelect: (TextSize) -> Unit) {
    var position by remember(textSize) { mutableFloatStateOf(textSize.ordinal.toFloat()) }
    val preview = TextSize.entries[position.roundToInt()]
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Cỡ chữ", style = MaterialTheme.typography.bodyMedium)
            Text(preview.label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        }
        Row(
            Modifier.weight(1.5f, fill = false).widthIn(max = 210.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("A", Modifier.clearAndSetSemantics {}, fontSize = 11.sp, color = colors.onSurfaceVariant)
            Slider(
                value = position, onValueChange = { position = it },
                modifier = Modifier.weight(1f).semantics {
                    contentDescription = "Cỡ chữ"
                    stateDescription = preview.label
                },
                enabled = enabled,
                onValueChangeFinished = {
                    val selected = TextSize.entries[position.roundToInt()]
                    if (selected != textSize) onSelect(selected)
                },
                valueRange = 0f..TextSize.entries.lastIndex.toFloat(),
                steps = TextSize.entries.size - 2
            )
            Text("A", Modifier.clearAndSetSemantics {}, fontSize = 19.sp, color = colors.onSurfaceVariant)
        }
    }
}
