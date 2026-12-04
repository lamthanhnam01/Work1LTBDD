package com.example.uthtodo

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.uthtodo.data.Category
import com.example.uthtodo.data.Subtask
import com.example.uthtodo.data.Task
import com.example.uthtodo.data.TodoStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class TodoStoreTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun changesArePersistedAndIsolatedByOwner() = runBlocking {
        val store = TodoStore(context)
        val owner = UUID.randomUUID().toString()
        val task = Task(
            title = "Ôn Compose", note = "Thử trên Android", category = Category.Study,
            date = LocalDate.of(2026, 12, 2), time = LocalTime.of(14, 0), remind = true,
            subtasks = listOf(Subtask(title = "Đọc slide"))
        )
        store.insert(owner, task)
        assertEquals(task, TodoStore(context).tasks(owner).first().single())
        assertTrue(store.tasks("other_$owner").first().isEmpty())
        val updated = store.update(owner, task.id) {
            it.withCompletion(true).copy(title = "Ôn Navigation", subtasks = it.subtasks.map { item -> item.copy(done = true) })
        }
        assertEquals(updated, TodoStore(context).find(owner, task.id))
        assertEquals(updated, store.delete(owner, task.id))
        assertNull(TodoStore(context).find(owner, task.id))
    }

    @Test
    fun mockImportKeepsLocalEditsAndDoesNotRestoreDeletedTasks() = runBlocking {
        val store = TodoStore(context)
        val owner = UUID.randomUUID().toString()
        val sample = Task(id = "mock-1", title = "Mẫu API", remoteId = 1)
        assertEquals(listOf(sample), store.importMock(owner, listOf(sample, sample)))
        store.update(owner, sample.id) { it.copy(title = "Mẫu đã sửa") }
        assertTrue(store.importMock(owner, listOf(sample)).isEmpty())
        assertEquals("Mẫu đã sửa", store.find(owner, sample.id)?.title)
        store.delete(owner, sample.id)
        assertTrue(store.importMock(owner, listOf(sample)).isEmpty())
        assertTrue(store.tasks(owner).first().isEmpty())
    }
}
