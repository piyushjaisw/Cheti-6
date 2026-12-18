package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiExpert
import com.example.data.model.ChetiVoiceCatalog
import com.example.data.model.CompanionSettings
import com.example.data.model.MemoryItem
import com.example.data.model.PersonalityMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.chetiCompanionStore: DataStore<Preferences> by preferencesDataStore(
    name = "cheti_companion"
)

/**
 * Local DataStore for Personal AI Friend personality settings,
 * 24-voice style selections, Private Conversation Mode, and editable user memories.
 */
class CompanionStore(private val context: Context) {

    private object Keys {
        val PERSONALITY_MODE = stringPreferencesKey("personality_mode")
        val ACTIVE_EXPERT = stringPreferencesKey("active_expert")
        val ATTITUDE_LEVEL = intPreferencesKey("attitude_level")
        val ROAST_LEVEL = intPreferencesKey("roast_level")
        val MALE_STYLE_ID = stringPreferencesKey("male_style_id")
        val FEMALE_STYLE_ID = stringPreferencesKey("female_style_id")
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val PRIVATE_MODE = booleanPreferencesKey("private_mode")
        val AVATAR_STYLE_INDEX = intPreferencesKey("avatar_style_index")
        val MEMORIES_JSON = stringPreferencesKey("memories_json")
    }

    val companionSettingsFlow: Flow<CompanionSettings> = context.chetiCompanionStore.data.map { prefs ->
        CompanionSettings(
            personalityMode = PersonalityMode.fromKey(prefs[Keys.PERSONALITY_MODE]),
            activeExpert = AiExpert.fromKey(prefs[Keys.ACTIVE_EXPERT]),
            attitudeLevel = (prefs[Keys.ATTITUDE_LEVEL] ?: 25).coerceIn(0, 100),
            roastLevel = (prefs[Keys.ROAST_LEVEL] ?: 0).coerceIn(0, 100),
            selectedMaleStyleId = prefs[Keys.MALE_STYLE_ID]
                ?.takeIf { id -> ChetiVoiceCatalog.maleStyles.any { it.id == id } }
                ?: ChetiVoiceCatalog.DEFAULT_MALE_STYLE_ID,
            selectedFemaleStyleId = prefs[Keys.FEMALE_STYLE_ID]
                ?.takeIf { id -> ChetiVoiceCatalog.femaleStyles.any { it.id == id } }
                ?: ChetiVoiceCatalog.DEFAULT_FEMALE_STYLE_ID,
            voiceLanguage = prefs[Keys.VOICE_LANGUAGE]?.takeIf {
                it in listOf("hindi", "hinglish", "english")
            } ?: "hinglish",
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            privateMode = prefs[Keys.PRIVATE_MODE] ?: false,
            avatarStyleIndex = (prefs[Keys.AVATAR_STYLE_INDEX] ?: 0).coerceIn(0, 3)
        )
    }

    val memoriesFlow: Flow<List<MemoryItem>> = context.chetiCompanionStore.data.map { prefs ->
        parseMemoriesJson(prefs[Keys.MEMORIES_JSON].orEmpty())
    }

    suspend fun saveCompanionSettings(settings: CompanionSettings) {
        context.chetiCompanionStore.edit { prefs ->
            prefs[Keys.PERSONALITY_MODE] = settings.personalityMode.key
            prefs[Keys.ACTIVE_EXPERT] = settings.activeExpert.key
            prefs[Keys.ATTITUDE_LEVEL] = settings.attitudeLevel.coerceIn(0, 100)
            prefs[Keys.ROAST_LEVEL] = settings.roastLevel.coerceIn(0, 100)
            prefs[Keys.MALE_STYLE_ID] = settings.selectedMaleStyleId
            prefs[Keys.FEMALE_STYLE_ID] = settings.selectedFemaleStyleId
            prefs[Keys.VOICE_LANGUAGE] = settings.voiceLanguage
            prefs[Keys.MEMORY_ENABLED] = settings.memoryEnabled
            prefs[Keys.PRIVATE_MODE] = settings.privateMode
            prefs[Keys.AVATAR_STYLE_INDEX] = settings.avatarStyleIndex.coerceIn(0, 3)
        }
    }

    suspend fun saveMemories(memories: List<MemoryItem>) {
        context.chetiCompanionStore.edit { prefs ->
            prefs[Keys.MEMORIES_JSON] = encodeMemoriesJson(memories)
        }
    }

    suspend fun addMemory(label: String, value: String, category: String = "Preference") {
        val cleanLabel = label.trim().take(60)
        val cleanValue = value.trim().take(240)
        if (cleanLabel.isEmpty() || cleanValue.isEmpty()) return
        context.chetiCompanionStore.edit { prefs ->
            val current = parseMemoriesJson(prefs[Keys.MEMORIES_JSON].orEmpty()).toMutableList()
            current.add(
                0,
                MemoryItem(
                    id = UUID.randomUUID().toString(),
                    label = cleanLabel,
                    value = cleanValue,
                    category = category.trim().ifBlank { "Preference" }.take(24),
                    updatedAt = System.currentTimeMillis()
                )
            )
            prefs[Keys.MEMORIES_JSON] = encodeMemoriesJson(current.take(60))
        }
    }

    suspend fun updateMemory(id: String, label: String, value: String, category: String) {
        val cleanLabel = label.trim().take(60)
        val cleanValue = value.trim().take(240)
        if (cleanLabel.isEmpty() || cleanValue.isEmpty()) return
        context.chetiCompanionStore.edit { prefs ->
            val updated = parseMemoriesJson(prefs[Keys.MEMORIES_JSON].orEmpty()).map { item ->
                if (item.id == id) {
                    item.copy(
                        label = cleanLabel,
                        value = cleanValue,
                        category = category.trim().ifBlank { item.category }.take(24),
                        updatedAt = System.currentTimeMillis()
                    )
                } else item
            }
            prefs[Keys.MEMORIES_JSON] = encodeMemoriesJson(updated)
        }
    }

    suspend fun deleteMemory(id: String) {
        context.chetiCompanionStore.edit { prefs ->
            val updated = parseMemoriesJson(prefs[Keys.MEMORIES_JSON].orEmpty())
                .filterNot { it.id == id }
            prefs[Keys.MEMORIES_JSON] = encodeMemoriesJson(updated)
        }
    }

    suspend fun clearAllMemories() {
        context.chetiCompanionStore.edit { prefs ->
            prefs[Keys.MEMORIES_JSON] = "[]"
        }
    }

    suspend fun resetCompanionSettings() {
        saveCompanionSettings(CompanionSettings())
    }

    private fun parseMemoriesJson(raw: String): List<MemoryItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    val label = o.optString("label").ifBlank { continue }
                    val value = o.optString("value").ifBlank { continue }
                    add(
                        MemoryItem(
                            id = id,
                            label = label,
                            value = value,
                            category = o.optString("category", "Preference"),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeMemoriesJson(items: List<MemoryItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("label", item.label)
                    put("value", item.value)
                    put("category", item.category)
                    put("updatedAt", item.updatedAt)
                }
            )
        }
        return arr.toString()
    }
}
