package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.UsageQuotaState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.usageQuotaDataStore by preferencesDataStore(name = "cheti_usage_quota")

/**
 * Per-user daily usage tracker stored locally in DataStore for fast offline quota checks.
 * Automatically resets counters when the calendar day changes (YYYY-MM-DD).
 */
class UsageQuotaStore(
    private val context: Context,
    private val uid: String
) {
    private val dateKeyPref = stringPreferencesKey("quota_date_$uid")
    private val messageCountPref = intPreferencesKey("quota_messages_$uid")
    private val creatorCountPref = intPreferencesKey("quota_creator_$uid")
    private val imageCountPref = intPreferencesKey("quota_images_$uid")

    fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val quotaFlow: Flow<UsageQuotaState> = context.usageQuotaDataStore.data.map { prefs ->
        val today = todayKey()
        val storedDate = prefs[dateKeyPref].orEmpty()
        if (storedDate != today) {
            UsageQuotaState(
                dateKey = today,
                messagesUsedToday = 0,
                creatorGenerationsToday = 0,
                imagesGeneratedToday = 0
            )
        } else {
            UsageQuotaState(
                dateKey = today,
                messagesUsedToday = prefs[messageCountPref] ?: 0,
                creatorGenerationsToday = prefs[creatorCountPref] ?: 0,
                imagesGeneratedToday = prefs[imageCountPref] ?: 0
            )
        }
    }

    suspend fun incrementMessageCount() {
        val today = todayKey()
        context.usageQuotaDataStore.edit { prefs ->
            val storedDate = prefs[dateKeyPref].orEmpty()
            val current = if (storedDate == today) prefs[messageCountPref] ?: 0 else 0
            val creator = if (storedDate == today) prefs[creatorCountPref] ?: 0 else 0
            val images = if (storedDate == today) prefs[imageCountPref] ?: 0 else 0
            prefs[dateKeyPref] = today
            prefs[messageCountPref] = current + 1
            prefs[creatorCountPref] = creator
            prefs[imageCountPref] = images
        }
    }

    suspend fun incrementCreatorCount() {
        val today = todayKey()
        context.usageQuotaDataStore.edit { prefs ->
            val storedDate = prefs[dateKeyPref].orEmpty()
            val messages = if (storedDate == today) prefs[messageCountPref] ?: 0 else 0
            val current = if (storedDate == today) prefs[creatorCountPref] ?: 0 else 0
            val images = if (storedDate == today) prefs[imageCountPref] ?: 0 else 0
            prefs[dateKeyPref] = today
            prefs[messageCountPref] = messages
            prefs[creatorCountPref] = current + 1
            prefs[imageCountPref] = images
        }
    }

    suspend fun incrementImageCount() {
        val today = todayKey()
        context.usageQuotaDataStore.edit { prefs ->
            val storedDate = prefs[dateKeyPref].orEmpty()
            val messages = if (storedDate == today) prefs[messageCountPref] ?: 0 else 0
            val creator = if (storedDate == today) prefs[creatorCountPref] ?: 0 else 0
            val current = if (storedDate == today) prefs[imageCountPref] ?: 0 else 0
            prefs[dateKeyPref] = today
            prefs[messageCountPref] = messages
            prefs[creatorCountPref] = creator
            prefs[imageCountPref] = current + 1
        }
    }
}
