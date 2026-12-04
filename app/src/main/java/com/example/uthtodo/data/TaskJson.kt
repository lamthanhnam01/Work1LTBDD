package com.example.uthtodo.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

internal object TaskJson {
    fun decodeLocal(raw: String): List<Task> = JSONArray(raw).mapObjects { task ->
        readTask(task, task.getString("id"), task.optional("remoteId")?.toLong())
    }

    fun decodeRemote(raw: String): List<Task> = JSONArray(raw).mapObjects(::readRemote)

    fun readRemote(task: JSONObject): Task {
        val remoteId = task.getLong("id")
        require(remoteId > 0)
        return readTask(task, "mock-$remoteId", remoteId)
    }

    private fun readTask(json: JSONObject, id: String, remoteId: Long?): Task {
        val subtasks = json.optJSONArray("subtasks")?.mapObjects { subtask ->
            val title = subtask.getString("title")
            Subtask(
                id = subtask.optional("id") ?: Subtask(title = title).id,
                title = title,
                done = subtask.optBoolean("done")
            )
        }.orEmpty()
        return Task(
            id = id,
            title = json.getString("title").also { require(it.isNotBlank()) },
            note = json.optional("note").orEmpty(),
            category = Category.fromWire(json.optString("category")),
            date = json.optional("date")?.takeIf(String::isNotBlank)?.let(LocalDate::parse),
            time = json.optional("time")?.takeIf(String::isNotBlank)?.let(LocalTime::parse),
            priority = Priority.fromWire(json.optString("priority")),
            remind = json.optBoolean("remind"),
            done = json.optBoolean("done"),
            completedOn = json.optional("completedOn")?.let(LocalDate::parse),
            subtasks = subtasks,
            remoteId = remoteId
        )
    }

    fun encodeLocal(tasks: List<Task>): String = JSONArray(tasks.map { task ->
        fields(task)
            .put("id", task.id)
            .put("completedOn", task.completedOn?.toString())
            .put("remoteId", task.remoteId)
            .put("subtasks", writeSubtasks(task, includeIds = true))
    }).toString()

    fun encodeUpdate(task: Task): String =
        fields(task).put("subtasks", writeSubtasks(task, includeIds = false)).toString()

    private fun fields(task: Task) = JSONObject()
        .put("title", task.title)
        .put("note", task.note)
        .put("category", task.category.wireName)
        .put("date", task.date?.toString() ?: JSONObject.NULL)
        .put("time", task.time?.let(::displayTime) ?: JSONObject.NULL)
        .put("priority", task.priority.wireName)
        .put("remind", task.remind)
        .put("done", task.done)

    private fun writeSubtasks(task: Task, includeIds: Boolean) = JSONArray(task.subtasks.map {
        JSONObject().put("title", it.title).put("done", it.done).apply {
            if (includeIds) put("id", it.id)
        }
    })

    private fun JSONObject.optional(key: String): String? =
        if (isNull(key)) null else getString(key)

    private fun <T> JSONArray.mapObjects(read: (JSONObject) -> T): List<T> =
        List(length()) { index -> read(getJSONObject(index)) }
}
