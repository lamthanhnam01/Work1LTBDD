package com.example.mindjar.features.auth.presentation

import android.util.Patterns
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindjar.core.firebase.FirebaseAccountState
import com.example.mindjar.ui.theme.*

private enum class AuthMode { Login, Register, Reset }

@Composable
internal fun AuthScreen(auth: FirebaseAccountState?, onClose: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(AuthMode.Login) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var feedback by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackIsError by rememberSaveable { mutableStateOf(false) }
    val busy = auth?.busy == true
    val title = when (mode) {
        AuthMode.Login -> "Đăng nhập"
        AuthMode.Register -> "Tạo tài khoản"
        AuthMode.Reset -> "Đặt lại mật khẩu"
    }

    fun changeMode(next: AuthMode) {
        mode = next
        password = ""
        feedback = null
    }

    fun showError(text: String) {
        feedback = text
        feedbackIsError = true
    }

    Column(
        Modifier.fillMaxSize().background(JarBackground).safeDrawingPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        IconButton(
            onClick = { if (mode == AuthMode.Login) onClose() else changeMode(AuthMode.Login) },
            enabled = !busy,
            modifier = Modifier.semantics { contentDescription = "Quay lại" }
        ) { Text("‹", color = JarInk, fontSize = 28.sp) }
        Text(title, color = JarInk, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        if (auth?.available != true) {
            Surface(color = Color.White, shape = MaterialTheme.shapes.large) {
                Text(
                    "Bản này chưa kết nối Firebase. Bạn vẫn có thể dùng MindJar ở chế độ khách.",
                    Modifier.padding(16.dp),
                    color = JarInk
                )
            }
            Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Tiếp tục làm khách") }
        } else {
            OutlinedTextField(
                email,
                onValueChange = { email = it.take(254) },
                label = { Text("Email") },
                enabled = !busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            if (mode != AuthMode.Reset) {
                OutlinedTextField(
                    password,
                    onValueChange = { password = it },
                    label = { Text("Mật khẩu") },
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            feedback?.let { Text(it, color = if (feedbackIsError) MaterialTheme.colorScheme.error else JarSageDark) }
            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                onClick = {
                    val address = email.trim()
                    when {
                        !Patterns.EMAIL_ADDRESS.matcher(address).matches() -> showError("Hãy nhập email hợp lệ.")
                        mode == AuthMode.Register && password.length < 6 -> showError("Mật khẩu cần ít nhất 6 ký tự.")
                        mode != AuthMode.Reset && password.isEmpty() -> showError("Hãy nhập mật khẩu.")
                        else -> {
                            feedback = null
                            if (mode == AuthMode.Reset) {
                                auth.resetPassword(address, ::showError) {
                                    feedback = "Hãy kiểm tra hộp thư để đặt lại mật khẩu."
                                    feedbackIsError = false
                                }
                            } else {
                                auth.authenticate(address, password, mode == AuthMode.Register, ::showError)
                            }
                        }
                    }
                }
            ) { Text(if (busy) "Đang xử lý…" else title) }
            when (mode) {
                AuthMode.Login -> {
                    TextButton(enabled = !busy, onClick = { changeMode(AuthMode.Reset) }) { Text("Quên mật khẩu") }
                    TextButton(enabled = !busy, onClick = { changeMode(AuthMode.Register) }) { Text("Tạo tài khoản") }
                }
                else -> TextButton(enabled = !busy, onClick = { changeMode(AuthMode.Login) }) { Text("Về đăng nhập") }
            }
        }
    }
}
