package com.example.mindjar.features.home.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.mindjar.features.home.domain.model.EmotionRecord
import com.example.mindjar.features.home.domain.model.EmotionType
import com.example.mindjar.features.home.domain.model.currentJarCycle
import com.example.mindjar.features.home.presentation.components.CauseSelector
import com.example.mindjar.features.home.presentation.components.EmotionJar
import com.example.mindjar.features.home.presentation.components.EmotionPicker
import com.example.mindjar.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    todayCount: Int,
    displayName: String?,
    onSummaryClick: () -> Unit
) {
    val context = LocalContext.current
    val records = viewModel.records
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var jarCycle by remember(records) {
        mutableStateOf(currentJarCycle(records, System.currentTimeMillis()))
    }
    LaunchedEffect(lifecycle, records) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = System.currentTimeMillis()
                jarCycle = currentJarCycle(records, now)
                val resetsAt = jarCycle.resetsAt ?: break
                delay((resetsAt - now).coerceAtMost(60_000L))
            }
        }
    }

    JarHomeContent(
        records = jarCycle.records,
        todayCount = todayCount,
        displayName = displayName,
        selectedCause = viewModel.selectedCause,
        onCauseChanged = viewModel::selectCause,
        onEmotionSelected = viewModel::selectEmotion,
        onSummaryClick = onSummaryClick
    )

    val editingEmotion = viewModel.selectedEmotion
    if (editingEmotion != null) {
        var note by remember(editingEmotion) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = viewModel::dismissEmotion,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Ghi nhận ${editingEmotion.label.lowercase()}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(22.dp).background(editingEmotion.tint(), CircleShape)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Nguyên nhân: ${viewModel.selectedCause}", fontSize = 13.sp)
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Ghi chú (không bắt buộc)") },
                        placeholder = { Text("Hôm nay đã có chuyện gì?") },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val success = viewModel.saveEmotion(note)
                    Toast.makeText(
                        context,
                        if (success) "Đã lưu cảm xúc vào hũ!" else "Không thể lưu dữ liệu. Hãy thử lại.",
                        Toast.LENGTH_SHORT
                    ).show()
                }) { Text("Lưu cảm xúc", color = JarSageDark) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissEmotion) { Text("Hủy", color = JarMuted) }
            }
        )
    }
}

@Composable
private fun JarHomeContent(
    records: List<EmotionRecord>,
    todayCount: Int,
    displayName: String?,
    selectedCause: String,
    onCauseChanged: (String) -> Unit,
    onEmotionSelected: (EmotionType) -> Unit,
    onSummaryClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JarBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(43.dp).background(JarSageLight, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(displayName?.take(1)?.uppercase() ?: "?", fontSize = 22.sp, color = JarSageDark, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Chào ${displayName ?: "bạn"} 👋", color = JarMuted, fontSize = 12.sp, maxLines = 1)
                Text(
                    "Hôm nay bạn thấy thế nào?",
                    color = JarInk,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .background(Color.White, RoundedCornerShape(16.dp))
                    .clickable(onClickLabel = "Mở tổng kết ngày", onClick = onSummaryClick)
                    .padding(horizontal = 11.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).background(JarTeal, CircleShape))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        todayCount.toString(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = JarSageDark
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            EmotionJar(
                records = records,
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 7.dp,
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                )
                .background(
                    Color.White,
                    RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                )
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                "Chạm một viên bi để ghi nhận cảm xúc",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = JarMuted,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(15.dp))
            EmotionPicker(onEmotionSelected = onEmotionSelected)
            Spacer(Modifier.height(17.dp))
            Text("Nguyên nhân", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JarInk)
            Spacer(Modifier.height(10.dp))
            CauseSelector(value = selectedCause, onChange = onCauseChanged)
            Spacer(Modifier.height(2.dp))
        }
    }
}
