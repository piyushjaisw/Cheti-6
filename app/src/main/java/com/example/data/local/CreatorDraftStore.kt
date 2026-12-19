package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.chetiCreatorDraftsStore: DataStore<Preferences> by preferencesDataStore(
    name = "cheti_creator_drafts"
)

@Immutable
data class CreatorDraft(
    val id: String,
    val moduleKey: String,
    val moduleLabel: String,
    val title: String,
    val content: String,
    val metaSummary: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Offline-capable DataStore persisting saved Creator Studio outputs
 * (YouTube scripts, image/video prompts, music lyrics, social captions).
 */
class CreatorDraftStore(private val context: Context) {

    private object Keys {
        val DRAFTS_JSON = stringPreferencesKey("creator_drafts_json")
    }

    val draftsFlow: Flow<List<CreatorDraft>> = context.chetiCreatorDraftsStore.data.map { prefs ->
        parseDrafts(prefs[Keys.DRAFTS_JSON].orEmpty())
    }

    suspend fun saveDraft(
        moduleKey: String,
        moduleLabel: String,
        title: String,
        content: String,
        metaSummary: String
    ) {
        val cleanContent = content.trim()
        if (cleanContent.isEmpty()) return
        val cleanTitle = title.trim().ifBlank { "$moduleLabel Draft" }.take(80)
        context.chetiCreatorDraftsStore.edit { prefs ->
            val current = parseDrafts(prefs[Keys.DRAFTS_JSON].orEmpty()).toMutableList()
            current.add(
                0,
                CreatorDraft(
                    id = UUID.randomUUID().toString(),
                    moduleKey = moduleKey,
                    moduleLabel = moduleLabel,
                    title = cleanTitle,
                    content = cleanContent,
                    metaSummary = metaSummary.trim().take(80),
                    createdAt = System.currentTimeMillis()
                )
            )
            prefs[Keys.DRAFTS_JSON] = encodeDrafts(current.take(60))
        }
    }

    suspend fun deleteDraft(id: String) {
        context.chetiCreatorDraftsStore.edit { prefs ->
            val filtered = parseDrafts(prefs[Keys.DRAFTS_JSON].orEmpty()).filterNot { it.id == id }
            prefs[Keys.DRAFTS_JSON] = encodeDrafts(filtered)
        }
    }

    private fun parseDrafts(raw: String): List<CreatorDraft> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val content = obj.optString("content")
                    if (id.isNotBlank() && content.isNotBlank()) {
                        add(
                            CreatorDraft(
                                id = id,
                                moduleKey = obj.optString("moduleKey", "youtube"),
                                moduleLabel = obj.optString("moduleLabel", "YouTube"),
                                title = obj.optString("title", "Creator Draft"),
                                content = content,
                                metaSummary = obj.optString("metaSummary", ""),
                                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeDrafts(drafts: List<CreatorDraft>): String {
        val arr = JSONArray()
        drafts.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("moduleKey", d.moduleKey)
                    put("moduleLabel", d.moduleLabel)
                    put("title", d.title)
                    put("content", d.content)
                    put("metaSummary", d.metaSummary)
                    put("createdAt", d.createdAt)
                }
            )
        }
        return arr.toString()
    }
}
