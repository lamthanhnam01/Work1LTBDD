package com.example.uicomponents

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage

// ---------- Màu sắc ----------
private val Blue = Color(0xFF2196F3)
private val ItemBlue = Color(0xFFBBDEFB)
private val ItemPink = Color(0xFFFFB3B3)

// ---------- Route ----------
object Routes {
    const val WELCOME = "welcome"
    const val LIST = "list"
    const val TEXT = "text"
    const val IMAGE = "image"
    const val TEXTFIELD = "textfield"
    const val PASSWORD = "password"
    const val COLUMN = "column"
    const val ROW = "row"
    const val EXPLORE = "explore"
}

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
    NavHost(navController = nav, startDestination = Routes.WELCOME) {
        composable(Routes.WELCOME) { WelcomeScreen { nav.navigate(Routes.LIST) } }
        composable(Routes.LIST) { ComponentsListScreen(nav) }
        composable(Routes.TEXT) { DetailScaffold("Text Detail", nav) { TextDetail() } }
        composable(Routes.IMAGE) { DetailScaffold("Images", nav) { ImageDetail() } }
        composable(Routes.TEXTFIELD) { DetailScaffold("TextField", nav) { TextFieldDetail() } }
        composable(Routes.PASSWORD) { DetailScaffold("PasswordField", nav) { PasswordDetail() } }
        composable(Routes.COLUMN) { DetailScaffold("Column Layout", nav) { ColumnDetail() } }
        composable(Routes.ROW) { DetailScaffold("Row Layout", nav) { RowDetail() } }
        composable(Routes.EXPLORE) { DetailScaffold("Tự tìm hiểu", nav) { ExploreDetail() } }
    }
}

// =====================================================
// Màn 1: I'm Ready
// =====================================================
@Composable
fun WelcomeScreen(onReady: () -> Unit) {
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
        Text("Jetpack Compose", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "Jetpack Compose is a modern UI toolkit for building native Android " +
                    "applications using a declarative programming approach.",
            textAlign = TextAlign.Center,
            fontSize = 13.sp,
            color = Color.Gray
        )
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onReady,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Blue)
        ) {
            Text("I'm ready", fontWeight = FontWeight.Bold)
        }
    }
}

// =====================================================
// Màn 2: UI Components List
// =====================================================
@Composable
fun ComponentsListScreen(nav: NavController) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "UI Components List",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                textAlign = TextAlign.Center,
                color = Blue,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
        }
        item { SectionTitle("Display") }
        item { ComponentItem("Text", "Displays text") { nav.navigate(Routes.TEXT) } }
        item { ComponentItem("Image", "Displays an image") { nav.navigate(Routes.IMAGE) } }

        item { SectionTitle("Input") }
        item { ComponentItem("TextField", "Input field for text") { nav.navigate(Routes.TEXTFIELD) } }
        item { ComponentItem("PasswordField", "Input field for passwords") { nav.navigate(Routes.PASSWORD) } }

        item { SectionTitle("Layout") }
        item { ComponentItem("Column", "Arranges elements vertically") { nav.navigate(Routes.COLUMN) } }
        item { ComponentItem("Row", "Arranges elements horizontally") { nav.navigate(Routes.ROW) } }
        item {
            ComponentItem(
                "Tự tìm hiểu",
                "Tìm ra tất cả các thành phần UI Cơ bản",
                color = ItemPink
            ) { nav.navigate(Routes.EXPLORE) }
        }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(title, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
}

@Composable
fun ComponentItem(
    title: String,
    description: String,
    color: Color = ItemBlue,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(color)
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(description, fontSize = 13.sp)
    }
}

// =====================================================
// Khung chung cho các màn chi tiết (TopBar + nút Back)
// =====================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScaffold(title: String, nav: NavController, content: @Composable () -> Unit) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, color = Blue, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Blue)
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) { content() }
    }
}

