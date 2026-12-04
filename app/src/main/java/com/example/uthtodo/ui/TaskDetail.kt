package com.example.uthtodo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.uthtodo.MockDetail
import com.example.uthtodo.data.Subtask
import com.example.uthtodo.data.Task
import com.example.uthtodo.data.dueLabel

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskDetailScreen(
    task: Task,
    busy: Boolean,
    apiConnected: Boolean,
    backHome: () -> Unit,
    edit: () -> Unit,
    complete: () -> Unit,
    delete: () -> Unit,
    change: ((Task) -> Task) -> Unit,
    checkRemote: suspend (Long) -> MockDetail?
) {
    var deleteTask by rememberSaveable(task.id) { mutableStateOf(false) }
    var openSubtask by rememberSaveable(task.id) { mutableStateOf(false) }
    var subtaskId by rememberSaveable(task.id) { mutableStateOf<String?>(null) }
    var removalId by rememberSaveable(task.id) { mutableStateOf<String?>(null) }
    var remoteResult by remember(task.id, apiConnected) { mutableStateOf<MockDetail?>(null) }
    var remoteLoading by remember(task.id, apiConnected) { mutableStateOf(false) }
    val subtaskDone = task.subtasks.count(Subtask::done)
    val progress = if (task.subtasks.isEmpty()) 0f else subtaskDone.toFloat() / task.subtasks.size
    LaunchedEffect(task.id, apiConnected) {
        if (apiConnected) task.remoteId?.let {
            remoteLoading = true
            remoteResult = checkRemote(it)
            remoteLoading = false
        }
    }

    ContentList {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CategoryBadge(task.category)
                PriorityBadge(task.priority)
            }
        }
        item {
            Text(task.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            TextButton(onClick = edit, enabled = !busy) {
                Icon(Icons.Default.Edit, null, Modifier.padding(end = 6.dp))
                Text("Sửa công việc")
            }
        }
        if (remoteLoading || remoteResult != null) item {
            val summary = remoteResult?.task?.let { "API mock · #${it.remoteId} · ${it.title}" }
            Text(
                summary ?: remoteResult?.error ?: "Đang tải chi tiết từ API mock…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                    DetailLine(Icons.Default.DateRange, "Hạn chót", task.dueLabel())
                    HorizontalDivider()
                    DetailLine(Icons.Default.Notifications, "Nhắc nhở", if (task.remind) "Trước 15 phút" else "Tắt")
                }
            }
        }
        if (task.note.isNotBlank()) item {
            Text("Ghi chú", style = MaterialTheme.typography.titleMedium)
            Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface
            ) { Text(task.note, Modifier.padding(14.dp)) }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Việc nhỏ", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text("$subtaskDone/${task.subtasks.size}")
            }
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        }
        if (task.subtasks.isEmpty()) item {
            Text("Chưa có việc nhỏ.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(task.subtasks, key = Subtask::id) { subtask ->
            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = subtask.done,
                        onCheckedChange = { checked ->
                            change { current ->
                                current.copy(subtasks = current.subtasks.map {
                                    if (it.id == subtask.id) it.copy(done = checked) else it
                                })
                            }
                        }, enabled = !busy,
                        modifier = Modifier.semantics { contentDescription = "Hoàn thành việc nhỏ ${subtask.title}" }
                    )
                    Text(
                        subtask.title, Modifier.weight(1f),
                        textDecoration = if (subtask.done) TextDecoration.LineThrough else TextDecoration.None
                    )
                    IconButton(onClick = { subtaskId = subtask.id; openSubtask = true }, enabled = !busy) {
                        Icon(Icons.Default.Edit, "Sửa việc nhỏ ${subtask.title}")
                    }
                    IconButton(onClick = { removalId = subtask.id }, enabled = !busy) {
                        Icon(Icons.Default.Delete, "Xóa việc nhỏ ${subtask.title}", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
        item {
            TextButton(onClick = { subtaskId = null; openSubtask = true }, enabled = !busy) {
                Icon(Icons.Default.Add, null, Modifier.padding(end = 6.dp))
                Text("Thêm việc nhỏ")
            }
        }
        item {
            Button(onClick = complete, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (task.done) "Đánh dấu chưa hoàn thành" else "Đánh dấu hoàn thành")
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                TextButton(onClick = backHome) { Text("Về Trang chủ") }
                TextButton(onClick = { deleteTask = true }, enabled = !busy) {
                    Text("Xóa công việc", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
    if (deleteTask) ConfirmDelete("Xóa công việc?", "Công việc và các việc nhỏ sẽ bị xóa.", { deleteTask = false }) {
        deleteTask = false
        delete()
    }
    val target = task.subtasks.find { it.id == removalId }
    if (target != null) ConfirmDelete("Xóa việc nhỏ?", target.title, { removalId = null }) {
        removalId = null
        change { current -> current.copy(subtasks = current.subtasks.filterNot { it.id == target.id }) }
    }
    if (openSubtask) {
        val existing = task.subtasks.find { it.id == subtaskId }
        SubtaskForm(existing, { openSubtask = false }) { title ->
            openSubtask = false
            change { current ->
                val updated = if (existing == null) current.subtasks + Subtask(title = title)
                    else current.subtasks.map { if (it.id == existing.id) it.copy(title = title) else it }
                current.copy(subtasks = updated)
            }
        }
    }
}

@Composable
private fun DetailLine(icon: ImageVector, title: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun ConfirmDelete(title: String, description: String, close: () -> Unit, confirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = close, title = { Text(title) }, text = { Text(description) },
        confirmButton = { TextButton(onClick = confirm) { Text("Xóa", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = close) { Text("Hủy") } }
    )
}

@Composable
private fun SubtaskForm(existing: Subtask?, close: () -> Unit, save: (String) -> Unit) {
    var title by rememberSaveable(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (existing == null) "Thêm việc nhỏ" else "Sửa việc nhỏ") },
        text = {
            OutlinedTextField(
                title, { title = it.take(120) }, modifier = Modifier.fillMaxWidth(),
                singleLine = true, label = { Text("Tên việc nhỏ") }
            )
        },
        confirmButton = { TextButton(onClick = { save(title.trim()) }, enabled = title.isNotBlank()) { Text("Lưu") } },
        dismissButton = { TextButton(onClick = close) { Text("Hủy") } }
    )
}
