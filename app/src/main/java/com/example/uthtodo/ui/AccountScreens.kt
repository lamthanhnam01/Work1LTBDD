package com.example.uthtodo.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.uthtodo.data.Account
import com.example.uthtodo.data.AccentColor
import com.example.uthtodo.data.Appearance
import com.example.uthtodo.data.PreferencesState
import com.example.uthtodo.data.Task
import com.example.uthtodo.data.TextSize
import com.example.uthtodo.data.dueLabel
import com.example.uthtodo.data.taskOrder
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

internal data class NotificationPermission(val allowed: Boolean, val request: () -> Unit)

@Composable
internal fun rememberNotificationPermission(): NotificationPermission {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(canNotify(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = canNotify(context)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowed = canNotify(context) }
    return NotificationPermission(allowed) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else openNotificationSettings(context)
    }
}

private fun canNotify(context: Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled()

private fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= 26) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
    context.startActivity(intent)
}

@Composable
internal fun SettingsScreen(
    account: Account,
    preferences: PreferencesState,
    busy: Boolean,
    apiConnected: Boolean,
    apiBusy: Boolean,
    openProfile: () -> Unit,
    openLogin: () -> Unit,
    changeAppearance: (Appearance) -> Unit,
    changeAccentColor: (AccentColor) -> Unit,
    changeTextSize: (TextSize) -> Unit,
    seed: () -> Unit,
    connect: (String) -> Unit,
    disconnect: () -> Unit,
    refresh: () -> Unit
) {
    val permission = rememberNotificationPermission()
    var showConnection by remember { mutableStateOf(false) }
    ContentList {
        item {
            Surface(
                onClick = openProfile, color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Avatar(account)
                    Column {
                        Text("Hồ sơ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(account.email ?: "Chế độ khách", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (account.isGuest) item {
            Button(onClick = openLogin, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text("Đăng nhập")
            }
        }
        item {
            SettingsCard("Giao diện") {
                AppearanceSettings(preferences, !busy, changeAppearance, changeAccentColor, changeTextSize)
            }
        }
        item {
            SettingsCard("Nhắc nhở") {
                Text(
                    if (permission.allowed) "Thông báo hệ thống đang bật."
                    else "Bật thông báo để nhận lời nhắc trước hạn chót.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!permission.allowed) TextButton(onClick = permission.request) { Text("Cho phép thông báo") }
            }
        }
        item {
            SettingsCard("Dữ liệu thực hành") {
                Text("Nạp công việc và việc nhỏ mẫu để thử các luồng của ứng dụng.")
                OutlinedButton(onClick = seed, enabled = !busy) { Text("Nạp dữ liệu mẫu") }
            }
        }
        item {
            SettingsCard("API mock của lớp") {
                Text(
                    if (apiConnected) "Đã nhập token cho phiên này."
                    else "Nhập bearer token do giảng viên cung cấp để thử dữ liệu API.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (apiConnected) {
                    MockRefresh(apiBusy, refresh)
                    TextButton(onClick = disconnect) { Text("Ngắt kết nối") }
                }
                OutlinedButton(onClick = { showConnection = true }, enabled = !apiBusy) {
                    Text(if (apiConnected) "Đổi token" else "Kết nối API")
                }
            }
        }
    }
    if (showConnection) ApiTokenDialog({ showConnection = false }) {
        connect(it)
        showConnection = false
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun ApiTokenDialog(close: () -> Unit, connect: (String) -> Unit) {
    var token by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Kết nối API mock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ứng dụng gửi token và thay đổi của các việc nhập từ mock đến máy chủ thực hành. Dùng dữ liệu thử.")
                OutlinedTextField(
                    token, { token = it }, label = { Text("Bearer token") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = PasswordVisualTransformation()
                )
            }
        },
        confirmButton = { TextButton(onClick = { connect(token.trim()) }, enabled = token.isNotBlank()) { Text("Kết nối") } },
        dismissButton = { TextButton(onClick = close) { Text("Hủy") } }
    )
}

@Composable
internal fun NotificationScreen(tasks: List<Task>, open: (String) -> Unit) {
    val reminders = remember(tasks) {
        tasks.filter { !it.done && it.remind && it.date != null && it.time != null }.sortedWith(taskOrder)
    }
    val permission = rememberNotificationPermission()
    val context = LocalContext.current
    ContentList {
        if (!permission.allowed) item {
            StatusPanel(
                "Thông báo hệ thống đang tắt", "Bạn vẫn xem được các việc có nhắc nhở tại đây.",
                button = "Cho phép thông báo", onClick = permission.request, icon = Icons.Default.Notifications
            )
            TextButton(onClick = { openNotificationSettings(context) }) { Text("Mở cài đặt hệ thống") }
        }
        if (reminders.isEmpty()) item {
            StatusPanel(
                "Chưa có lời nhắc", "Chọn ngày, giờ và bật nhắc nhở khi tạo hoặc sửa một công việc.",
                icon = Icons.Default.Notifications
            )
        }
        if (reminders.isNotEmpty()) item { SectionTitle("Việc có nhắc nhở") }
        items(reminders, key = Task::id) { task ->
            val isOverdue = checkNotNull(task.date).atTime(task.time) < LocalDateTime.now()
            Surface(
                onClick = { open(task.id) }, shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(task.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (isOverdue) "Quá hạn · ${task.dueLabel()}" else "Hạn chót · ${task.dueLabel()}",
                        color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun ProfileScreen(
    account: Account,
    tasks: List<Task>,
    today: LocalDate,
    busy: Boolean,
    signOut: () -> Unit,
    dataAvailable: Boolean,
    openLogin: () -> Unit
) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    val done = tasks.count(Task::done)
    val rate = if (tasks.isEmpty()) 0 else (done * 100.0 / tasks.size).roundToInt()
    ContentList {
        item {
            Column(
                Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Avatar(account)
                Text(
                    if (account.isGuest) "Khách" else account.name, style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(account.email ?: "Dữ liệu lưu trên thiết bị", color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (account.google) Text("Đã liên kết tài khoản Google", color = MaterialTheme.colorScheme.primary)
            }
        }
        if (account.isGuest) item {
            Button(onClick = openLogin, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text("Đăng nhập")
            }
        }
        if (dataAvailable) {
            item {
                SettingsCard("Tổng quan") {
                    Text("$done việc đã xong · ${tasks.size - done} đang chờ · $rate% hoàn thành")
                }
            }
            item { WeekChart(tasks, today) }
        }
        item {
            OutlinedButton(onClick = { confirm = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (account.isGuest) "Thoát chế độ khách" else "Đăng xuất")
            }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(if (account.isGuest) "Thoát chế độ khách?" else "Đăng xuất?") },
        text = { Text("Công việc tiếp tục được lưu trên thiết bị cho lần mở sau.") },
        confirmButton = { Button(onClick = { confirm = false; signOut() }) { Text("Tiếp tục") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Hủy") } }
    )
}

@Composable
private fun WeekChart(tasks: List<Task>, today: LocalDate) {
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val dayLabels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
    val counts = remember(tasks, monday) {
        dayLabels.indices.map { day -> tasks.count { it.done && it.completedOn == monday.plusDays(day.toLong()) } }
    }
    val max = counts.maxOrNull()?.coerceAtLeast(1) ?: 1
    SettingsCard("Việc hoàn thành tuần này") {
        if (counts.all { it == 0 }) {
            Text("Chưa ghi nhận việc hoàn thành trong tuần.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(
            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            counts.forEachIndexed { index, count ->
                Column(
                    Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (count > 0) Text(count.toString(), style = MaterialTheme.typography.labelMedium)
                    Box(
                        Modifier.widthIn(max = 32.dp).fillMaxWidth().height((4 + 52f * count / max).dp)
                            .background(
                                if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(5.dp)
                            )
                    )
                    Text(dayLabels[index], style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
