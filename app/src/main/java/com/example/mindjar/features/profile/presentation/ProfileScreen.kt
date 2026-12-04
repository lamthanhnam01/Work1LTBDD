package com.example.mindjar.features.profile.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.mindjar.core.common.dateLabel
import com.example.mindjar.core.data.LocalUserState
import com.example.mindjar.core.firebase.FirebaseAccount
import com.example.mindjar.features.emotion.domain.model.EmotionHistory
import com.example.mindjar.ui.theme.*

private enum class ProfileDialog { Edit, Appointments, Privacy, SignOut }
private enum class NotificationSetting { Daily, Booking }

@Composable
internal fun ProfileScreen(
    state: LocalUserState,
    history: EmotionHistory,
    account: FirebaseAccount?,
    onOpenAuth: () -> Unit,
    onFirebaseSignOut: () -> Unit,
    onOpenVip: () -> Unit,
    onOpenChat: (String) -> Unit
) {
    val profile = state.profile
    var dialog by rememberSaveable { mutableStateOf<ProfileDialog?>(null) }
    var draftName by rememberSaveable { mutableStateOf("") }
    var pendingSetting by rememberSaveable { mutableStateOf<NotificationSetting?>(null) }
    val context = LocalContext.current

    fun updateNotifications(setting: NotificationSetting, enabled: Boolean) {
        val currentProfile = state.profile
        if (!currentProfile.hasVip) return
        when (setting) {
            NotificationSetting.Daily -> {
                state.saveProfile(currentProfile.copy(dailyReminder = enabled))
            }
            NotificationSetting.Booking -> state.saveProfile(currentProfile.copy(bookingAlerts = enabled))
        }
    }

    val permissionRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            pendingSetting?.let { updateNotifications(it, enabled = true) }
        } else {
            Toast.makeText(context, "Bạn có thể cấp quyền thông báo trong cài đặt Android.", Toast.LENGTH_SHORT).show()
        }
        pendingSetting = null
    }

    fun toggleNotifications(setting: NotificationSetting, enabled: Boolean) {
        if (!state.profile.hasVip) return
        if (enabled && Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingSetting = setting
            permissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            updateNotifications(setting, enabled)
        }
    }

    fun openEdit() {
        draftName = profile.name
        dialog = ProfileDialog.Edit
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Cá nhân", color = JarInk, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Surface(color = Color.White, shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(49.dp).background(JarSageLight, CircleShape), contentAlignment = Alignment.Center) {
                    Text(if (profile.active) profile.name.take(1).uppercase() else "?", fontSize = 21.sp, color = JarSageDark)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (profile.active) profile.name else "Khách", color = JarInk, fontWeight = FontWeight.Bold)
                    Text(
                        if (profile.active) "Thành viên từ " + dateLabel(profile.joinedAt, "dd/MM/yyyy")
                        else "Mở hồ sơ trên thiết bị này",
                        color = JarMuted,
                        fontSize = 12.sp
                    )
                }
                TextButton(onClick = ::openEdit) { Text(if (profile.active) "Sửa" else "Bắt đầu") }
            }
        }
        if (account == null) {
            TextButton(onClick = onOpenAuth) { Text("Đăng nhập Firebase") }
        } else {
            Text(account.email ?: "Đã đăng nhập Firebase", color = JarMuted, fontSize = 12.sp)
        }
        if (profile.active) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileStat(history.streak(), "Ngày liên tiếp", JarYellow, Modifier.weight(1f))
                ProfileStat(history.byDay.values.sumOf { it.size }, "Viên bi đã lưu", JarTeal, Modifier.weight(1f))
                ProfileStat(state.appointments.size, "Lịch hẹn mẫu", JarPurple, Modifier.weight(1f))
            }
            Surface(color = Color.White, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Cảm xúc 7 ngày qua", color = JarInk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(Modifier.fillMaxWidth()) {
                        history.week.forEach { day ->
                            val emotion = history.byDay[day]?.firstOrNull()?.emotion
                            Column(
                                Modifier.weight(1f).semantics {
                                    contentDescription = dateLabel(day, "dd/MM") + (emotion?.let { " · " + it.label } ?: " · Chưa ghi nhận")
                                },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(Modifier.size(24.dp).background(emotion?.tint() ?: JarLine, CircleShape))
                                Text(dateLabel(day, "dd/MM"), color = JarMuted, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
            Surface(color = Color.White, shape = RoundedCornerShape(18.dp)) {
                Column {
                    ProfileLink(
                        if (profile.vipPlan > 0) "MindJar VIP · ${profile.vipPlan} tháng" else "Nâng cấp VIP",
                        "◆", JarPurple, onOpenVip
                    )
                    if (profile.hasVip) {
                        ProfileSwitch("Nhắc nhở hằng ngày", "Khoảng 20:00", "◷", JarPurple, profile.dailyReminder) {
                            toggleNotifications(NotificationSetting.Daily, it)
                        }
                        ProfileSwitch("Thông báo lịch hẹn", null, "◈", JarBlue, profile.bookingAlerts) {
                            toggleNotifications(NotificationSetting.Booking, it)
                        }
                    } else {
                        ProfileLink("Nhắc nhở hằng ngày · VIP", "🔒", JarPurple, onOpenVip)
                        ProfileLink("Thông báo lịch hẹn · VIP", "🔒", JarBlue, onOpenVip)
                    }
                    ProfileLink("Lịch hẹn của tôi", "▦", JarBlue) { dialog = ProfileDialog.Appointments }
                    ProfileLink("Quyền riêng tư & bảo mật", "◇", JarYellow) { dialog = ProfileDialog.Privacy }
                    ProfileLink("Đăng xuất", "↗", JarCoral) { dialog = ProfileDialog.SignOut }
                }
            }
        }
    }

    when (dialog) {
        ProfileDialog.Edit -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(if (profile.active) "Sửa hồ sơ" else "Mở hồ sơ") },
            text = {
                OutlinedTextField(
                    draftName,
                    onValueChange = { draftName = it.take(40) },
                    label = { Text("Tên hiển thị") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(enabled = draftName.isNotBlank(), onClick = {
                    state.saveProfile(profile.copy(name = draftName.trim(), active = true))
                    dialog = null
                }) { Text("Lưu hồ sơ") }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text("Hủy") } }
        )
        ProfileDialog.Appointments -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("Lịch hẹn của tôi") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.appointments.isEmpty()) Text("Chưa có lịch hẹn mẫu nào.")
                    state.appointments.forEach { appointment ->
                        Column {
                            Text(appointment.doctorName, fontWeight = FontWeight.SemiBold)
                            Text(dateLabel(appointment.scheduledAt, "dd/MM/yyyy · HH:mm") + " · " + appointment.method, fontSize = 12.sp)
                            if (appointment.method == "Chat 1:1") {
                                TextButton(onClick = {
                                    dialog = null
                                    onOpenChat(appointment.doctorName)
                                }) { Text("Nhắn tin") }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text("Đóng") } }
        )
        ProfileDialog.Privacy -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("Quyền riêng tư & bảo mật") },
            text = { Text("Nhật ký, tin nhắn mẫu và lịch hẹn của từng tài khoản được lưu trên thiết bị. Firebase quản lý đăng nhập và gửi thông báo đẩy.") },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text("Đóng") } }
        )
        ProfileDialog.SignOut -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("Đăng xuất khỏi hồ sơ trên máy?") },
            text = { Text("MindJar sẽ chuyển sang chế độ khách và tắt thông báo cho hồ sơ này.") },
            confirmButton = {
                TextButton(onClick = {
                    if (account != null) {
                        onFirebaseSignOut()
                    } else {
                        state.saveProfile(profile.copy(active = false))
                    }
                    dialog = null
                }) { Text("Đăng xuất") }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text("Hủy") } }
        )
        null -> Unit
    }
}

