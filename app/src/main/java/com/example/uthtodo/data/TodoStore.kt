package com.example.uthtodo.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.todoDataStore by preferencesDataStore(name = "uth_todo")
internal const val GuestOwner = "guest"

data class PreferencesState(
    val onboarded: Boolean = false,
    val guest: Boolean = false,
    val appearance: Appearance = Appearance.System,
    val accentColor: AccentColor = AccentColor.Blue,
    val textSize: TextSize = TextSize.Default
)

class TodoStore(context: Context) {
    private val dataStore = context.applicationContext.todoDataStore
    private val onboarded = booleanPreferencesKey("onboarded")
    private val guest = booleanPreferencesKey("guest")
    private val appearance = stringPreferencesKey("appearance")
    private val accentColor = stringPreferencesKey("accent_color")
    private val textSize = stringPreferencesKey("text_size")

    val preferences: Flow<PreferencesState> = dataStore.data.map { prefs ->
        PreferencesState(
            onboarded = prefs[onboarded] ?: false,
            guest = prefs[guest] ?: false,
            appearance = Appearance.entries.firstOrNull { it.name == prefs[appearance] }
                ?: Appearance.System,
            accentColor = AccentColor.entries.firstOrNull { it.name == prefs[accentColor] }
                ?: AccentColor.Blue,
            textSize = TextSize.entries.firstOrNull { it.name == prefs[textSize] }
                ?: TextSize.Default
        )
    }.distinctUntilChanged()

    fun tasks(owner: String): Flow<List<Task>> =
        dataStore.data.map { tasks(it, owner) }.distinctUntilChanged()

    suspend fun finishOnboarding() {
        dataStore.edit { it[onboarded] = true }
    }

    suspend fun setGuest(active: Boolean) {
        dataStore.edit { it[guest] = active }
    }

    suspend fun setAppearance(value: Appearance) {
        dataStore.edit { it[appearance] = value.name }
    }

    suspend fun setAccentColor(value: AccentColor) {
        dataStore.edit { it[accentColor] = value.name }
    }

    suspend fun setTextSize(value: TextSize) {
        dataStore.edit { it[textSize] = value.name }
    }

    suspend fun insert(owner: String, task: Task) {
        dataStore.edit { prefs ->
            write(prefs, owner, tasks(prefs, owner) + task)
        }
    }

    suspend fun update(owner: String, id: String, change: (Task) -> Task): Task {
        val snapshot = dataStore.edit { prefs ->
            val tasks = tasks(prefs, owner)
            check(tasks.any { it.id == id }) { "Công việc không còn tồn tại." }
            write(prefs, owner, tasks.map { if (it.id == id) change(it) else it })
        }
        return tasks(snapshot, owner).first { it.id == id }
    }

    suspend fun delete(owner: String, id: String): Task? {
        var removed: Task? = null
        dataStore.edit { prefs ->
            val tasks = tasks(prefs, owner)
            removed = tasks.find { it.id == id }
            if (removed != null) write(prefs, owner, tasks.filterNot { it.id == id })
        }
        return removed
    }

    suspend fun seed(owner: String): List<Task> {
        var added = emptyList<Task>()
        dataStore.edit { prefs ->
            val key = booleanPreferencesKey("seeded_$owner")
            if (prefs[key] != true) {
                added = sampleTasks()
                write(prefs, owner, tasks(prefs, owner) + added)
                prefs[key] = true
            }
        }
        return added
    }

    suspend fun importMock(owner: String, received: List<Task>): List<Task> {
        var added = emptyList<Task>()
        dataStore.edit { prefs ->
            val key = stringSetPreferencesKey("mock_ids_$owner")
            val seen = prefs[key].orEmpty()
            added = received.distinctBy { it.id }.filter { it.id !in seen }
            if (added.isNotEmpty()) {
                write(prefs, owner, tasks(prefs, owner) + added)
                prefs[key] = seen + added.map(Task::id)
            }
        }
        return added
    }

    suspend fun find(owner: String, id: String): Task? = tasks(owner).first().find { it.id == id }

    private fun tasks(prefs: Preferences, owner: String): List<Task> =
        prefs[taskKey(owner)]?.let(TaskJson::decodeLocal).orEmpty()

    private fun write(prefs: androidx.datastore.preferences.core.MutablePreferences, owner: String, tasks: List<Task>) {
        prefs[taskKey(owner)] = TaskJson.encodeLocal(tasks)
    }

    private fun taskKey(owner: String) = stringPreferencesKey("tasks_$owner")
}
