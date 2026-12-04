package com.example.navigationoop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

// =====================================================
// PHẦN OOP: mô hình dữ liệu
// =====================================================

// Mỗi màn hình là một đối tượng Screen (sealed class: chỉ có các lớp con cố định)
sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Home : Screen("home")
    object Onboarding : Screen("onboarding/{index}") {
        fun createRoute(index: Int) = "onboarding/$index"
    }
}

// Loại hình minh họa của từng bước
enum class IllustrationType { CHECKLIST, CATEGORIES, REMINDER }

// Một trang onboarding là một đối tượng dữ liệu
data class OnboardingPage(
    val title: String,
    val description: String,
    val illustration: IllustrationType,
    val buttonText: String
)

// Nơi cung cấp danh sách trang (giống một repository đơn giản)
object OnboardingRepository {
    val pages: List<OnboardingPage> = listOf(
        OnboardingPage(
            title = "Mọi việc, gọn trong một chỗ",
            description = "Ghi lại bài tập, việc nhà, lịch hẹn. Không còn quên việc nào.",
            illustration = IllustrationType.CHECKLIST,
            buttonText = "Tiếp tục"
        ),
        OnboardingPage(
            title = "Chia theo Học tập và Cuộc sống",
            description = "Mỗi việc có nhóm riêng, nhìn là biết hôm nay cần lo gì.",
            illustration = IllustrationType.CATEGORIES,
            buttonText = "Tiếp tục"
        ),
        OnboardingPage(
            title = "Nhắc đúng lúc",
            description = "Bật thông báo để UTH Todo nhắc bạn trước hạn chót.",
            illustration = IllustrationType.REMINDER,
            buttonText = "Bắt đầu ngay"
        )
    )
}

// ---------- Màu sắc ----------
private val Primary = Color(0xFF3B5BDB)
private val PanelBg = Color(0xFFEEF1FB)
private val TextDark = Color(0xFF1B1F3B)
private val TextGray = Color(0xFF7A7F94)

// =====================================================
// Activity + Navigation
// =====================================================
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                TodoApp()
            }
        }
    }
}

@Composable
fun TodoApp() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Screen.Splash.route) {

        composable(Screen.Splash.route) {
            SplashScreen(onFinished = {
                nav.navigate(Screen.Onboarding.createRoute(0)) {
                    popUpTo(Screen.Splash.route) { inclusive = true }   // không quay lại Splash
                }
            })
        }

        composable(
            route = Screen.Onboarding.route,
            arguments = listOf(navArgument("index") { type = NavType.IntType })
        ) { entry ->
            val index = entry.arguments?.getInt("index") ?: 0
            OnboardingScreen(
                index = index,
                onNext = {
                    if (index < OnboardingRepository.pages.lastIndex) {
                        nav.navigate(Screen.Onboarding.createRoute(index + 1))
                    } else {
                        goHome(nav)
                    }
                },
                onSkip = { goHome(nav) }
            )
        }

        composable(Screen.Home.route) { HomeScreen() }
    }
}

// Vào Home và xóa toàn bộ onboarding khỏi back stack
private fun goHome(nav: NavController) {
    nav.navigate(Screen.Home.route) {
        popUpTo(nav.graph.id) { inclusive = true }
    }
}

// =====================================================
// Màn 1: Splash
// =====================================================
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(2000, easing = LinearEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Primary)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppLogo(size = 88.dp, onPrimary = true)
            Spacer(Modifier.height(16.dp))
            Text("UTH Todo", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Việc học, việc nhà – gọn gàng mỗi ngày",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LinearProgressIndicator(
                progress = { progress.value },
                modifier = Modifier
                    .width(110.dp)
                    .height(3.dp)
                    .clip(CircleShape),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.3f)
            )
            Spacer(Modifier.height(8.dp))
            Text("Phiên bản 2.1.0", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
        }
    }
}

// Logo: ô vuông bo góc với 2 dòng việc cần làm
@Composable
fun AppLogo(size: Dp, onPrimary: Boolean) {
    val bg = if (onPrimary) Color.White else Primary
    val fg = if (onPrimary) Primary else Color.White
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size / 4))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(size / 8)) {
            LogoRow(size, fg, checked = true)
            LogoRow(size, fg, checked = false)
        }
    }
}

