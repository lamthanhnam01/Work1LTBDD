package com.example.smarttasks

// >>> GIỮ NGUYÊN dòng "package ..." gốc của project ở dòng 1, rồi dán toàn bộ phần dưới này từ dòng 2 <<<

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// =====================================================
// CẤU HÌNH — SỬA Ở ĐÂY
// =====================================================
private const val BASE_URL = "https://share.tryapps.store/mock/teach/tasks"

// Dán token trong phần "Doc API" của đề (giá trị của $MOCK_API_TOKEN). Để trống nếu API không cần.
private const val API_TOKEN = ""

// Dữ liệu mẫu của server mock có "hôm nay" là 20/10/2026. Khi dùng API thật, đổi thành ngày hiện tại.
private const val MOCK_TODAY = "2026-10-20"

// =====================================================
// 1) MODEL
// =====================================================
data class SubTask(val title: String, val done: Boolean)

data class TaskItem(
    val id: Int,
    val title: String,
    val note: String,
    val category: String,      // "study" hoặc "life"
    val date: String,          // yyyy-MM-dd
    val time: String,          // HH:mm
    val priority: String,      // "high" | "medium" | "low"
    val remind: Boolean,
    val done: Boolean,
    val subtasks: List<SubTask>
) {
    val isStudy: Boolean get() = category == "study"
    val categoryLabel: String get() = if (isStudy) "Học tập" else "Cuộc sống"
    val priorityLabel: String
        get() = when (priority) {
            "high" -> "Ưu tiên cao"
            "low" -> "Ưu tiên thấp"
            else -> "Ưu tiên vừa"
        }
    val subDone: Int get() = subtasks.count { it.done }
}

// =====================================================
// 2) API (HttpURLConnection + org.json, không cần thư viện ngoài)
// =====================================================
private fun JSONObject.toTask(): TaskItem {
    val subArray = optJSONArray("subtasks")
    val subs = buildList {
        if (subArray != null) {
            for (i in 0 until subArray.length()) {
                val s = subArray.optJSONObject(i) ?: continue
                add(SubTask(s.optString("title", s.optString("name", "")), s.optBoolean("done", false)))
            }
        }
    }
    return TaskItem(
        id = optInt("id"),
        title = optString("title"),
        note = optString("note"),
        category = optString("category", "study"),
        date = optString("date"),
        time = optString("time"),
        priority = optString("priority", "medium"),
        remind = optBoolean("remind"),
        done = optBoolean("done"),
        subtasks = subs
    )
}

private fun List<SubTask>.toJsonArray(): JSONArray {
    val arr = JSONArray()
    forEach { arr.put(JSONObject().put("title", it.title).put("done", it.done)) }
    return arr
}

object TaskApi {

    // Gửi 1 request, trả về nội dung phản hồi. Mã khác 2xx sẽ ném lỗi.
    private fun request(method: String, path: String = "", body: JSONObject? = null): String {
        val conn = URL(BASE_URL + path).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Accept", "application/json")
            if (API_TOKEN.isNotBlank()) conn.setRequestProperty("Authorization", "Bearer $API_TOKEN")
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IOException("Lỗi máy chủ (HTTP $code)")
            return text
        } finally {
            conn.disconnect()
        }
    }

    // GET /tasks
    suspend fun getTasks(): List<TaskItem> = withContext(Dispatchers.IO) {
        val arr = JSONArray(request("GET"))
        List(arr.length()) { arr.getJSONObject(it).toTask() }
    }

    // GET /tasks/{id}
    suspend fun getTask(id: Int): TaskItem = withContext(Dispatchers.IO) {
        JSONObject(request("GET", "/$id")).toTask()
    }

    // POST /tasks
    suspend fun createTask(title: String, category: String, date: String, time: String, priority: String, note: String): TaskItem = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("title", title)
            put("category", category)
            put("date", date)
            put("time", time)
            put("priority", priority)
            put("note", note)
            put("remind", false)
            put("done", false)
            put("subtasks", JSONArray())
        }
        JSONObject(request("POST", "", body)).toTask()
    }

    // PATCH /tasks/{id}
    suspend fun patchTask(id: Int, body: JSONObject) {
        withContext(Dispatchers.IO) { request("PATCH", "/$id", body) }
    }

    // DELETE /tasks/{id}
    suspend fun deleteTask(id: Int) {
        withContext(Dispatchers.IO) { request("DELETE", "/$id") }
    }
}

