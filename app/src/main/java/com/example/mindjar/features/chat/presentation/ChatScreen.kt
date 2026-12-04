package com.example.mindjar.features.chat.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindjar.core.common.dateLabel
import com.example.mindjar.core.data.LocalUserState
import com.example.mindjar.features.doctor.presentation.DoctorAvatar
import com.example.mindjar.features.doctor.presentation.DoctorProfile
import com.example.mindjar.features.emotion.domain.model.EmotionHistory
import com.example.mindjar.ui.theme.*

@Composable
internal fun ChatScreen(
    doctor: DoctorProfile,
    state: LocalUserState,
    history: EmotionHistory,
    onBack: () -> Unit
) {
    var messages by remember(doctor.name) { mutableStateOf(state.conversation(doctor.name)) }
    var draft by rememberSaveable(doctor.name) { mutableStateOf("") }
    var showReport by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.scrollToItem(messages.size)
    }

    fun sendDraft() {
        val message = draft.trim()
        if (message.isBlank()) return
        messages = state.send(doctor.name, message)
        draft = ""
    }

    Column(Modifier.fillMaxSize().background(JarBackground).safeDrawingPadding().imePadding()) {
        Row(
            Modifier.fillMaxWidth().background(Color.White).padding(end = 16.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = "Quay lại" }) {
                Text("‹", fontSize = 28.sp, color = JarInk)
            }
            DoctorAvatar(doctor, 37.dp)
            Column(Modifier.padding(start = 10.dp)) {
                Text(doctor.name, color = JarInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Trò chuyện mẫu · lưu trên thiết bị", color = JarSageDark, fontSize = 12.sp)
            }
        }
        HorizontalDivider(color = JarLine)
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ChatBubble(
                    text = "Bạn có thể thử nhắn tin hoặc đính kèm tổng kết cảm xúc 7 ngày trong cuộc trò chuyện này.",
                    time = "MindJar",
                    outgoing = false
                )
            }
            items(messages) { message ->
                ChatBubble(
                    text = message.text,
                    time = dateLabel(message.sentAt, "HH:mm"),
                    outgoing = true,
                    report = message.isReport
                )
            }
        }
        HorizontalDivider(color = JarLine)
        Row(
            Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { showReport = true },
                modifier = Modifier.semantics { contentDescription = "Đính kèm báo cáo" }
            ) {
                Text("+", color = JarSageDark, fontSize = 22.sp)
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(1000) },
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                placeholder = { Text("Nhập tin nhắn…", fontSize = 13.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { sendDraft() })
            )
            IconButton(
                onClick = ::sendDraft,
                enabled = draft.isNotBlank(),
                modifier = Modifier.semantics { contentDescription = "Gửi tin nhắn" }
            ) {
                Text("↑", color = if (draft.isBlank()) JarMuted else JarSageDark, fontSize = 24.sp)
            }
        }
    }
    if (showReport) {
        AlertDialog(
            onDismissRequest = { showReport = false },
            title = { Text("Đính kèm báo cáo 7 ngày?") },
            text = {
                Text(
                    if (history.weekCount > 0) "Báo cáo gồm số lần ghi nhận theo cảm xúc và ngày. Ghi chú riêng được giữ trong nhật ký."
                    else "Chưa có cảm xúc nào được lưu trong 7 ngày qua."
                )
            },
            confirmButton = {
                TextButton(enabled = history.weekCount > 0, onClick = {
                    messages = state.send(doctor.name, history.weekReport(), isReport = true)
                    showReport = false
                }) { Text("Đính kèm") }
            },
            dismissButton = { TextButton(onClick = { showReport = false }) { Text("Đóng") } }
        )
    }
}

@Composable
private fun ChatBubble(text: String, time: String, outgoing: Boolean, report: Boolean = false) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (outgoing) Alignment.End else Alignment.Start
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(.84f),
            shape = RoundedCornerShape(16.dp),
            color = when {
                report -> JarSageLight
                outgoing -> JarSageDark
                else -> Color.White
            }
        ) {
            Text(
                text,
                Modifier.padding(12.dp),
                color = if (outgoing && !report) Color.White else JarInk,
                fontSize = 14.sp
            )
        }
        Text(time, Modifier.padding(top = 4.dp), color = JarMuted, fontSize = 10.sp)
    }
}
