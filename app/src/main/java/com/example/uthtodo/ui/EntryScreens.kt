package com.example.uthtodo.ui

import android.util.Patterns
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.uthtodo.TodoViewModel

@Composable
internal fun LaunchScreen(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BrandMark(Modifier.size(76.dp))
            Text("UTH Todo", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            CircularProgressIndicator(Modifier.size(26.dp))
        }
    }
}

private data class IntroPage(val title: String, val body: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val introduction = listOf(
    IntroPage("Mọi việc ở một chỗ", "Ghi lại bài tập, việc nhà và lịch hẹn để theo dõi mỗi ngày.", Icons.AutoMirrored.Filled.List),
    IntroPage("Chia nhóm công việc", "Lọc theo Học tập và Cuộc sống để dễ tìm việc cần làm.", Icons.Default.DateRange),
    IntroPage("Nhắc trước hạn", "Đặt hạn chót và bật nhắc nhở cho những việc quan trọng.", Icons.Default.Notifications)
)

@Composable
internal fun OnboardingScreen(modifier: Modifier, busy: Boolean, finish: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val info = introduction[page]
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        LazyColumn(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrandMark(Modifier.size(40.dp))
                    Text(
                        "UTH Todo", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = finish, enabled = !busy) { Text("Bỏ qua") }
                }
            }
            item {
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer) {
                    Box(Modifier.fillMaxWidth().heightIn(min = 164.dp), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = CircleShape, color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary
                        ) {
                            Icon(info.icon, null, Modifier.padding(22.dp).size(48.dp))
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(info.title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text(info.body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    introduction.indices.forEach { index ->
                        Surface(
                            modifier = Modifier.size(if (page == index) 22.dp else 8.dp, 8.dp),
                            shape = CircleShape,
                            color = if (page == index) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                            content = {}
                        )
                    }
                }
            }
            item {
                Button(
                    onClick = { if (page == introduction.lastIndex) finish() else page++ },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = !busy
                ) {
                    Text(if (page == introduction.lastIndex) "Bắt đầu ngay" else "Tiếp tục")
                }
                if (page > 0) TextButton(onClick = { page-- }, enabled = !busy) { Text("Quay lại") }
            }
        }
    }
}

@Composable
internal fun LoginScreen(
    modifier: Modifier,
    busy: Boolean,
    model: TodoViewModel,
    returnToGuest: (() -> Unit)? = null
) {
    val activity = LocalActivity.current
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showEmail by rememberSaveable { mutableStateOf(false) }
    var register by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reset by remember { mutableStateOf(false) }
    var setupMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val firebaseSetup = "Thêm google-services.json vào thư mục app, rồi đồng bộ Gradle và chạy lại ứng dụng."

    Box(modifier.fillMaxSize().padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
        LazyColumn(
            Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BrandMark(Modifier.size(66.dp))
                    Text(
                        if (returnToGuest == null) "Đăng nhập UTH Todo" else "UTH Todo",
                        style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold
                    )
                    if (!model.emailAvailable) Text(
                        "Firebase chưa được cấu hình trên bản cài này.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                OutlinedButton(
                    onClick = {
                        when {
                            !model.emailAvailable -> setupMessage = firebaseSetup
                            !model.googleAvailable -> setupMessage =
                                "Bật Google trong Firebase Authentication, thêm SHA-1 và tải lại google-services.json."
                            activity != null -> model.signInWithGoogle(activity)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), enabled = !busy
                ) { Text("Tiếp tục với Google") }
            }
            if (!showEmail) item {
                OutlinedButton(
                    onClick = {
                        if (model.emailAvailable) showEmail = true else setupMessage = firebaseSetup
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    enabled = !busy
                ) { Text("Đăng nhập bằng email") }
            }
            if (model.emailAvailable && showEmail) item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmailField(email, { email = it; error = null }, !busy)
                    OutlinedTextField(
                        value = password, onValueChange = { password = it; error = null },
                        label = { Text("Mật khẩu") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = PasswordVisualTransformation(), enabled = !busy
                    )
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(
                        onClick = {
                            error = when {
                                !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Nhập email hợp lệ."
                                password.isEmpty() -> "Nhập mật khẩu."
                                register && password.length < 6 -> "Mật khẩu cần ít nhất 6 ký tự."
                                else -> null
                            }
                            if (error == null) model.signIn(email.trim(), password, register)
                        },
                        modifier = Modifier.fillMaxWidth(), enabled = !busy
                    ) { Text(if (register) "Tạo tài khoản" else "Đăng nhập") }
                    TextButton(onClick = { register = !register; error = null }, enabled = !busy) {
                        Text(if (register) "Quay lại đăng nhập" else "Tạo tài khoản mới")
                    }
                    if (!register) TextButton(onClick = { reset = true }, enabled = !busy) {
                        Text("Quên mật khẩu?")
                    }
                }
            }
            item {
                HorizontalDivider()
                Button(
                    onClick = returnToGuest ?: model::useGuest,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    enabled = !busy
                ) {
                    Text(if (returnToGuest == null) "Dùng thử không cần tài khoản" else "Quay lại chế độ khách")
                }
                if (busy) CircularProgressIndicator(Modifier.padding(top = 12.dp).size(22.dp))
            }
        }
    }
    setupMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { setupMessage = null },
            title = { Text("Cần thiết lập Firebase") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { setupMessage = null }) { Text("Đóng") } }
        )
    }
    if (reset) ResetPasswordDialog(email, onClose = { reset = false }) {
        model.resetPassword(it)
        reset = false
    }
}

@Composable
private fun EmailField(email: String, onChange: (String) -> Unit, enabled: Boolean) {
    OutlinedTextField(
        value = email, onValueChange = onChange,
        label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), enabled = enabled
    )
}

@Composable
private fun ResetPasswordDialog(initial: String, onClose: () -> Unit, onSend: (String) -> Unit) {
    var email by rememberSaveable { mutableStateOf(initial) }
    val valid = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Đặt lại mật khẩu") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Firebase gửi đường dẫn đặt lại mật khẩu đến email đã đăng ký.")
                EmailField(email, { email = it }, true)
            }
        },
        confirmButton = { TextButton(onClick = { onSend(email.trim()) }, enabled = valid) { Text("Gửi email") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Hủy") } }
    )
}