// =====================================================
// 3) VIEWMODEL: giữ dữ liệu, gọi API, báo trạng thái cho giao diện
// =====================================================
sealed class LoadState {
    object Loading : LoadState()
    object Success : LoadState()
    data class Error(val message: String) : LoadState()
}

class TaskViewModel : ViewModel() {
    val tasks = mutableStateListOf<TaskItem>()
    var loadState by mutableStateOf<LoadState>(LoadState.Loading)
        private set
    var message by mutableStateOf<String?>(null)   // thông báo lỗi ngắn khi PATCH/DELETE thất bại
        private set

    init {
        loadTasks()
    }

    fun consumeMessage() {
        message = null
    }

    fun taskById(id: Int): TaskItem? = tasks.firstOrNull { it.id == id }

    // --- Luồng Trang chủ / Danh sách: GET /tasks ---
    fun loadTasks() {
        viewModelScope.launch {
            loadState = LoadState.Loading
            try {
                val list = TaskApi.getTasks()
                tasks.clear()
                tasks.addAll(list)
                loadState = LoadState.Success
            } catch (e: Exception) {
                loadState = LoadState.Error(e.message ?: "Không tải được danh sách")
            }
        }
    }

    // --- Luồng Thêm mới: POST /tasks ---
    fun addTask(title: String, category: String = "study", priority: String = "medium", note: String = "", onCreated: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                val newTask = TaskApi.createTask(
                    title = title,
                    category = category,
                    date = MOCK_TODAY,
                    time = "12:00",
                    priority = priority,
                    note = note
                )
                tasks.add(0, newTask)
                onCreated()
            } catch (e: Exception) {
                message = "Không thêm được việc: ${e.message}"
            }
        }
    }

    // --- Luồng Chi tiết: GET /tasks/{id} ---
    // Server mock trả về một mẫu cố định. Chỉ dùng kết quả khi đúng id đã hỏi, ngược lại giữ dữ liệu từ danh sách.
    fun refreshDetail(id: Int) {
        viewModelScope.launch {
            try {
                val remote = TaskApi.getTask(id)
                if (remote.id == id) replace(remote)
            } catch (e: Exception) {
                // Giữ nguyên dữ liệu đã có
            }
        }
    }

    private fun replace(task: TaskItem) {
        val index = tasks.indexOfFirst { it.id == task.id }
        if (index >= 0) tasks[index] = task
    }

    // Cập nhật giao diện ngay (optimistic), rồi gọi PATCH. Lỗi thì hoàn lại và báo.
    private fun update(id: Int, change: (TaskItem) -> TaskItem, body: (TaskItem) -> JSONObject) {
        val old = taskById(id) ?: return
        val updated = change(old)
        replace(updated)
        viewModelScope.launch {
            try {
                TaskApi.patchTask(id, body(updated))
            } catch (e: Exception) {
                replace(old)
                message = "Không cập nhật được: ${e.message}"
            }
        }
    }

    fun toggleDone(id: Int) =
        update(id, { it.copy(done = !it.done) }) { JSONObject().put("done", it.done) }

    private fun updateSubtasks(id: Int, transform: (List<SubTask>) -> List<SubTask>) =
        update(id, { it.copy(subtasks = transform(it.subtasks)) }) {
            JSONObject().put("subtasks", it.subtasks.toJsonArray())
        }

    fun toggleSubtask(id: Int, index: Int) = updateSubtasks(id) { list ->
        list.mapIndexed { i, s -> if (i == index) s.copy(done = !s.done) else s }
    }

    fun addSubtask(id: Int, title: String) = updateSubtasks(id) { it + SubTask(title, false) }

    fun renameSubtask(id: Int, index: Int, title: String) = updateSubtasks(id) { list ->
        list.mapIndexed { i, s -> if (i == index) s.copy(title = title) else s }
    }

    fun removeSubtask(id: Int, index: Int) = updateSubtasks(id) { list ->
        list.filterIndexed { i, _ -> i != index }
    }

    // DELETE /tasks/{id}
    fun deleteTask(id: Int, onDeleted: () -> Unit) {
        viewModelScope.launch {
            try {
                TaskApi.deleteTask(id)
                tasks.removeAll { it.id == id }
                onDeleted()
            } catch (e: Exception) {
                message = "Không xóa được: ${e.message}"
            }
        }
    }
}

