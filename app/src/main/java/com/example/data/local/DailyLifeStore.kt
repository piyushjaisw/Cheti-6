package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.chetiDailyLifeStore: DataStore<Preferences> by preferencesDataStore(
    name = "cheti_daily_life"
)

enum class DailyItemType(val key: String, val label: String) {
    TASK("task", "To-Do"),
    GOAL("goal", "Goal"),
    HABIT("habit", "Habit"),
    BIRTHDAY("birthday", "Birthday"),
    NOTE("note", "Note"),
    STUDY("study", "Study");

    companion object {
        fun fromKey(key: String?): DailyItemType =
            entries.firstOrNull { it.key == key } ?: TASK
    }
}

@Immutable
data class DailyLifeItem(
    val id: String,
    val title: String,
    val note: String = "",
    val type: DailyItemType = DailyItemType.TASK,
    val dueText: String = "",
    val completed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
data class LearningProgress(
    val lessonsCompleted: Int = 0,
    val quizzesSolved: Int = 0,
    val lastTopic: String = "English Speaking"
)

/**
 * 100% offline-capable persistent DataStore for Daily Life Manager
 * (To-Do, Goals, Habits, Birthdays, Notes, Study Plan) and Learning progress.
 */
class DailyLifeStore(private val context: Context) {

    private object Keys {
        val ITEMS_JSON = stringPreferencesKey("daily_items_json")
        val LESSONS_COMPLETED = intPreferencesKey("learning_lessons_completed")
        val QUIZZES_SOLVED = intPreferencesKey("learning_quizzes_solved")
        val LAST_TOPIC = stringPreferencesKey("learning_last_topic")
    }

    val itemsFlow: Flow<List<DailyLifeItem>> = context.chetiDailyLifeStore.data.map { prefs ->
        parseItemsJson(prefs[Keys.ITEMS_JSON].orEmpty())
    }

    val learningProgressFlow: Flow<LearningProgress> = context.chetiDailyLifeStore.data.map { prefs ->
        LearningProgress(
            lessonsCompleted = prefs[Keys.LESSONS_COMPLETED] ?: 0,
            quizzesSolved = prefs[Keys.QUIZZES_SOLVED] ?: 0,
            lastTopic = prefs[Keys.LAST_TOPIC] ?: "English Speaking"
        )
    }

    suspend fun addItem(title: String, note: String, type: DailyItemType, dueText: String) {
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.isEmpty()) return
        context.chetiDailyLifeStore.edit { prefs ->
            val current = parseItemsJson(prefs[Keys.ITEMS_JSON].orEmpty()).toMutableList()
            current.add(
                0,
                DailyLifeItem(
                    id = UUID.randomUUID().toString(),
                    title = cleanTitle,
                    note = note.trim().take(500),
                    type = type,
                    dueText = dueText.trim().take(40),
                    completed = false,
                    createdAt = System.currentTimeMillis()
                )
            )
            prefs[Keys.ITEMS_JSON] = encodeItemsJson(current.take(150))
        }
    }

    suspend fun toggleComplete(id: String) {
        context.chetiDailyLifeStore.edit { prefs ->
            val updated = parseItemsJson(prefs[Keys.ITEMS_JSON].orEmpty()).map { item ->
                if (item.id == id) item.copy(completed = !item.completed) else item
            }
            prefs[Keys.ITEMS_JSON] = encodeItemsJson(updated)
        }
    }

    suspend fun updateItem(id: String, title: String, note: String, type: DailyItemType, dueText: String) {
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.isEmpty()) return
        context.chetiDailyLifeStore.edit { prefs ->
            val updated = parseItemsJson(prefs[Keys.ITEMS_JSON].orEmpty()).map { item ->
                if (item.id == id) {
                    item.copy(
                        title = cleanTitle,
                        note = note.trim().take(500),
                        type = type,
                        dueText = dueText.trim().take(40)
                    )
                } else item
            }
            prefs[Keys.ITEMS_JSON] = encodeItemsJson(updated)
        }
    }

    suspend fun deleteItem(id: String) {
        context.chetiDailyLifeStore.edit { prefs ->
            val updated = parseItemsJson(prefs[Keys.ITEMS_JSON].orEmpty()).filterNot { it.id == id }
            prefs[Keys.ITEMS_JSON] = encodeItemsJson(updated)
        }
    }

    suspend fun recordLessonCompleted(topic: String) {
        context.chetiDailyLifeStore.edit { prefs ->
            prefs[Keys.LESSONS_COMPLETED] = (prefs[Keys.LESSONS_COMPLETED] ?: 0) + 1
            prefs[Keys.LAST_TOPIC] = topic.take(40)
        }
    }

    suspend fun recordQuizSolved(topic: String) {
        context.chetiDailyLifeStore.edit { prefs ->
            prefs[Keys.QUIZZES_SOLVED] = (prefs[Keys.QUIZZES_SOLVED] ?: 0) + 1
            prefs[Keys.LAST_TOPIC] = topic.take(40)
        }
    }

    private fun parseItemsJson(raw: String): List<DailyLifeItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    val title = o.optString("title").ifBlank { continue }
                    add(
                        DailyLifeItem(
                            id = id,
                            title = title,
                            note = o.optString("note"),
                            type = DailyItemType.fromKey(o.optString("type")),
                            dueText = o.optString("dueText"),
                            completed = o.optBoolean("completed", false),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeItemsJson(items: List<DailyLifeItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("note", item.note)
                    put("type", item.type.key)
                    put("dueText", item.dueText)
                    put("completed", item.completed)
                    put("createdAt", item.createdAt)
                }
            )
        }
        return arr.toString()
    }
}