// =====================================================
// Màn 3: Text Detail
// =====================================================
@Composable
fun TextDetail() {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.CenterStart) {
        Text(
            text = buildAnnotatedString {
                append("The ")
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { append("quick ") }
                withStyle(SpanStyle(color = Color(0xFFCC7A00), fontSize = 32.sp)) { append("Brown") }
                append("\nfox ")
                withStyle(SpanStyle(letterSpacing = 6.sp)) { append("jumps ") }
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) { append("over") }
                append("\n")
                withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) { append("the ") }
                withStyle(SpanStyle(fontFamily = FontFamily.Cursive, fontStyle = FontStyle.Italic)) { append("lazy ") }
                append("dog.")
            },
            fontSize = 24.sp,
            lineHeight = 40.sp
        )
    }
}

// =====================================================
// Màn 4: Images
// =====================================================
@Composable
fun ImageDetail() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val url = "https://giaothongvantaitphcm.edu.vn/wp-content/uploads/2025/01/Logo-GTVT.png"

        // Ảnh 1: tải từ URL (Coil)
        AsyncImage(
            model = url,
            contentDescription = "Ảnh từ URL",
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop
        )
        Text(url, fontSize = 12.sp, textAlign = TextAlign.Center, textDecoration = TextDecoration.Underline)

        // Ảnh 2: ảnh trong app (res/drawable) -> thay bằng ảnh của bạn, ví dụ R.drawable.truong
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "Ảnh trong app",
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop
        )
        Text("In app", fontSize = 12.sp)
    }
}

// =====================================================
// Màn 5: TextField
// =====================================================
@Composable
fun TextFieldDetail() {
    var text by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Thông tin nhập") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (text.isEmpty()) "Tự động cập nhật dữ liệu theo textfield" else text,
            color = Color.Red,
            fontSize = 12.sp
        )
    }
}

// =====================================================
// PasswordField
// =====================================================
@Composable
fun PasswordDetail() {
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Nhập mật khẩu") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TextButton(onClick = { visible = !visible }) {
                    Text(if (visible) "Ẩn" else "Hiện")
                }
            }
        )
    }
}

// =====================================================
// Column Layout
// =====================================================
@Composable
fun ColumnDetail() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(4) {
            Box(
                Modifier
                    .fillMaxWidth(0.6f)
                    .height(60.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (it % 2 == 0) Color(0xFF9DBCF5) else Color(0xFF4D86E8))
            )
        }
    }
}

// =====================================================
// Màn 6: Row Layout
// =====================================================
@Composable
fun RowDetail() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(4) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF3F3F3))
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF9DBCF5)))
                Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF4D86E8)))
                Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF9DBCF5)))
            }
        }
    }
}

// =====================================================
// Tự tìm hiểu: các thành phần UI cơ bản khác
// =====================================================
@Composable
fun ExploreDetail() {
    var checked by remember { mutableStateOf(true) }
    var switched by remember { mutableStateOf(false) }
    var slider by remember { mutableFloatStateOf(0.4f) }
    var selected by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Button", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {}) { Text("Button") }
            OutlinedButton(onClick = {}) { Text("Outlined") }
            TextButton(onClick = {}) { Text("Text") }
        }

        Text("Checkbox", fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = { checked = it })
            Text(if (checked) "Đã chọn" else "Chưa chọn")
        }

        Text("Switch", fontWeight = FontWeight.Bold)
        Switch(checked = switched, onCheckedChange = { switched = it })

        Text("RadioButton", fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            listOf("A", "B", "C").forEachIndexed { index, label ->
                RadioButton(selected = selected == index, onClick = { selected = index })
                Text(label)
                Spacer(Modifier.width(8.dp))
            }
        }

        Text("Slider: ${(slider * 100).toInt()}%", fontWeight = FontWeight.Bold)
        Slider(value = slider, onValueChange = { slider = it })

        Text("Progress", fontWeight = FontWeight.Bold)
        LinearProgressIndicator(progress = { slider }, modifier = Modifier.fillMaxWidth())
        CircularProgressIndicator()

        Text("Card / Divider", fontWeight = FontWeight.Bold)
        Card(modifier = Modifier.fillMaxWidth()) {
            Text("Đây là một Card", modifier = Modifier.padding(16.dp))
        }
        HorizontalDivider()
    }
}