// =====================================================
// 4) TIỆN ÍCH NGÀY GIỜ
// =====================================================
private fun parseDate(text: String) =
    try { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(text) } catch (e: Exception) { null }

private fun dayDiff(date: String): Int? {
    val d = parseDate(date) ?: return null
    val t = parseDate(MOCK_TODAY) ?: return null
    return ((d.time - t.time) / 86_400_000L).toInt()
}

// "Hôm nay, 14:00" / "Ngày mai, 21:00" / "Tuần này, 20:00"
fun dueLabel(date: String, time: String): String {
    val day = when (val diff = dayDiff(date)) {
        null -> date
        0 -> "Hôm nay"
        1 -> "Ngày mai"
        in 2..7 -> "Tuần này"
        else -> date
    }
    return "$day, $time"
}

private val Weekdays = listOf("Chủ nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")

private fun todayText(): String {
    val c = Calendar.getInstance()
    parseDate(MOCK_TODAY)?.let { c.time = it }
    return "${Weekdays[c.get(Calendar.DAY_OF_WEEK) - 1]}, ${c.get(Calendar.DAY_OF_MONTH)} tháng ${c.get(Calendar.MONTH) + 1}"
}

// ---------- Màu sắc ----------
private val Blue = Color(0xFF3B5BDB)
private val TextDark = Color(0xFF1B1F3B)
private val TextGray = Color(0xFF7A7F94)
private val PageBg = Color(0xFFF6F7FB)
private val RedDanger = Color(0xFFD32F2F)

// =====================================================
// 5) ACTIVITY + ĐIỀU HƯỚNG: Trang chủ <-> Danh sách -> Chi tiết
// =====================================================
class MainActivity : ComponentActivity() {
    private val vm: TaskViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                SmartTasksApp(vm)
            }
        }
    }
}

@Composable
fun SmartTasksApp(vm: TaskViewModel) {
    val context = LocalContext.current
    val nav = rememberNavController()

    // Lỗi khi cập nhật/xóa hiện bằng Toast
    LaunchedEffect(vm.message) {
        vm.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            vm.consumeMessage()
        }
    }

    // Chuyển giữa 2 tab Trang chủ / Danh sách
    val goTab: (String) -> Unit = { route ->
        nav.navigate(route) {
            popUpTo("home") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                vm = vm,
                onOpenTask = { nav.navigate("detail/$it") },
                onSeeAll = { goTab("list") }
            )
        }
        composable("list") {
            ListScreen(
                vm = vm,
                onOpenTask = { nav.navigate("detail/$it") },
                onHome = { goTab("home") }
            )
        }
        composable(
            route = "detail/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { entry ->
            DetailScreen(
                vm = vm,
                id = entry.arguments?.getInt("id") ?: 0,
                onBack = { nav.popBackStack() }
            )
        }
    }
}

// =====================================================
// 6) THÀNH PHẦN DÙNG CHUNG
// =====================================================
@Composable
fun CenterLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Blue)
    }
}

@Composable
fun ErrorView(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Không tải được dữ liệu", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextDark)
        Spacer(Modifier.height(6.dp))
        Text(message, fontSize = 12.sp, color = TextGray, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = Blue)) {
            Text("Thử lại")
        }
    }
}

@Composable
fun TickCircle(done: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (done) Blue else Color(0xFFE3E6F3))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (done) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
    }
}

@Composable
fun CategoryChip(task: TaskItem) {
    val bg = if (task.isStudy) Color(0xFFDDE4FF) else Color(0xFFFFE8CF)
    val fg = if (task.isStudy) Blue else Color(0xFFC96A00)
    Text(
        task.categoryLabel,
        color = fg,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

// Một dòng công việc, dùng cho cả Trang chủ và Danh sách
@Composable
fun TaskRow(
    task: TaskItem,
    subtitle: String,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TickCircle(done = task.done, onClick = onToggle)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                task.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (task.done) TextGray else TextDark,
                textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryChip(task)
                Spacer(Modifier.width(8.dp))
                Text(subtitle, fontSize = 11.sp, color = TextGray)
            }
        }
        if (task.priority == "high" && !task.done) {
            Text(
                "Gấp",
                color = RedDanger,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFFFE3E3))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextGray)
    }
}

