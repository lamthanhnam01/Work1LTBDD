package com.example.thclass_learning42

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlin.random.Random

// ---------- Dữ liệu ----------
private const val ITEM_COUNT = 1_000_000

private val Quotes = listOf(
    "The only way to do great work is to love what you do.",
    "Stay hungry, stay foolish.",
    "Innovation distinguishes between a leader and a follower.",
    "Your time is limited, so don't waste it living someone else's life."
)

data class QuoteItem(val id: Int, val text: String)

// Sinh ngẫu nhiên 1.000.000 phần tử (seed cố định để hai màn hình dùng cùng dữ liệu)
private fun generateItems(): List<QuoteItem> {
    val random = Random(seed = 2026)
    return List(ITEM_COUNT) { index ->
        QuoteItem(id = index + 1, text = Quotes[random.nextInt(Quotes.size)])
    }
}

// ---------- Route ----------
private object Routes {
    const val CHOOSE = "choose"
    const val COLUMN = "column"
    const val LAZY = "lazy"
}

private val AppBlue = Color(0xFF2196F3)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.CHOOSE) {
        composable(Routes.CHOOSE) {
            ChooseListTypeScreen(
                onColumn = { nav.navigate(Routes.COLUMN) },
                onLazyColumn = { nav.navigate(Routes.LAZY) }
            )
        }
        composable(Routes.COLUMN) { ColumnScreen() }
        composable(Routes.LAZY) { LazyColumnScreen() }
    }
}

// =====================================================
// Khung chung: thanh tiêu đề xanh + nội dung
// =====================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlueScaffold(title: String, content: @Composable (PaddingValues) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppBlue,
                    titleContentColor = Color.White
                )
            )
        },
        content = content
    )
}

// =====================================================
// Màn 1: Choose List Type
// =====================================================
@Composable
fun ChooseListTypeScreen(onColumn: () -> Unit, onLazyColumn: () -> Unit) {
    BlueScaffold("Choose List Type") { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Button(
                onClick = onColumn,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
            ) {
                Text("Column (1,000,000 items)")
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onLazyColumn,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800))
            ) {
                Text("LazyColumn (1,000,000 items)")
            }
        }
    }
}

// =====================================================
// Màn 2: Column thường -> tạo cả 1.000.000 phần tử cùng lúc
// CẢNH BÁO: màn hình này sẽ đứng/treo hoặc làm app crash (hết bộ nhớ)
// =====================================================
@Composable
fun ColumnScreen() {
    val items = remember { generateItems() }
    BlueScaffold("Column") { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Column compose và đo kích thước TẤT CẢ 1.000.000 item ngay lập tức
            items.forEach { item ->
                ItemCard(item)
            }
        }
    }
}

// =====================================================
// Màn 3: LazyColumn -> chỉ tạo các item đang nhìn thấy
// =====================================================
@Composable
fun LazyColumnScreen() {
    val items = remember { generateItems() }
    BlueScaffold("LazyColumn") { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items = items, key = { it.id }) { item ->
                ItemCard(item)
            }
        }
    }
}

// =====================================================
// Một ô item dùng chung cho cả Column và LazyColumn
// =====================================================
@Composable
fun ItemCard(item: QuoteItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F2FC)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.id.toString(), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                Text(item.text, fontSize = 12.sp, color = Color.Gray)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
    }
}