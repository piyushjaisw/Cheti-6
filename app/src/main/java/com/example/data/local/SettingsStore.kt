package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.ChatPersona
import com.example.data.model.ChetiAccentTheme
import com.example.data.model.GeminiModel
import com.example.data.model.GeminiVoice
import com.example.data.model.ReplyLanguage
import com.example.data.model.VoiceEngine
import com.example.data.model.VoiceGender
import com.example.data.model.VoiceSettings
import com.example.data.model.VoiceSpeed
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.chetiDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cheti_settings"
)

/** Lightweight local cache for visual theme/preferences before Firestore emits. */
class SettingsStore(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val MODEL = stringPreferencesKey("model_id")
        val REPLY_LANGUAGE = stringPreferencesKey("reply_language")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val CUSTOM_PROMPT = stringPreferencesKey("custom_system_prompt")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
        val PERSONA = stringPreferencesKey("chat_persona")
        val MESSAGE_FONT_SIZE = floatPreferencesKey("message_font_size_sp")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")

        // Voice System Preferences (client-local)
        val VOICE_ENGINE = stringPreferencesKey("voice_engine")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val GEMINI_FEMALE_VOICE = stringPreferencesKey("gemini_female_voice_name")
        val GEMINI_MALE_VOICE = stringPreferencesKey("gemini_male_voice_name")
        val GEMINI_VOICE_LEGACY = stringPreferencesKey("gemini_voice_name")
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language_code")
        val VOICE_SPEED = stringPreferencesKey("voice_speed_preset")
        val VOICE_VOLUME_PERCENT = intPreferencesKey("voice_volume_percent")
        val AUTO_SPEAK = booleanPreferencesKey("voice_auto_speak")
        val BACKUP_TTS_ENABLED = booleanPreferencesKey("voice_backup_tts_enabled")
    }

    val settingsFlow: Flow<AppSettings> = context.chetiDataStore.data.map { prefs ->
        AppSettings(
            userName = prefs[Keys.USER_NAME]?.takeIf { it.isNotBlank() } ?: "Dost",
            model = GeminiModel.fromId(prefs[Keys.MODEL]),
            replyLanguage = ReplyLanguage.fromKey(prefs[Keys.REPLY_LANGUAGE]),
            temperature = (prefs[Keys.TEMPERATURE] ?: 0.7f).coerceIn(0f, 1.5f),
            customSystemPrompt = prefs[Keys.CUSTOM_PROMPT] ?: "",
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            accentTheme = ChetiAccentTheme.fromKey(prefs[Keys.ACCENT_THEME]),
            persona = ChatPersona.fromKey(prefs[Keys.PERSONA]),
            messageFontSizeSp = (prefs[Keys.MESSAGE_FONT_SIZE] ?: 15f).coerceIn(13f, 19f),
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.75f, 1.5f)
        )
    }

    val voiceSettingsFlow: Flow<VoiceSettings> = context.chetiDataStore.data.map { prefs ->
        val legacyVoice = prefs[Keys.GEMINI_VOICE_LEGACY]
        val savedFemale = prefs[Keys.GEMINI_FEMALE_VOICE] ?: legacyVoice
        val savedMale = prefs[Keys.GEMINI_MALE_VOICE]
        VoiceSettings(
            engine = VoiceEngine.fromKey(prefs[Keys.VOICE_ENGINE]),
            gender = VoiceGender.fromKey(prefs[Keys.VOICE_GENDER]),
            femaleVoice = GeminiVoice.fromName(savedFemale, fallback = GeminiVoice.AOEDE)
                .let { if (it.category == VoiceGender.FEMALE) it else GeminiVoice.AOEDE },
            maleVoice = GeminiVoice.fromName(savedMale, fallback = GeminiVoice.CHARON)
                .let { if (it.category == VoiceGender.MALE) it else GeminiVoice.CHARON },
            languageCode = prefs[Keys.VOICE_LANGUAGE]?.takeIf { it.isNotBlank() } ?: "hi-IN",
            speed = VoiceSpeed.fromKey(prefs[Keys.VOICE_SPEED]),
            volumePercent = (prefs[Keys.VOICE_VOLUME_PERCENT] ?: 120).coerceIn(50, 200),
            autoSpeak = prefs[Keys.AUTO_SPEAK] ?: false,
            backupTtsEnabled = prefs[Keys.BACKUP_TTS_ENABLED] ?: true
        )
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.chetiDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = settings.userName.trim().ifBlank { "Dost" }
            prefs[Keys.MODEL] = settings.model.id
            prefs[Keys.REPLY_LANGUAGE] = settings.replyLanguage.key
            prefs[Keys.TEMPERATURE] = settings.temperature.coerceIn(0f, 1.5f)
            prefs[Keys.CUSTOM_PROMPT] = settings.customSystemPrompt.trim()
            prefs[Keys.DARK_THEME] = settings.darkTheme
            prefs[Keys.ACCENT_THEME] = settings.accentTheme.key
            prefs[Keys.PERSONA] = settings.persona.key
            prefs[Keys.MESSAGE_FONT_SIZE] = settings.messageFontSizeSp.coerceIn(13f, 19f)
            prefs[Keys.SPEECH_RATE] = settings.speechRate.coerceIn(0.75f, 1.5f)
        }
    }

    suspend fun saveVoiceSettings(voice: VoiceSettings) {
        context.chetiDataStore.edit { prefs ->
            prefs[Keys.VOICE_ENGINE] = voice.engine.key
            prefs[Keys.VOICE_GENDER] = voice.gender.key
            prefs[Keys.GEMINI_FEMALE_VOICE] = voice.femaleVoice.voiceName
            prefs[Keys.GEMINI_MALE_VOICE] = voice.maleVoice.voiceName
            prefs[Keys.GEMINI_VOICE_LEGACY] = voice.activeVoice.voiceName
            prefs[Keys.VOICE_LANGUAGE] = voice.languageCode.ifBlank { "hi-IN" }
            prefs[Keys.VOICE_SPEED] = voice.speed.key
            prefs[Keys.VOICE_VOLUME_PERCENT] = voice.volumePercent.coerceIn(50, 200)
            prefs[Keys.AUTO_SPEAK] = voice.autoSpeak
            prefs[Keys.BACKUP_TTS_ENABLED] = voice.backupTtsEnabled
        }
    }

    suspend fun updateDarkTheme(isDark: Boolean) {
        context.chetiDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = isDark
        }
    }
}
