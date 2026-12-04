package com.example.baitapthuchanh4

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch

// =====================================================
// PHẦN OOP: trạng thái màn hình đăng nhập
// =====================================================

// Thông tin người dùng lấy từ Firebase
data class UserInfo(val name: String, val email: String, val uid: String)

// Màn hình luôn ở đúng 1 trong 4 trạng thái
sealed class AuthState {
    object Idle : AuthState()                        // Màn 1: chưa đăng nhập
    object Loading : AuthState()                     // Đang xử lý
    data class Error(val message: String) : AuthState()   // Màn 2: lỗi (khung hồng)
    data class Success(val user: UserInfo) : AuthState()  // Màn 3: thành công (khung xanh)
}

private fun FirebaseUser.toUserInfo() = UserInfo(
    name = displayName ?: "(không có tên)",
    email = email ?: "(không có email)",
    uid = uid
)

// ---------- Màu sắc ----------
private val Blue = Color(0xFF2F80ED)
private val ErrorBg = Color(0xFFFFD6D6)
private val ErrorText = Color(0xFFC62828)
private val SuccessBg = Color(0xFFD6E8FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                LoginScreen()
            }
        }
    }
}

// =====================================================
// Màn hình đăng nhập Firebase Authentication (Google)
// =====================================================
@Composable
fun LoginScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { FirebaseAuth.getInstance() }

    // Nếu đã đăng nhập từ lần trước thì hiện luôn kết quả
    var state by remember {
        mutableStateOf<AuthState>(
            auth.currentUser?.let { AuthState.Success(it.toUserInfo()) } ?: AuthState.Idle
        )
    }

    fun signInWithGoogle() {
        scope.launch {
            state = AuthState.Loading
            try {
                // 1. Hiện hộp chọn tài khoản Google
                val option = GetSignInWithGoogleOption.Builder(
                    context.getString(R.string.default_web_client_id)
                ).build()
                val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val result = CredentialManager.create(context).getCredential(context, request)

                // 2. Đổi token của Google thành tài khoản Firebase
                val credential = result.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val firebaseCredential = GoogleAuthProvider.getCredential(googleToken, null)
                    auth.signInWithCredential(firebaseCredential).addOnCompleteListener { task ->
                        val user = task.result?.user
                        state = if (task.isSuccessful && user != null) {
                            AuthState.Success(user.toUserInfo())
                        } else {
                            AuthState.Error(task.exception?.message ?: "Đăng nhập Firebase thất bại")
                        }
                    }
                } else {
                    state = AuthState.Error("Loại thông tin đăng nhập không được hỗ trợ")
                }
            } catch (e: GetCredentialException) {
                state = AuthState.Error(e.message ?: "Bạn đã hủy hoặc không thể đăng nhập")
            } catch (e: Exception) {
                state = AuthState.Error(e.message ?: "Lỗi không xác định")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Button(
            onClick = { signInWithGoogle() },
            enabled = state !is AuthState.Loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Blue)
        ) {
            if (state is AuthState.Loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Sign in with Google", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(20.dp))

        when (val s = state) {
            is AuthState.Error -> ResultBox(background = ErrorBg) {
                Text("Sign-in error", color = ErrorText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                Text(s.message, color = ErrorText, fontSize = 12.sp, textAlign = TextAlign.Center)
            }

            is AuthState.Success -> {
                ResultBox(background = SuccessBg) {
                    Text("Sign-in success", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("Name: ${s.user.name}", fontSize = 13.sp)
                    Text("Email: ${s.user.email}", fontSize = 13.sp)
                    Text("UID: ${s.user.uid}", fontSize = 11.sp, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = {
                    auth.signOut()
                    state = AuthState.Idle
                }) {
                    Text("Sign out")
                }
            }

            else -> Unit   // Idle / Loading: không hiện khung kết quả
        }
    }
}

@Composable
private fun ResultBox(background: Color, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}