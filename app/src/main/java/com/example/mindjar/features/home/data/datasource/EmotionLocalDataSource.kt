package com.example.mindjar.features.home.data.datasource

import android.content.Context
import com.example.mindjar.core.data.accountStorageName
import com.example.mindjar.features.home.domain.model.EmotionRecord
import com.example.mindjar.features.home.domain.model.EmotionType
import org.json.JSONArray
import org.json.JSONObject

/** Page 1 uses an on-device store without requiring Firebase or network access.
 * A Room DAO can replace this class when the other screens are developed.
 */
class EmotionLocalDataSource(context: Context, accountId: String? = null) {
    private val preferences = context.applicationContext.getSharedPreferences(
        accountStorageName("mindjar_emotion_records_v1", accountId), Context.MODE_PRIVATE
    )

    fun load(): List<EmotionRecord> = runCatching {
        val serialized = preferences.getString("records", "[]") ?: "[]"
        val array = JSONArray(serialized)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val emotion = runCatching {
                    EmotionType.valueOf(item.getString("emotion"))
                }.getOrNull() ?: continue
                add(
                    EmotionRecord(
                        id = item.getLong("id"),
                        emotion = emotion,
                        cause = item.optString("cause", "Khác"),
                        note = item.optString("note", ""),
                        createdAt = item.getLong("createdAt")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun save(records: List<EmotionRecord>): Boolean = runCatching {
        val array = JSONArray()
        records.forEach { record ->
            array.put(JSONObject().apply {
                put("id", record.id)
                put("emotion", record.emotion.name)
                put("cause", record.cause)
                put("note", record.note)
                put("createdAt", record.createdAt)
            })
        }
        preferences.edit().putString("records", array.toString()).commit()
    }.getOrDefault(false)
}