@Composable
private fun LogoRow(size: Dp, color: Color, checked: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(size / 14)) {
        Box(
            modifier = Modifier
                .size(size / 5)
                .clip(CircleShape)
                .background(if (checked) color else Color.Transparent)
                .then(if (checked) Modifier else Modifier.background(color.copy(alpha = 0.25f))),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(size / 8))
            }
        }
        Box(
            Modifier
                .width(size / 3)
                .height(size / 11)
                .clip(CircleShape)
                .background(color)
        )
    }
}

// =====================================================
// Màn 2-4: Onboarding (dùng chung một Composable, đổi dữ liệu theo index)
// =====================================================
@Composable
fun OnboardingScreen(index: Int, onNext: () -> Unit, onSkip: () -> Unit) {
    val page = OnboardingRepository.pages[index]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Hàng đầu: logo + Bỏ qua
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppLogo(size = 28.dp, onPrimary = false)
            Spacer(Modifier.width(8.dp))
            Text("UTH ", fontWeight = FontWeight.Bold, color = TextDark, fontSize = 14.sp)
            Text("Todo", color = Primary, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            Text(
                "Bỏ qua",
                color = TextGray,
                fontSize = 12.sp,
                modifier = Modifier
                    .clickable { onSkip() }
                    .padding(8.dp)
            )
        }

        // Khung minh họa
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(PanelBg),
                contentAlignment = Alignment.Center
            ) {
                when (page.illustration) {
                    IllustrationType.CHECKLIST -> ChecklistIllustration()
                    IllustrationType.CATEGORIES -> CategoriesIllustration()
                    IllustrationType.REMINDER -> ReminderIllustration()
                }
            }
        }

        // Tiêu đề + mô tả
        Text(page.title, color = TextDark, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp)
        Spacer(Modifier.height(8.dp))
        Text(page.description, color = TextGray, fontSize = 13.sp, lineHeight = 18.sp)

        Spacer(Modifier.height(20.dp))
        DotsIndicator(total = OnboardingRepository.pages.size, current = index)
        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Primary)
        ) {
            Text(page.buttonText, fontWeight = FontWeight.Bold)
        }
    }
}

// Chấm tròn báo vị trí: chấm đang chọn kéo dài ra
@Composable
fun DotsIndicator(total: Int, current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { i ->
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(if (i == current) 22.dp else 6.dp)
                    .clip(CircleShape)
                    .background(if (i == current) Primary else Color(0xFFD5D9EA))
            )
        }
    }
}

// ---------- Hình minh họa 1: danh sách việc ----------
@Composable
fun ChecklistIllustration() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(true, false, false).forEach { done ->
            Row(
                modifier = Modifier
                    .width(170.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (done) Primary else Color(0xFFE3E6F3)),
                    contentAlignment = Alignment.Center
                ) {
                    if (done) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .height(6.dp)
                        .weight(1f)
                        .clip(CircleShape)
                        .background(Color(0xFFD5D9EA))
                )
            }
        }
    }
}

// ---------- Hình minh họa 2: nhóm Học tập / Cuộc sống ----------
@Composable
fun CategoriesIllustration() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TagCard(label = "Học tập", tagBg = Color(0xFFDDE4FF), tagFg = Primary)
        TagCard(label = "Cuộc sống", tagBg = Color(0xFFFFE8CF), tagFg = Color(0xFFC96A00))
    }
}

@Composable
private fun TagCard(label: String, tagBg: Color, tagFg: Color) {
    Column(
        modifier = Modifier
            .width(170.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White)
            .padding(12.dp)
    ) {
        Text(
            label,
            color = tagFg,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(tagBg)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth(0.8f)
                .height(6.dp)
                .clip(CircleShape)
                .background(Color(0xFFD5D9EA))
        )
    }
}

// ---------- Hình minh họa 3: chuông nhắc ----------
@Composable
fun ReminderIllustration() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Notifications, null, tint = Primary, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "Ôn bài Toán lúc 19:00",
            color = TextDark,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

// =====================================================
// Màn đích sau onboarding (tạm thời)
// =====================================================
@Composable
fun HomeScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Text("Chào mừng đến với UTH Todo!", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Primary)
    }
}
