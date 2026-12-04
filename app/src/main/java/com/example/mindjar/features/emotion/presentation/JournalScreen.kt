package com.example.mindjar.features.emotion.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindjar.core.common.dateLabel
import com.example.mindjar.features.emotion.domain.model.EmotionHistory
import com.example.mindjar.features.home.domain.model.EmotionRecord
import com.example.mindjar.features.home.domain.model.EmotionType
import com.example.mindjar.features.home.presentation.HomeViewModel
import com.example.mindjar.ui.theme.*

@Composable
internal fun JournalScreen(
    viewModel: HomeViewModel,
    history: EmotionHistory,
    hasVip: Boolean,
    onInsight: () -> Unit
) {
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedEmotion by rememberSaveable { mutableStateOf<EmotionType?>(null) }
    var dateMenu by remember { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val records = viewModel.records
    val visible = (selectedDay?.let { history.byDay[it].orEmpty() } ?: history.byDay.values.flatten())
        .filter { selectedEmotion == null || it.emotion == selectedEmotion }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Nhật ký hũ", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = JarInk)
                Text("${visible.size} lần ghi nhận", fontSize = 13.sp, color = JarMuted)
            }
            Box {
                OutlinedButton(onClick = { dateMenu = true }) {
                    Text(selectedDay?.let { dateLabel(it, "dd/MM/yy") } ?: "Mọi ngày")
                }
                DropdownMenu(expanded = dateMenu, onDismissRequest = { dateMenu = false }) {
                    DropdownMenuItem(text = { Text("Mọi ngày") }, onClick = {
                        selectedDay = null
                        dateMenu = false
                    })
                    ((history.byDay.keys + history.today).sortedDescending()).forEach { day ->
                        val label = if (day == history.today) "Hôm nay" else dateLabel(day, "dd/MM/yyyy")
                        DropdownMenuItem(text = { Text(label) }, onClick = {
                            selectedDay = day
                            dateMenu = false
                        })
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick = onInsight),
            shape = RoundedCornerShape(16.dp),
            color = JarSageLight
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Tổng kết & đánh giá", color = JarInk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        if (hasVip) "Nhận xét và gợi ý từ 4 tuần gần nhất" else "Nhận xét 4 tuần dành cho VIP",
                        color = JarSageDark,
                        fontSize = 12.sp
                    )
                }
                Text(if (hasVip) "›" else "🔒", color = JarSageDark, fontSize = 18.sp)
            }
        }

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FilterChip(selected = selectedEmotion == null, onClick = { selectedEmotion = null },
                label = { Text("Tất cả") })
            EmotionType.entries.forEach { emotion ->
                FilterChip(
                    selected = selectedEmotion == emotion,
                    onClick = { selectedEmotion = if (selectedEmotion == emotion) null else emotion },
                    label = { Text(emotion.label) },
                    leadingIcon = { Box(Modifier.size(8.dp).background(emotion.tint(), CircleShape)) }
                )
            }
        }
        if (visible.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    if (records.isEmpty()) "Chưa có ghi nhận nào.\nHãy thêm viên bi ở Trang chủ nhé!"
                    else "Không có ghi nhận với bộ lọc này.",
                    textAlign = TextAlign.Center,
                    color = JarMuted
                )
            }
        } else {
            LazyColumn(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(visible, key = { it.id }) { JournalEntry(it) }
            }
        }
        if (records.isNotEmpty()) {
            TextButton(onClick = { confirmClear = true }, modifier = Modifier.align(Alignment.End)) {
                Text("Xóa tất cả", color = JarCoral)
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Xóa toàn bộ nhật ký?") },
            text = { Text("Mọi bản ghi trên thiết bị sẽ bị xóa, kể cả bản ghi đang được lọc khỏi danh sách.") },
            confirmButton = {
                TextButton(onClick = {
                    if (viewModel.clearRecords()) {
                        confirmClear = false
                        selectedDay = null
                        selectedEmotion = null
                    } else {
                        Toast.makeText(context, "Không thể xóa dữ liệu", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Xóa", color = JarCoral) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Hủy") } }
        )
    }
}

@Composable
private fun JournalEntry(record: EmotionRecord) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().semantics {
            contentDescription = "Ghi nhận " + record.emotion.label
        }
    ) {
        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(33.dp).background(record.emotion.tint(), CircleShape))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(record.emotion.label, Modifier.weight(1f), color = JarInk, fontWeight = FontWeight.Bold)
                    Text(dateLabel(record.createdAt, "dd/MM · HH:mm"), color = JarMuted, fontSize = 11.sp)
                }
                Text(
                    record.cause,
                    Modifier.background(JarSageLight, CircleShape).padding(horizontal = 9.dp, vertical = 3.dp),
                    color = JarSageDark,
                    fontSize = 11.sp
                )
                if (record.note.isNotBlank()) Text(record.note, color = JarInk, fontSize = 13.sp)
            }
        }
    }
}