// Thanh điều hướng dưới (Trang chủ, Danh sách hoạt động; Thông báo, Cài đặt chỉ để giống thiết kế)
@Composable
fun AppBottomBar(selected: String, onHome: () -> Unit, onList: () -> Unit, onAddTask: () -> Unit = {}) {
    Surface(shadowElevation = 8.dp, color = Color.White) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomItem(Icons.Filled.Home, "Trang chủ", selected == "home", Modifier.weight(1f), onHome)
            BottomItem(Icons.AutoMirrored.Filled.List, "Danh sách", selected == "list", Modifier.weight(1f), onList)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                FloatingActionButton(
                    onClick = onAddTask,
                    containerColor = Blue,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Thêm việc")
                }
            }
            BottomItem(Icons.Filled.Notifications, "Thông báo", false, Modifier.weight(1f)) {}
            BottomItem(Icons.Filled.Settings, "Cài đặt", false, Modifier.weight(1f)) {}
        }
    }
}

@Composable
private fun BottomItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val color = if (selected) Blue else TextGray
    Column(modifier = modifier.clickable { onClick() }, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, label, tint = color, modifier = Modifier.size(22.dp))
        Text(label, fontSize = 10.sp, color = color)
    }
}

// =====================================================
// 7) FLOW TRANG CHỦ & THÊM MỚI
// =====================================================
@Composable
fun CreateTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, category: String, priority: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("study") }
    var priority by remember { mutableStateOf("medium") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm công việc mới", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tên công việc") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Danh mục:", fontSize = 12.sp, color = TextGray)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("study" to "Học tập", "life" to "Cuộc sống").forEach { (key, label) ->
                        FilterChip(
                            selected = category == key,
                            onClick = { category = key },
                            label = { Text(label) }
                        )
                    }
                }
                Text("Mức độ ưu tiên:", fontSize = 12.sp, color = TextGray)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("high" to "Cao", "medium" to "Vừa", "low" to "Thấp").forEach { (key, label) ->
                        FilterChip(
                            selected = priority == key,
                            onClick = { priority = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title.trim(), category, priority) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) { Text("Thêm mới") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}

@Composable
fun HomeScreen(vm: TaskViewModel, onOpenTask: (Int) -> Unit, onSeeAll: () -> Unit) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = PageBg,
        bottomBar = { AppBottomBar(selected = "home", onHome = {}, onList = onSeeAll, onAddTask = { showCreateDialog = true }) }
    ) { inner ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(inner)
        ) {
            when (val state = vm.loadState) {
                is LoadState.Loading -> CenterLoading()
                is LoadState.Error -> ErrorView(state.message, onRetry = { vm.loadTasks() })
                is LoadState.Success -> HomeContent(vm, onOpenTask, onSeeAll)
            }
        }
    }

    if (showCreateDialog) {
        CreateTaskDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, category, priority ->
                vm.addTask(title, category = category, priority = priority)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun HomeContent(vm: TaskViewModel, onOpenTask: (Int) -> Unit, onSeeAll: () -> Unit) {
    // Việc của "hôm nay", xếp theo giờ
    val today = vm.tasks.filter { it.date == MOCK_TODAY }.sortedBy { it.time }
    val doneCount = today.count { it.done }
    val total = today.size
    val progress = if (total == 0) 0f else doneCount.toFloat() / total

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        // Lời chào
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 12.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFDDE4FF)),
                contentAlignment = Alignment.Center
            ) {
                Text("K", color = Blue, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(todayText(), fontSize = 11.sp, color = TextGray)
                Text("Chào bạn!", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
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
                Text("$doneCount/$total việc", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    when {
                        total == 0 -> "Hôm nay chưa có việc nào"
                        doneCount == total -> "Tuyệt vời, hoàn thành hết rồi!"
                        progress >= 0.5f -> "Đã hơn nửa chặng, cố lên!"
                        else -> "Bắt đầu thôi nào!"
                    },
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp
                )
            }
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(56.dp),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.3f),
                    strokeWidth = 5.dp
                )
                Text("${(progress * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Hai thẻ nhóm: số việc còn lại của hôm nay
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("study" to "Học tập", "life" to "Cuộc sống").forEach { (key, label) ->
                val remaining = today.count { it.category == key && !it.done }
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
                            .background(if (key == "study") Color(0xFFDDE4FF) else Color(0xFFFFE8CF))
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextDark)
                    Text("$remaining việc còn lại", fontSize = 11.sp, color = TextGray)
                }
            }
        }

        // Việc hôm nay
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Việc hôm nay", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextDark, modifier = Modifier.weight(1f))
            Text(
                "Xem tất cả",
                color = Blue,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clickable { onSeeAll() }
                    .padding(4.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        if (today.isEmpty()) {
            Text("Không có việc nào cho hôm nay.", color = TextGray, fontSize = 13.sp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            today.forEach { task ->
                TaskRow(
                    task = task,
                    subtitle = task.time,
                    onToggle = { vm.toggleDone(task.id) },
                    onClick = { onOpenTask(task.id) }
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

// =====================================================
// 8) FLOW DANH SÁCH (tìm kiếm + lọc + CẦN LÀM / ĐÃ XONG)
// =====================================================
@Composable
fun ListScreen(vm: TaskViewModel, onOpenTask: (Int) -> Unit, onHome: () -> Unit) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = PageBg,
        bottomBar = { AppBottomBar(selected = "list", onHome = onHome, onList = {}, onAddTask = { showCreateDialog = true }) }
    ) { inner ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(inner)
        ) {
            when (val state = vm.loadState) {
                is LoadState.Loading -> CenterLoading()
                is LoadState.Error -> ErrorView(state.message, onRetry = { vm.loadTasks() })
                is LoadState.Success -> ListContent(vm, onOpenTask)
            }
        }
    }

    if (showCreateDialog) {
        CreateTaskDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, category, priority ->
                vm.addTask(title, category = category, priority = priority)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun ListContent(vm: TaskViewModel, onOpenTask: (Int) -> Unit) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }   // all | study | life

    val visible = vm.tasks
        .filter { filter == "all" || it.category == filter }
        .filter { it.title.contains(query.trim(), ignoreCase = true) }
        .sortedWith(compareBy({ it.date }, { it.time }))
    val todo = visible.filter { !it.done }
    val finished = visible.filter { it.done }
    val remainingAll = vm.tasks.count { !it.done }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)) {
            Text("Danh sách", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextDark, modifier = Modifier.weight(1f))
            Text("$remainingAll việc chưa xong", fontSize = 11.sp, color = TextGray)
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Tìm công việc", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Filled.Search, null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color(0xFFEDEEF4),
                focusedContainerColor = Color(0xFFEDEEF4),
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = Blue
            )
        )

        // Chip lọc
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("all" to "Tất cả", "study" to "Học tập", "life" to "Cuộc sống").forEach { (key, label) ->
                val selected = filter == key
                Text(
                    label,
                    color = if (selected) Color.White else TextDark,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) Color(0xFF16181F) else Color.White)
                        .clickable { filter = key }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            if (visible.isEmpty()) {
                item {
                    Text(
                        "Không có công việc nào.",
                        color = TextGray,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
            }
            if (todo.isNotEmpty()) {
                item { SectionLabel("CẦN LÀM") }
                items(todo, key = { it.id }) { task ->
                    TaskRow(task, dueLabel(task.date, task.time), { vm.toggleDone(task.id) }, { onOpenTask(task.id) })
                }
            }
            if (finished.isNotEmpty()) {
                item { SectionLabel("ĐÃ XONG") }
                items(finished, key = { it.id }) { task ->
                    TaskRow(task, dueLabel(task.date, task.time), { vm.toggleDone(task.id) }, { onOpenTask(task.id) })
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = TextGray,
        modifier = Modifier.padding(top = 8.dp)
    )
}

// =====================================================
// 9) FLOW CHI TIẾT
// =====================================================
@Composable
fun DetailScreen(vm: TaskViewModel, id: Int, onBack: () -> Unit) {
    // Mở màn hình là gọi GET /tasks/{id}
    LaunchedEffect(id) { vm.refreshDetail(id) }

    val task = vm.taskById(id)
    var showAdd by remember { mutableStateOf(false) }
    var renameIndex by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Thanh trên: Trang chủ (quay lại) + Sửa
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .clickable { onBack() }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại", tint = Blue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Trang chủ", color = Blue, fontSize = 14.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("Sửa", color = Blue, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        }

        if (task == null) {
            Spacer(Modifier.height(40.dp))
            Text("Không tìm thấy công việc này.", color = TextGray, modifier = Modifier.align(Alignment.CenterHorizontally))
            return@Column
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CategoryChip(task)
            Text(
                task.priorityLabel,
                color = TextGray,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFEDEEF4))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(task.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextDark, lineHeight = 30.sp)

        // Hạn chót + Nhắc nhở
        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(PageBg)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            InfoRow(Icons.Filled.DateRange, "Hạn chót", dueLabel(task.date, task.time))
            InfoRow(Icons.Filled.Notifications, "Nhắc nhở", if (task.remind) "Trước 15 phút" else "Tắt")
        }

        // Ghi chú
        Spacer(Modifier.height(16.dp))
        Text("Ghi chú", fontSize = 12.sp, color = TextGray, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Text(
            task.note.ifBlank { "Chưa có ghi chú." },
            fontSize = 13.sp,
            color = TextDark,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(PageBg)
                .padding(14.dp)
        )

        // Việc nhỏ
        Spacer(Modifier.height(16.dp))
        Row {
            Text("Việc nhỏ", fontSize = 12.sp, color = TextGray, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text("${task.subDone}/${task.subtasks.size}", fontSize = 12.sp, color = TextGray)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { if (task.subtasks.isEmpty()) 0f else task.subDone.toFloat() / task.subtasks.size },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape),
            color = Blue,
            trackColor = Color(0xFFE3E6F3)
        )
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(PageBg)
        ) {
            task.subtasks.forEachIndexed { index, sub ->
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TickCircle(done = sub.done, onClick = { vm.toggleSubtask(id, index) })
                    Spacer(Modifier.width(12.dp))
                    Text(
                        sub.title,
                        modifier = Modifier.weight(1f),
                        fontSize = 13.sp,
                        color = if (sub.done) TextGray else TextDark,
                        textDecoration = if (sub.done) TextDecoration.LineThrough else TextDecoration.None
                    )
                    IconButton(onClick = { renameIndex = index }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Edit, "Sửa", tint = TextGray, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { vm.removeSubtask(id, index) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Delete, "Xóa", tint = RedDanger, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAdd = true }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Add, null, tint = Blue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Thêm việc nhỏ", color = TextGray, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Text("Thêm", color = Blue, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }

        // Nút hành động
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { vm.toggleDone(id) },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Blue)
        ) {
            Text(if (task.done) "Đánh dấu chưa xong" else "Đánh dấu hoàn thành", fontWeight = FontWeight.Bold)
        }
        TextButton(
            onClick = { confirmDelete = true },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Xóa công việc", color = RedDanger, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(16.dp))
    }

    // Hộp thoại thêm việc nhỏ
    if (showAdd) {
        TextInputDialog(
            title = "Thêm việc nhỏ",
            initial = "",
            onDismiss = { showAdd = false },
            onConfirm = {
                vm.addSubtask(id, it)
                showAdd = false
            }
        )
    }

    // Hộp thoại sửa tên việc nhỏ
    renameIndex?.let { index ->
        val current = task?.subtasks?.getOrNull(index)?.title ?: ""
        TextInputDialog(
            title = "Sửa việc nhỏ",
            initial = current,
            onDismiss = { renameIndex = null },
            onConfirm = {
                vm.renameSubtask(id, index, it)
                renameIndex = null
            }
        )
    }

    // Xác nhận xóa công việc -> DELETE /tasks/{id}
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Xóa công việc?") },
            text = { Text("Công việc này sẽ bị xóa và không thể khôi phục.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteTask(id) { onBack() }
                }) { Text("Xóa", color = RedDanger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Hủy") }
            }
        )
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = TextGray, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, fontSize = 13.sp, color = TextGray, modifier = Modifier.weight(1f))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
    }
}

@Composable
private fun TextInputDialog(
    title: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                placeholder = { Text("Nhập nội dung") }
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(text.trim()) },
                enabled = text.isNotBlank()
            ) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}