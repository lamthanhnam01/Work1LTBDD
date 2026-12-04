package com.example.e_learning5

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch
import java.util.Calendar

// =====================================================
// PHẦN OOP
// =====================================================

// ---------- Xác thực: gom mọi thao tác Firebase Auth vào một chỗ ----------
object AuthRepository {
    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    val currentUser: FirebaseUser? get() = auth.currentUser

    fun signInAnonymously(onResult: (Result<FirebaseUser>) -> Unit) {
        deliver(auth.signInAnonymously(), onResult)
    }

    fun signInWithGoogle(idToken: String, onResult: (Result<FirebaseUser>) -> Unit) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        deliver(auth.signInWithCredential(credential), onResult)
    }

    fun signOut() = auth.signOut()

    // Đổi kết quả của Firebase thành Result: thành công hoặc lỗi
    private fun deliver(
        task: com.google.android.gms.tasks.Task<AuthResult>,
        onResult: (Result<FirebaseUser>) -> Unit
    ) {
        task.addOnCompleteListener {
            val user = it.result?.user
            onResult(
                if (it.isSuccessful && user != null) Result.success(user)
                else Result.failure(it.exception ?: Exception("Đăng nhập thất bại"))
            )
        }
    }
}

// ---------- Dữ liệu công việc ----------
enum class Category(val label: String, val bg: Color, val fg: Color) {
    STUDY("Học tập", Color(0xFFDDE4FF), Color(0xFF3B5BDB)),
    LIFE("Cuộc sống", Color(0xFFFFE8CF), Color(0xFFC96A00))
}

class TodoItem(
    val id: Int,
    val title: String,
    val category: Category,
    val time: String,
    initialDone: Boolean
) {
    var done by mutableStateOf(initialDone)
}

class TodoState {
    val items = mutableStateListOf(
        TodoItem(1, "Tập thể dục 30 phút", Category.LIFE, "06:30", true),
        TodoItem(2, "Nộp bài tập Lập trình di động", Category.STUDY, "09:00", true),
        TodoItem(3, "Ôn chương 3 – Cấu trúc dữ liệu", Category.STUDY, "14:00", false),
        TodoItem(4, "Đi chợ mua đồ cho tuần", Category.LIFE, "17:30", false)
    )
    val total: Int get() = items.size
    val doneCount: Int get() = items.count { it.done }
    val progress: Float get() = if (total == 0) 0f else doneCount.toFloat() / total
    fun remaining(category: Category) = items.count { it.category == category && !it.done }
}

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Home : Screen("home")
    object Profile : Screen("profile")
}

// ---------- Màu sắc ----------
private val Blue = Color(0xFF3B5BDB)
private val TextDark = Color(0xFF1B1F3B)
private val TextGray = Color(0xFF7A7F94)
private val PageBg = Color(0xFFF6F7FB)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                UthTodoApp()
            }
        }
    }
}

// =====================================================
// Điều hướng: Login -> Home -> Profile
// =====================================================
@Composable
fun UthTodoApp() {
    val nav = rememberNavController()
    val todo = remember { TodoState() }
    // Đã đăng nhập từ lần trước thì vào thẳng trang chủ
    val start = if (AuthRepository.currentUser != null) Screen.Home.route else Screen.Login.route

    NavHost(navController = nav, startDestination = start) {
        composable(Screen.Login.route) {
            LoginScreen(onLoggedIn = {
                nav.navigate(Screen.Home.route) {
                    popUpTo(Screen.Login.route) { inclusive = true }
                }
            })
        }
        composable(Screen.Home.route) {
            HomeScreen(todo = todo, onOpenProfile = { nav.navigate(Screen.Profile.route) })
        }
        composable(Screen.Profile.route) {
            ProfileScreen(
                todo = todo,
                onBack = { nav.popBackStack() },
                onSignOut = {
                    AuthRepository.signOut()
                    nav.navigate(Screen.Login.route) {
                        popUpTo(nav.graph.id) { inclusive = true }
                    }
                }
            )
        }
    }
}

// =====================================================
// Màn 1: Đăng nhập
// =====================================================

// Hiện hộp chọn tài khoản Google và lấy ID token
suspend fun requestGoogleIdToken(context: Context): String {
    val option = GetSignInWithGoogleOption.Builder(
        context.getString(R.string.default_web_client_id)
    ).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    val credential = CredentialManager.create(context).getCredential(context, request).credential
    if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
        return GoogleIdTokenCredential.createFrom(credential.data).idToken
    }
    throw IllegalStateException("Loại thông tin đăng nhập không được hỗ trợ")
}

