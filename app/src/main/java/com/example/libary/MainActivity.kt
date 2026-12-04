package com.example.libary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavGraph.Companion.findStartDestination

// =====================================================
// PHẦN OOP: các lớp của hệ thống thư viện
// =====================================================

// Sách: biết ai đang mượn mình
class Book(val id: Int, val title: String) {
    var borrowedBy by mutableStateOf<Student?>(null)
    val isAvailable: Boolean get() = borrowedBy == null
}

// Sinh viên: giữ danh sách sách đang mượn
class Student(val id: Int, val name: String) {
    val borrowed = mutableStateListOf<Book>()
}

// Thư viện: quản lý toàn bộ sách, sinh viên và nghiệp vụ mượn/trả
class Library {
    val books = mutableStateListOf<Book>()
    val students = mutableStateListOf<Student>()
    var currentStudent by mutableStateOf<Student?>(null)

    init {
        // Dữ liệu mẫu
        (1..6).forEach { books.add(Book(it, "Sách %02d".format(it))) }
        listOf("Nguyen Van A", "Tran Thi B", "Le Van C").forEachIndexed { i, name ->
            students.add(Student(i + 1, name))
        }
        currentStudent = students.first()
        // Sinh viên đầu tiên mượn sẵn 2 cuốn cho giống hình mẫu
        borrow(students.first(), books[0])
        borrow(students.first(), books[1])
    }

    // Mượn sách: chỉ thành công khi sách còn trong thư viện
    fun borrow(student: Student, book: Book): Boolean {
        if (!book.isAvailable) return false
        book.borrowedBy = student
        student.borrowed.add(book)
        return true
    }

    // Trả sách
    fun giveBack(book: Book) {
        book.borrowedBy?.borrowed?.remove(book)
        book.borrowedBy = null
    }

    fun availableBooks(): List<Book> = books.filter { it.isAvailable }
}

// ---------- Màu sắc ----------
private val Blue = Color(0xFF2548B5)
private val Maroon = Color(0xFF9B1C3A)
private val GrayBox = Color(0xFFDDDDDD)

// ---------- Route cho thanh điều hướng dưới ----------
sealed class Tab(val route: String, val label: String, val icon: ImageVector) {
    object Manage : Tab("manage", "Quản lý", Icons.Filled.Home)
    object Books : Tab("books", "DS Sách", Icons.AutoMirrored.Filled.List)
    object Students : Tab("students", "Sinh viên", Icons.Filled.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                LibraryApp()
            }
        }
    }
}

// =====================================================
// Khung app: NavHost + Bottom Navigation
// =====================================================
@Composable
fun LibraryApp() {
    val library = remember { Library() }
    val nav = rememberNavController()
    val tabs = listOf(Tab.Manage, Tab.Books, Tab.Students)
    val currentRoute = nav.currentBackStackEntryAsState().value?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Blue,
                            selectedTextColor = Blue,
                            indicatorColor = Color.Transparent,
                            unselectedIconColor = Color.LightGray,
                            unselectedTextColor = Color.LightGray
                        )
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Tab.Manage.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(Tab.Manage.route) { ManageScreen(library) }
            composable(Tab.Books.route) { BookListScreen(library) }
            composable(Tab.Students.route) { StudentListScreen(library) }
        }
    }
}

// =====================================================
// Tab 1: Quản lý (mượn sách cho sinh viên đang chọn)
// =====================================================
@Composable
fun ManageScreen(library: Library) {
    var showStudentDialog by remember { mutableStateOf(false) }
    var showBookDialog by remember { mutableStateOf(false) }
    val student = library.currentStudent

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Text(
            "Hệ thống\nQuản lý Thư viện",
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 40.dp),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )

        Text("Sinh viên", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = student?.name ?: "(chưa chọn)",
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = { showStudentDialog = true },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                Text("Thay đổi", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("Danh sách sách", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        // Khung xám chứa sách đang mượn
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(GrayBox)
                .padding(10.dp)
        ) {
            if (student == null || student.borrowed.isEmpty()) {
                Text(
                    "Chưa mượn cuốn sách nào",
                    modifier = Modifier.align(Alignment.Center),
                    color = Color.Gray
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(student.borrowed.toList(), key = { it.id }) { book ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color.White)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Bỏ tick = trả sách
                            Checkbox(
                                checked = true,
                                onCheckedChange = { library.giveBack(book) },
                                colors = CheckboxDefaults.colors(checkedColor = Maroon)
                            )
                            Text(book.title, color = Color.DarkGray, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { showBookDialog = true },
            enabled = student != null,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(180.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Blue)
        ) {
            Text("Thêm", fontWeight = FontWeight.Bold)
        }
    }

    // Hộp thoại chọn sinh viên
    if (showStudentDialog) {
        AlertDialog(
            onDismissRequest = { showStudentDialog = false },
            title = { Text("Chọn sinh viên") },
            text = {
                Column {
                    library.students.forEach { s ->
                        Text(
                            s.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    library.currentStudent = s
                                    showStudentDialog = false
                                }
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStudentDialog = false }) { Text("Đóng") }
            }
        )
    }

    // Hộp thoại chọn sách để mượn (chỉ hiện sách còn trong thư viện)
    if (showBookDialog && student != null) {
        val available = library.availableBooks()
        AlertDialog(
            onDismissRequest = { showBookDialog = false },
            title = { Text("Chọn sách để mượn") },
            text = {
                if (available.isEmpty()) {
                    Text("Thư viện đã hết sách.")
                } else {
                    Column {
                        available.forEach { book ->
                            Text(
                                book.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        library.borrow(student, book)
                                        showBookDialog = false
                                    }
                                    .padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBookDialog = false }) { Text("Đóng") }
            }
        )
    }
}

// =====================================================
// Tab 2: Danh sách sách + thông tin trạng thái
// =====================================================
@Composable
fun BookListScreen(library: Library) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        ScreenTitle("Danh sách sách")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(library.books, key = { it.id }) { book ->
                InfoCard(
                    title = book.title,
                    subtitle = book.borrowedBy?.let { "Đang được mượn bởi: ${it.name}" } ?: "Còn trong thư viện",
                    subtitleColor = if (book.isAvailable) Color(0xFF2E7D32) else Maroon
                )
            }
        }
    }
}

// =====================================================
// Tab 3: Danh sách sinh viên + sách đã mượn
// =====================================================
@Composable
fun StudentListScreen(library: Library) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        ScreenTitle("Danh sách sinh viên")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(library.students, key = { it.id }) { s ->
                val detail = if (s.borrowed.isEmpty()) {
                    "Chưa mượn sách"
                } else {
                    "Đã mượn ${s.borrowed.size} cuốn: " + s.borrowed.joinToString { it.title }
                }
                InfoCard(title = s.name, subtitle = detail, subtitleColor = Color.DarkGray)
            }
        }
    }
}

@Composable
private fun ScreenTitle(text: String) {
    Text(
        text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        textAlign = TextAlign.Center,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp
    )
}

@Composable
private fun InfoCard(title: String, subtitle: String, subtitleColor: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GrayBox.copy(alpha = 0.5f))
            .padding(14.dp)
    ) {
        Text(title, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, color = subtitleColor, fontSize = 13.sp)
    }
}
