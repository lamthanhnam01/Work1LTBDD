package com.example.uthtodo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.uthtodo.data.Account
import com.example.uthtodo.data.Category
import com.example.uthtodo.data.Task
import com.example.uthtodo.data.TaskStatus
import com.example.uthtodo.data.filterTasks
import com.example.uthtodo.data.taskOrder
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val fullDate = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("vi-VN"))

@Composable
internal fun HomeScreen(
    account: Account,
    tasks: List<Task>,
    today: LocalDate,
    busy: Boolean,
    apiConnected: Boolean,
    apiBusy: Boolean,
    openProfile: () -> Unit,
    allTasks: () -> Unit,
    pickCategory: (Category) -> Unit,
    openTask: (String) -> Unit,
    setDone: (String, Boolean) -> Unit,
    add: () -> Unit,
    seed: () -> Unit,
    refresh: () -> Unit
) {
    val dueToday = remember(tasks, today) { tasks.filter { it.date == today }.sortedWith(taskOrder) }
    ContentList {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Avatar(account, openProfile)
                Column(Modifier.weight(1f)) {
                    Text(
                        today.format(fullDate).replaceFirstChar { it.titlecase() },
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Chào ${account.name}!", style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        item { TodayProgress(dueToday.size, dueToday.count(Task::done)) }
        item {
            BoxWithConstraints {
                val summary: @Composable (Category, Modifier) -> Unit = { category, modifier ->
                    CategoryCard(category, tasks.count { !it.done && it.category == category }, modifier) {
                        pickCategory(category)
                    }
                }
                if (maxWidth >= 310.dp) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Category.entries.forEach { summary(it, Modifier.weight(1f)) }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Category.entries.forEach { summary(it, Modifier.fillMaxWidth()) }
                    }
                }
            }
        }
        item { SectionTitle("Việc hôm nay", "Xem tất cả", allTasks) }
        if (apiConnected) item { MockRefresh(apiBusy, refresh) }
        if (dueToday.isEmpty()) item {
            StatusPanel(
                "Hôm nay chưa có công việc",
                if (tasks.isEmpty()) "Thêm công việc đầu tiên để bắt đầu theo dõi."
                else "Bạn có thể xem các công việc khác trong Danh sách.",
                button = if (tasks.isEmpty()) "Thêm công việc" else "Mở danh sách",
                onClick = if (tasks.isEmpty()) add else allTasks,
                icon = Icons.Default.DateRange
            )
            if (tasks.isEmpty()) TextButton(onClick = seed, enabled = !busy) { Text("Nạp dữ liệu mẫu") }
        }
        items(dueToday, key = Task::id) { task ->
            TaskRow(task, !busy, { openTask(task.id) }) { setDone(task.id, it) }
        }
    }
}

@Composable
private fun TodayProgress(total: Int, done: Int) {
    val progress = if (total == 0) 0f else done.toFloat() / total
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val foreground = if (dark) colors.onPrimaryContainer else colors.onPrimary
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (dark) colors.primaryContainer else colors.primary,
        contentColor = foreground
    ) {
        Row(
            Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Tiến độ hôm nay", style = MaterialTheme.typography.labelLarge)
                Text("$done/$total việc", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text(
                    when {
                        total == 0 -> "Chưa có việc đến hạn."
                        done == total -> "Đã hoàn thành tất cả."
                        else -> "Còn ${total - done} việc hôm nay."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress }, modifier = Modifier.size(72.dp),
                    color = foreground, trackColor = foreground.copy(alpha = 0.28f), strokeWidth = 6.dp
                )
                Text("${(progress * 100).roundToInt()}%", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CategoryCard(category: Category, remaining: Int, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick, modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val study = category == Category.Study
            val colors = MaterialTheme.colorScheme
            Surface(
                color = if (study) colors.secondaryContainer else colors.tertiaryContainer,
                contentColor = if (study) colors.onSecondaryContainer else colors.onTertiaryContainer,
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    if (study) Icons.Default.DateRange else Icons.Default.Home,
                    null, Modifier.padding(8.dp).size(19.dp)
                )
            }
            Text(category.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("$remaining việc còn lại", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskListScreen(
    tasks: List<Task>,
    category: Category?,
    setCategory: (Category?) -> Unit,
    busy: Boolean,
    apiConnected: Boolean,
    apiBusy: Boolean,
    openTask: (String) -> Unit,
    setDone: (String, Boolean) -> Unit,
    add: () -> Unit,
    refresh: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf(TaskStatus.All) }
    val filtered = remember(tasks, query, category, status) { filterTasks(tasks, query, category, status) }
    val pending = remember(filtered) { filtered.filterNot(Task::done) }
    val done = remember(filtered) { filtered.filter(Task::done) }
    ContentList {
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Tìm công việc") }, leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Clear, "Xóa từ khóa")
                    }
                }, singleLine = true, shape = MaterialTheme.shapes.medium
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = category == null, onClick = { setCategory(null) }, label = { Text("Tất cả nhóm") })
                Category.entries.forEach {
                    FilterChip(selected = category == it, onClick = { setCategory(it) }, label = { Text(it.label) })
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskStatus.entries.forEach {
                    FilterChip(selected = status == it, onClick = { status = it }, label = { Text(it.label) })
                }
            }
        }
        if (apiConnected) item { MockRefresh(apiBusy, refresh) }
        if (filtered.isEmpty()) item {
            val reset = query.isNotBlank() || category != null || status != TaskStatus.All
            StatusPanel(
                if (reset) "Không tìm thấy công việc" else "Danh sách đang trống",
                if (reset) "Thử từ khóa hoặc bộ lọc khác." else "Thêm một việc để bắt đầu.",
                button = if (reset) "Xóa bộ lọc" else "Thêm công việc",
                onClick = if (reset) {
                    { query = ""; setCategory(null); status = TaskStatus.All }
                } else add
            )
        }
        if (pending.isNotEmpty()) {
            item { SectionTitle("Cần làm · ${pending.size}") }
            items(pending, key = Task::id) { task ->
                TaskRow(task, !busy, { openTask(task.id) }) { setDone(task.id, it) }
            }
        }
        if (done.isNotEmpty()) {
            item { SectionTitle("Đã xong · ${done.size}") }
            items(done, key = Task::id) { task ->
                TaskRow(task, !busy, { openTask(task.id) }) { setDone(task.id, it) }
            }
        }
    }
}

@Composable
internal fun Avatar(account: Account, onClick: (() -> Unit)? = null) {
    val abbreviation = if (account.isGuest) "K" else account.name.split(Regex("\\s+")).filter(String::isNotEmpty)
        .take(2).joinToString("") { it.take(1).uppercase() }
    val content: @Composable () -> Unit = {
        Box(contentAlignment = Alignment.Center) {
            Text(abbreviation, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(50.dp).then(Modifier.avatarDescription()),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer, shape = CircleShape,
            content = content
        )
    } else Surface(
        modifier = Modifier.size(64.dp), color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer, shape = CircleShape, content = content
    )
}

private fun Modifier.avatarDescription() = this.semantics { contentDescription = "Mở hồ sơ" }

@Composable
internal fun MockRefresh(busy: Boolean, refresh: () -> Unit) {
    if (busy) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Đang tải từ API mock…", style = MaterialTheme.typography.bodyMedium)
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    } else TextButton(onClick = refresh) {
        Icon(Icons.Default.Refresh, null, Modifier.padding(end = 6.dp))
        Text("Tải từ API mock")
    }
}
