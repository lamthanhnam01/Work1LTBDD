package com.example.uthtodo.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.uthtodo.data.Category
import com.example.uthtodo.data.Priority
import com.example.uthtodo.data.Task
import com.example.uthtodo.data.displayDate
import com.example.uthtodo.data.displayTime
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun TaskEditor(task: Task?, busy: Boolean, back: () -> Unit, save: (Task) -> Unit) {
    var title by rememberSaveable(task?.id) { mutableStateOf(task?.title.orEmpty()) }
    var note by rememberSaveable(task?.id) { mutableStateOf(task?.note.orEmpty()) }
    var category by rememberSaveable(task?.id) { mutableStateOf(task?.category ?: Category.Study) }
    var priority by rememberSaveable(task?.id) { mutableStateOf(task?.priority ?: Priority.Medium) }
    var dateText by rememberSaveable(task?.id) { mutableStateOf(task?.date?.toString()) }
    var timeText by rememberSaveable(task?.id) { mutableStateOf(task?.time?.toString()) }
    var reminders by rememberSaveable(task?.id) { mutableStateOf(task?.remind ?: false) }
    var showDate by rememberSaveable { mutableStateOf(false) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val date = dateText?.let(LocalDate::parse)
    val time = timeText?.let(LocalTime::parse)
    val blank = submitted && title.isBlank()
    val needsDeadline = submitted && reminders && (date == null || time == null)
    val permission = rememberNotificationPermission()
    val context = LocalContext.current

    ContentList {
        item {
            OutlinedTextField(
                value = title, onValueChange = { title = it.take(120) },
                label = { Text("Tên công việc *") },
                modifier = Modifier.fillMaxWidth(), enabled = !busy, singleLine = true,
                isError = blank, supportingText = {
                    if (blank) Text("Nhập tên công việc.") else Text("${title.length}/120")
                }
            )
        }
        item {
            OutlinedTextField(
                value = note, onValueChange = { note = it.take(2000) },
                label = { Text("Ghi chú") }, modifier = Modifier.fillMaxWidth(),
                minLines = 3, maxLines = 6, enabled = !busy
            )
        }
        item {
            Column {
                Text("Nhóm", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Category.entries.forEach {
                        FilterChip(category == it, { category = it }, { Text(it.label) }, enabled = !busy)
                    }
                }
            }
        }
        item {
            Column {
                Text("Ưu tiên", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Priority.entries.forEach {
                        FilterChip(priority == it, { priority = it }, { Text(it.label) }, enabled = !busy)
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Hạn chót", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showDate = true }, enabled = !busy) {
                        Icon(Icons.Default.DateRange, null)
                        Text(date?.let(::displayDate) ?: "Chọn ngày")
                    }
                    OutlinedButton(
                        onClick = {
                            val initial = time ?: LocalTime.now()
                            TimePickerDialog(
                                context,
                                { _, hour, minute -> timeText = LocalTime.of(hour, minute).toString() },
                                initial.hour, initial.minute, true
                            ).show()
                        }, enabled = !busy && date != null
                    ) { Text(time?.let(::displayTime) ?: "Chọn giờ") }
                    if (time != null) TextButton(
                        onClick = { timeText = null; reminders = false }, enabled = !busy
                    ) { Text("Bỏ giờ") }
                    if (date != null) TextButton(
                        onClick = { dateText = null; timeText = null; reminders = false }, enabled = !busy
                    ) { Text("Bỏ hạn") }
                }
                if (needsDeadline) Text("Chọn ngày và giờ để đặt nhắc nhở.", color = MaterialTheme.colorScheme.error)
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Nhắc trước 15 phút", style = MaterialTheme.typography.titleMedium)
                    if (reminders && !permission.allowed) {
                        Text(
                            "Cho phép thông báo trên thiết bị để nhận lời nhắc.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Switch(
                    checked = reminders, enabled = !busy,
                    onCheckedChange = {
                        reminders = it
                        if (it && !permission.allowed) permission.request()
                    },
                    modifier = Modifier.semantics { contentDescription = "Nhắc trước 15 phút" }
                )
            }
        }
        item {
            Button(
                onClick = {
                    submitted = true
                    if (title.isNotBlank() && (!reminders || (date != null && time != null))) {
                        save(
                            (task ?: Task(title = title.trim())).copy(
                                title = title.trim(), note = note.trim(), category = category,
                                date = date, time = time, priority = priority, remind = reminders
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), enabled = !busy
            ) { Text(if (task == null) "Thêm công việc" else "Lưu thay đổi") }
            TextButton(onClick = back, enabled = !busy) { Text("Hủy") }
        }
    }
    if (showDate) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = date?.atStartOfDay()?.toInstant(ZoneOffset.UTC)?.toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dateText = picker.selectedDateMillis?.let {
                            Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()
                        }
                        showDate = false
                    }, enabled = picker.selectedDateMillis != null
                ) { Text("Chọn ngày") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Hủy") } }
        ) { DatePicker(state = picker) }
    }
}