@Composable
private fun ProfileStat(value: Int, label: String, tint: Color, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(15.dp), color = Color.White) {
        Column(
            Modifier.padding(horizontal = 5.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value.toString(), color = JarInk, fontWeight = FontWeight.Bold, fontSize = 21.sp)
            Text(label, color = JarMuted, fontSize = 10.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(5.dp))
            Box(Modifier.width(14.dp).height(3.dp).background(tint, CircleShape))
        }
    }
}

@Composable
private fun ProfileLink(label: String, icon: String, tint: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileIcon(icon, tint)
        Text(label, Modifier.weight(1f).padding(horizontal = 10.dp), color = JarInk, fontSize = 13.sp)
        Text("›", color = JarMuted, fontSize = 19.sp)
    }
}

@Composable
private fun ProfileSwitch(
    label: String,
    subtitle: String?,
    icon: String,
    tint: Color,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth()
            .semantics { contentDescription = label }
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileIcon(icon, tint)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, color = JarInk, fontSize = 13.sp)
            if (subtitle != null) Text(subtitle, color = JarMuted, fontSize = 10.sp)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun ProfileIcon(icon: String, tint: Color) {
    Box(Modifier.size(28.dp).background(tint, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
        Text(icon, color = Color.White, fontSize = 15.sp)
    }
}
