package com.example.uthtodo.data

import java.text.Normalizer
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

enum class Category(val wireName: String, val label: String) {
    Study("study", "Học tập"), Life("life", "Cuộc sống");

    companion object {
        fun fromWire(value: String) = entries.firstOrNull { it.wireName == value } ?: Life
    }
}

enum class Priority(val wireName: String, val label: String) {
    Low("low", "Thấp"), Medium("medium", "Vừa"), High("high", "Gấp");

    companion object {
        fun fromWire(value: String) = entries.firstOrNull { it.wireName == value } ?: Medium
    }
}

enum class TaskStatus(val label: String) {
    All("Mọi trạng thái"), Todo("Cần làm"), Done("Đã xong")
}

data class Subtask(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val done: Boolean = false
)

data class Task(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val note: String = "",
    val category: Category = Category.Study,
    val date: LocalDate? = null,
    val time: LocalTime? = null,
    val priority: Priority = Priority.Medium,
    val remind: Boolean = false,
    val done: Boolean = false,
    val completedOn: LocalDate? = null,
    val subtasks: List<Subtask> = emptyList(),
    val remoteId: Long? = null
) {
    fun reminderAt(zone: ZoneId = ZoneId.systemDefault()): Long? {
        if (!remind || done || date == null || time == null) return null
        return date.atTime(time).atZone(zone).minusMinutes(15).toInstant().toEpochMilli()
    }

    fun withCompletion(done: Boolean, today: LocalDate = LocalDate.now()) =
        copy(done = done, completedOn = today.takeIf { done })
}

val taskOrder = compareBy<Task> { it.date ?: LocalDate.MAX }
    .thenBy { it.time ?: LocalTime.MAX }
    .thenByDescending { it.priority }
    .thenBy { it.title }

private val accents = Regex("\\p{M}+")

private fun String.forSearch(): String =
    Normalizer.normalize(lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(accents, "").replace('đ', 'd')

fun filterTasks(
    tasks: List<Task>,
    query: String,
    category: Category?,
    status: TaskStatus
): List<Task> {
    val terms = query.trim().forSearch().split(Regex("\\s+")).filter(String::isNotEmpty)
    return tasks.filter { task ->
        val matchesStatus = when (status) {
            TaskStatus.All -> true
            TaskStatus.Todo -> !task.done
            TaskStatus.Done -> task.done
        }
        (category == null || task.category == category) && matchesStatus &&
            (terms.isEmpty() || task.searchText().let { text -> terms.all(text::contains) })
    }.sortedWith(taskOrder)
}

private fun Task.searchText() =
    (title + " " + note + " " + subtasks.joinToString(" ") { it.title }).forSearch()

private val shortDate = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ROOT)
private val shortTime = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

fun displayDate(date: LocalDate): String = date.format(shortDate)
fun displayTime(time: LocalTime): String = time.format(shortTime)

fun Task.dueLabel(): String {
    val day = date?.let(::displayDate) ?: return "Chưa đặt hạn"
    return listOfNotNull(day, time?.let(::displayTime)).joinToString(" · ")
}

fun sampleTasks(today: LocalDate = LocalDate.now()): List<Task> = listOf(
    Task(
        title = "Ôn chương 3 – Cấu trúc dữ liệu",
        note = "Tập trung vào cây nhị phân và bảng băm.",
        date = today,
        time = LocalTime.of(14, 0),
        subtasks = listOf(
            Subtask(title = "Đọc lại slide bài giảng", done = true),
            Subtask(title = "Làm 10 bài tập cuối chương")
        )
    ),
    Task(
        title = "Đi chợ mua đồ cho tuần", category = Category.Life,
        date = today, time = LocalTime.of(17, 30)
    ),
    Task(
        title = "Nộp bài tập lập trình di động", date = today,
        time = LocalTime.of(9, 0), priority = Priority.High
    ).withCompletion(true, today),
    Task(
        title = "Tập thể dục 30 phút", category = Category.Life,
        date = today, time = LocalTime.of(6, 30)
    ).withCompletion(true, today),
    Task(
        title = "Họp nhóm đồ án", date = today.plusDays(2),
        time = LocalTime.of(20, 0), priority = Priority.High, remind = true
    )
)