@Composable
fun LoginScreen(onLoggedIn: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }

    // Xử lý kết quả: lỗi -> thông báo lỗi; thành công -> thông báo thành công và vào trang chủ
    fun handle(result: Result<FirebaseUser>) {
        loading = false
        result
            .onSuccess {
                Toast.makeText(context, "Đăng nhập thành công!", Toast.LENGTH_SHORT).show()
                onLoggedIn()
            }
            .onFailure {
                Toast.makeText(
                    context,
                    "Đăng nhập thất bại: ${it.message ?: "lỗi không xác định"}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    fun signInGoogle() {
        loading = true
        scope.launch {
            try {
                val token = requestGoogleIdToken(context)
                AuthRepository.signInWithGoogle(token) { handle(it) }
            } catch (e: Exception) {
                handle(Result.failure(e))
            }
        }
    }

    fun signInGuest() {
        loading = true
        AuthRepository.signInAnonymously { handle(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp)
    ) {
        Spacer(Modifier.weight(1f))
        AppLogo(size = 60.dp)
        Spacer(Modifier.height(20.dp))
        Text(
            "Chào mừng đến với\nUTH Todo",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark,
            lineHeight = 30.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Đăng nhập để lưu công việc và đồng bộ trên mọi thiết bị của bạn.",
            fontSize = 13.sp,
            color = TextGray
        )
        Spacer(Modifier.weight(1.4f))

        OutlinedButton(
            onClick = { signInGoogle() },
            enabled = !loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Blue)
            } else {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEEEEEE)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("G", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4285F4))
                }
                Spacer(Modifier.width(10.dp))
                Text("Tiếp tục với Google", color = TextDark, fontWeight = FontWeight.Medium)
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("hoặc", modifier = Modifier.align(Alignment.CenterHorizontally), color = TextGray, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Text(
            "Dùng thử không cần tài khoản",
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clickable(enabled = !loading) { signInGuest() }
                .padding(8.dp),
            color = Blue,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(20.dp))
        Text(
            "Khi tiếp tục, bạn đồng ý với Điều khoản sử dụng và Chính sách quyền riêng tư của UTH Todo.",
            fontSize = 10.sp,
            color = TextGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun AppLogo(size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size / 4))
            .background(Blue),
        contentAlignment = Alignment.Center
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(size / 9)) {
            repeat(2) { row ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(size / 14)) {
                    Box(
                        Modifier
                            .size(size / 5)
                            .clip(CircleShape)
                            .background(if (row == 0) Color.White else Color.White.copy(alpha = 0.4f))
                    )
                    Box(
                        Modifier
                            .width(size / 3)
                            .height(size / 11)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }
        }
    }
}

// =====================================================
// Màn 2: Trang chủ
// =====================================================
private val WeekdayNames = listOf("Chủ nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")

private fun todayText(): String {
    val c = Calendar.getInstance()
    return "${WeekdayNames[c.get(Calendar.DAY_OF_WEEK) - 1]}, ${c.get(Calendar.DAY_OF_MONTH)} tháng ${c.get(Calendar.MONTH) + 1}"
}

private fun displayNameOf(user: FirebaseUser?): String =
    user?.displayName?.takeIf { it.isNotBlank() } ?: "Khách"

private fun initialsOf(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
    }
}

@Composable
fun Avatar(name: String, size: androidx.compose.ui.unit.Dp, fontSize: Int, onClick: (() -> Unit)? = null) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFFDDE4FF))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(initialsOf(name), color = Blue, fontWeight = FontWeight.Bold, fontSize = fontSize.sp)
    }
}

@Composable
fun HomeScreen(todo: TodoState, onOpenProfile: () -> Unit) {
    val user = AuthRepository.currentUser
    val name = displayNameOf(user)

    Scaffold(
        containerColor = PageBg,
        bottomBar = { BottomBar(onSettings = onOpenProfile) }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // Hàng đầu: avatar (bấm để vào thông tin cá nhân) + lời chào + chuông
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 12.dp)) {
                Avatar(name, size = 40.dp, fontSize = 13, onClick = onOpenProfile)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(todayText(), fontSize = 11.sp, color = TextGray)
                    Text("Chào $name!", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Notifications, null, tint = TextDark, modifier = Modifier.size(18.dp))
                }
            }

            // Thẻ tiến độ
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Blue)
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Tiến độ hôm nay", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("${todo.doneCount}/${todo.total} việc", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        when {
                            todo.total > 0 && todo.doneCount == todo.total -> "Tuyệt vời, hoàn thành hết rồi!"
                            todo.progress >= 0.5f -> "Đã hơn nửa chặng, cố lên!"
                            else -> "Bắt đầu thôi nào!"
                        },
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp
                    )
                }
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { todo.progress },
                        modifier = Modifier.size(56.dp),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.3f),
                        strokeWidth = 5.dp
                    )
                    Text("${(todo.progress * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Hai thẻ nhóm
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Category.values().forEach { cat ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(cat.bg)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(cat.label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextDark)
                        Text("${todo.remaining(cat)} việc còn lại", fontSize = 11.sp, color = TextGray)
                    }
                }
            }

            // Việc hôm nay
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Việc hôm nay", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextDark, modifier = Modifier.weight(1f))
                Text("Xem tất cả", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                todo.items.forEach { item -> TodoRow(item) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun TodoRow(item: TodoItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Bấm vòng tròn để đánh dấu xong/chưa xong
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (item.done) Blue else Color(0xFFE3E6F3))
                .clickable { item.done = !item.done },
            contentAlignment = Alignment.Center
        ) {
            if (item.done) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (item.done) TextGray else TextDark,
                textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.category.label,
                    color = item.category.fg,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(item.category.bg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(item.time, fontSize = 11.sp, color = TextGray)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextGray)
    }
}

