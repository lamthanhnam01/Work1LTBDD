package com.example.thclasse_learning4

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

// ---------- Hằng số ----------
private val ThBlue = Color(0xFF2196F3)
private val ThItemBlue = Color(0xFFBBDEFB)
private const val QUOTE = "The only way to do great work is to love what you do."

private object ThRoutes {
    const val ROOT = "root"
    const val LIST = "list"
    const val DETAIL = "detail"
}

// =====================================================
// NavHost: Root -> List -> Detail
// =====================================================
@Composable
fun ThucHanh1App() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = ThRoutes.ROOT) {
        composable(ThRoutes.ROOT) {
            RootScreen(onPush = { nav.navigate(ThRoutes.LIST) })
        }
        composable(ThRoutes.LIST) {
            LazyListScreen(
                onBack = { nav.popBackStack() },                 // List -> Root
                onItemClick = { nav.navigate(ThRoutes.DETAIL) }  // List -> Detail
            )
        }
        composable(ThRoutes.DETAIL) {
            QuoteDetailScreen(
                onBack = { nav.popBackStack() },                 // Detail -> List
                onBackToRoot = { backToRoot(nav) }               // Detail -> Root
            )
        }
    }
}

// Quay thẳng về Root, xóa các màn hình ở giữa khỏi back stack
private fun backToRoot(nav: NavController) {
    nav.popBackStack(ThRoutes.ROOT, inclusive = false)
}

// =====================================================
// Màn 1: Root
// =====================================================
@Composable
fun RootScreen(onPush: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(Color(0xFF3DDC84)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFD7F0FF))
            )
        }
        Spacer(Modifier.height(32.dp))
        Text("Navigation", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "is a framework that simplifies the implementation of navigation " +
                    "between different UI components (activities, fragments, or composables) in an app",
            textAlign = TextAlign.Center,
            fontSize = 13.sp,
            color = Color.Gray
        )
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onPush,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ThBlue)
        ) {
            Text("PUSH", fontWeight = FontWeight.Bold)
        }
    }
}

// =====================================================
// Màn 2: List (LazyColumn)
// =====================================================
@Composable
fun LazyListScreen(onBack: () -> Unit, onItemClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        TopBarWithBack(title = "LazyColumn", onBack = onBack)

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // LazyColumn chỉ tạo các item đang hiển thị, nên 1.000.000 item vẫn mượt
            items(count = 1_000_000) { index ->
                val number = index + 1
                val label = if (number == 1_000_000) "1.000.000" else "%02d".format(number)
                QuoteItem(text = "$label | $QUOTE", onClick = onItemClick)
            }
        }
    }
}

@Composable
fun QuoteItem(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ThItemBlue)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = text, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black)
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Xem chi tiết",
                tint = Color.White
            )
        }
    }
}

// =====================================================
// Màn 3: Detail
// =====================================================
@Composable
fun QuoteDetailScreen(onBack: () -> Unit, onBackToRoot: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        TopBarWithBack(title = "Detail", onBack = onBack)

        Text(
            text = "\"$QUOTE\"",
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF9AD0F5), ThBlue))
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "\"$QUOTE\"",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = 22.sp,
                    lineHeight = 30.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text("Steve Jobs", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                Text("http://quotes.thegrandpublogs.com/", fontSize = 8.sp)
            }
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onBackToRoot,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ThBlue)
        ) {
            Text("BACK TO ROOT", fontWeight = FontWeight.Bold)
        }
    }
}

// =====================================================
// Thanh tiêu đề có nút Back dùng chung cho List và Detail
// =====================================================
@Composable
fun TopBarWithBack(title: String, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ThBlue)
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White
            )
        }
        Text(title, color = ThBlue, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

// =====================================================
// MainActivity: điểm vào của app
// =====================================================
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                ThucHanh1App()
            }
        }
    }
}