package com.example.uthtodo

import com.example.uthtodo.data.Category
import com.example.uthtodo.data.Subtask
import com.example.uthtodo.data.Task
import com.example.uthtodo.data.TaskStatus
import com.example.uthtodo.data.filterTasks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class TaskTest {
    @Test
    fun searchMatchesVietnameseWithoutAccentsAcrossFields() {
        val study = Task(title = "Ôn chương 3", note = "Bảng băm", subtasks = listOf(Subtask(title = "Đọc slide")))
        val life = Task(title = "Đi chợ", category = Category.Life)
        assertEquals(listOf(study), filterTasks(listOf(study, life), "on BANG doc", null, TaskStatus.All))
        assertEquals(listOf(life), filterTasks(listOf(study, life), "di cho", null, TaskStatus.All))
    }

    @Test
    fun filtersByCategoryAndCompletionAndOrdersByDeadline() {
        val early = Task(title = "Ôn Toán", date = LocalDate.of(2026, 12, 1))
        val late = Task(title = "Ôn Anh", date = LocalDate.of(2026, 12, 3))
        val done = early.copy(id = "done").withCompletion(true)
        val life = early.copy(id = "life", category = Category.Life)
        assertEquals(
            listOf(early, late), filterTasks(listOf(late, done, life, early), "", Category.Study, TaskStatus.Todo)
        )
        assertEquals(listOf(done), filterTasks(listOf(late, done, life, early), "", null, TaskStatus.Done))
    }

    @Test
    fun reminderUsesLocalDeadlineAndStopsWhenCompleted() {
        val today = LocalDate.of(2026, 12, 1)
        val zone = ZoneId.of("Asia/Ho_Chi_Minh")
        val task = Task(title = "Họp nhóm", date = today, time = LocalTime.of(9, 0), remind = true)
        assertEquals(Instant.parse("2026-12-01T01:45:00Z").toEpochMilli(), task.reminderAt(zone))
        assertNull(task.copy(time = null).reminderAt(zone))
        val complete = task.withCompletion(true, today)
        assertEquals(today, complete.completedOn)
        assertNull(complete.reminderAt(zone))
        assertNull(complete.withCompletion(false, today).completedOn)
    }
}