// Thanh điều hướng dưới (chỉ "Trang chủ" và "Cài đặt" hoạt động trong bài này)
@Composable
fun BottomBar(onSettings: () -> Unit) {
    Surface(shadowElevation = 8.dp, color = Color.White) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomItem(Icons.Filled.Home, "Trang chủ", selected = true, modifier = Modifier.weight(1f)) {}
            BottomItem(Icons.AutoMirrored.Filled.List, "Danh sách", selected = false, modifier = Modifier.weight(1f)) {}
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                FloatingActionButton(
                    onClick = {},
                    containerColor = Blue,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Thêm việc")
                }
            }
            BottomItem(Icons.Filled.Notifications, "Thông báo", selected = false, modifier = Modifier.weight(1f)) {}
            BottomItem(Icons.Filled.Settings, "Cài đặt", selected = false, modifier = Modifier.weight(1f), onClick = onSettings)
        }
    }
}

@Composable
private fun BottomItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val color = if (selected) Blue else TextGray
    Column(
        modifier = modifier.clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, label, tint = color, modifier = Modifier.size(22.dp))
        Text(label, fontSize = 10.sp, color = color)
    }
}

// =====================================================
// Màn 3: Hồ sơ cá nhân
// =====================================================
@Composable
fun ProfileScreen(todo: TodoState, onBack: () -> Unit, onSignOut: () -> Unit) {
    val user = AuthRepository.currentUser
    val name = displayNameOf(user)
    val email = user?.email?.takeIf { it.isNotBlank() } ?: "(không có email)"
    val linkedGoogle = user?.providerData?.any { it.providerId == "google.com" } == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Thanh trên: Quay lại + tiêu đề
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .clickable { onBack() }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại", tint = Blue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Cài đặt", color = Blue, fontSize = 12.sp)
            }
            Text("Hồ sơ", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextDark)
        }

        Spacer(Modifier.height(20.dp))
        Avatar(name, size = 72.dp, fontSize = 22)
        Spacer(Modifier.height(10.dp))
        Text(name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextDark)
        Text(email, fontSize = 12.sp, color = TextGray)
        Spacer(Modifier.height(8.dp))
        Text(
            if (linkedGoogle) "✓ Đã liên kết tài khoản Google" else "Tài khoản khách (chưa liên kết)",
            fontSize = 10.sp,
            color = if (linkedGoogle) Color(0xFF2E7D32) else Color(0xFFC96A00),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (linkedGoogle) Color(0xFFE3F5E6) else Color(0xFFFFE8CF))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )

        // Ba ô thống kê, lấy từ danh sách việc ở trang chủ
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("${todo.doneCount}", "Việc đã xong", Modifier.weight(1f))
            StatCard("${todo.total - todo.doneCount}", "Đang chờ", Modifier.weight(1f))
            StatCard("${(todo.progress * 100).toInt()}%", "Hoàn thành", Modifier.weight(1f))
        }

        // Biểu đồ tuần này
        Spacer(Modifier.height(16.dp))
        WeekChart(todayDone = todo.doneCount)

        Spacer(Modifier.height(32.dp))
        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Đăng xuất", color = Color(0xFFD32F2F), fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(vertical = 14.dp, horizontal = 12.dp)
    ) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = TextDark)
        Text(label, fontSize = 10.sp, color = TextGray)
    }
}

@Composable
private fun WeekChart(todayDone: Int) {
    val labels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
    // Thứ trong tuần của hôm nay, T2 = 0 ... CN = 6
    val todayIndex = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7
    // Dữ liệu mẫu cho các ngày trước, hôm nay lấy số việc đã xong thật
    val sample = listOf(3, 2, 4, 1, 3, 2, 0)
    val values = sample.mapIndexed { i, v -> if (i == todayIndex) todayDone else if (i > todayIndex) 0 else v }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(14.dp)
    ) {
        Row {
            Text("Tuần này", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextDark, modifier = Modifier.weight(1f))
            Text("Việc xong mỗi ngày", fontSize = 10.sp, color = TextGray)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            labels.forEachIndexed { i, label ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(if (values[i] > 0) (values[i] * 16).dp else 3.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                when {
                                    values[i] == 0 -> Color(0xFFE3E6F3)
                                    i == todayIndex -> Blue
                                    else -> Color(0xFFB8C6F5)
                                }
                            )
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(label, fontSize = 9.sp, color = TextGray)
                }
            }
        }
    }
}