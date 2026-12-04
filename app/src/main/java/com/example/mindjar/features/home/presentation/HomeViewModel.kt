package com.example.mindjar.features.home.presentation

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.mindjar.features.home.data.datasource.EmotionLocalDataSource
import com.example.mindjar.features.home.domain.model.EmotionRecord
import com.example.mindjar.features.home.domain.model.EmotionType

/** The only shared state for the Home, journal preview and daily summary. */
class HomeViewModel : ViewModel() {
    private var source: EmotionLocalDataSource? = null
    var records by mutableStateOf<List<EmotionRecord>>(emptyList())
        private set
    var selectedCause by mutableStateOf("Công việc")
        private set
    var selectedEmotion by mutableStateOf<EmotionType?>(null)
        private set

    fun initialize(context: Context, accountId: String? = null) {
        if (source != null) return
        source = EmotionLocalDataSource(context, accountId)
        records = source?.load().orEmpty()
    }

    fun selectCause(cause: String) { selectedCause = cause }
    fun selectEmotion(emotion: EmotionType) { selectedEmotion = emotion }
    fun dismissEmotion() { selectedEmotion = null }

    /** Return false when device persistence failed, so UI can inform the user. */
    fun saveEmotion(note: String): Boolean {
        val emotion = selectedEmotion ?: return false
        val now = System.currentTimeMillis()
        val next = records + EmotionRecord(
            id = now * 1000 + (records.size % 1000),
            emotion = emotion,
            cause = selectedCause,
            note = note.trim(),
            createdAt = now
        )
        val didSave = source?.save(next) == true
        if (didSave) {
            records = next
            selectedEmotion = null
        }
        return didSave
    }

    fun clearRecords(): Boolean {
        if (source?.save(emptyList()) != true) return false
        records = emptyList()
        return true
    }
}
