package com.example.data.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.LoudnessEnhancer
import com.example.data.model.ActiveTtsEngine
import com.example.data.model.AndroidVoiceInfo
import com.example.data.model.VoiceEngine
import com.example.data.model.VoiceGender
import com.example.data.model.VoicePlaybackState
import com.example.data.model.VoicePlaybackStatus
import com.example.data.model.VoiceSettings
import com.example.data.model.VoiceSpeed
import com.example.data.model.VoiceStylePreset
import com.example.data.remote.GeminiTtsClient
import com.example.data.remote.GeminiTtsResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * Unified coordinator for CHETI AI's Hindi Female Voice System.
 *
 * Guarantees:
 * - Gemini TTS (`gemini-3.1-flash-tts-preview` via Firebase AI Logic) is primary.
 * - Android Native TTS (`hi-IN`, speech rate 0.46, pitch 1.10, volume 1.0) is automatic backup.
 * - Both engines NEVER play at the same time.
 * - Long replies are split into natural sentence chunks with Play / Pause / Resume / Stop.
 * - Temporary audio files and player resources are cleaned up on stop or release.
 */
class ChetiVoiceManager(
    context: Context,
    private val scope: CoroutineScope,
    val speechHelper: ChetiSpeechHelper
) {
    private val appContext = context.applicationContext
    private val geminiTts = GeminiTtsClient(appContext)

    private var mediaPlayer: MediaPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var currentTempFile: File? = null
    private var playbackJob: Job? = null

    private var sessionChunks: List<String> = emptyList()
    private var sessionChunkIndex: Int = 0
    private var sessionMessageId: String? = null
    private var sessionSettings: VoiceSettings = VoiceSettings()
    private var sessionStylePreset: VoiceStylePreset? = null
    private var sessionOnCompleted: (() -> Unit)? = null
    private var forceAndroidBackupForSession: Boolean = false
    private var sessionGeneration: Long = 0L

    private val _playbackState = MutableStateFlow(VoicePlaybackState())
    val playbackState: StateFlow<VoicePlaybackState> = _playbackState.asStateFlow()

    val androidVoiceInfo: StateFlow<AndroidVoiceInfo> = speechHelper.androidVoiceInfo

    fun probeAndroidVoices(gender: VoiceGender = sessionSettings.gender) {
        speechHelper.probeAndroidVoices(gender)
    }

    /**
     * Plays or toggles playback for a chat message.
     * - If the same message is PLAYING -> pauses it.
     * - If the same message is PAUSED -> resumes it.
     * - Otherwise -> stops any active audio and starts fresh from chunk 0.
     */
    fun toggleMessagePlayback(
        messageId: String,
        rawText: String,
        settings: VoiceSettings,
        stylePreset: VoiceStylePreset? = null,
        onNotice: (String) -> Unit = {}
    ) {
        val current = _playbackState.value
        if (current.messageId == messageId) {
            when (current.status) {
                VoicePlaybackStatus.PLAYING -> {
                    pause()
                    return
                }
                VoicePlaybackStatus.PAUSED -> {
                    resume(settings, onNotice)
                    return
                }
                VoicePlaybackStatus.LOADING -> {
                    stop()
                    return
                }
                VoicePlaybackStatus.IDLE, VoicePlaybackStatus.ERROR -> Unit
            }
        }
        speakMessage(
            messageId = messageId,
            rawText = rawText,
            settings = settings,
            stylePreset = stylePreset,
            onNotice = onNotice
        )
    }

    fun speakMessage(
        messageId: String,
        rawText: String,
        settings: VoiceSettings,
        stylePreset: VoiceStylePreset? = null,
        onCompleted: (() -> Unit)? = null,
        onNotice: (String) -> Unit = {}
    ) {
        val cleanText = stripMarkdownForSpeech(rawText)
        if (cleanText.isBlank()) {
            onNotice("Is message mein padhne layak text nahi hai.")
            onCompleted?.invoke()
            return
        }

        // Always stop any previous audio first so nothing overlaps
        stop()

        val maxChunkLen = if (settings.engine == VoiceEngine.ANDROID_NATIVE) 320 else 440
        val chunks = splitIntoNaturalChunks(cleanText, maxChunkLen)
        if (chunks.isEmpty()) {
            onCompleted?.invoke()
            return
        }

        sessionGeneration++
        val generation = sessionGeneration
        sessionMessageId = messageId
        sessionChunks = chunks
        sessionChunkIndex = 0
        sessionSettings = settings
        sessionStylePreset = stylePreset
        sessionOnCompleted = onCompleted
        forceAndroidBackupForSession = (settings.engine == VoiceEngine.ANDROID_NATIVE)

        playChunkAt(index = 0, generation = generation, onNotice = onNotice)
    }

    fun previewStyle(
        stylePreset: VoiceStylePreset,
        settings: VoiceSettings,
        onNotice: (String) -> Unit = {}
    ) {
        val previewId = "preview_${stylePreset.id}"
        val current = _playbackState.value
        if (current.messageId == previewId &&
            (current.status == VoicePlaybackStatus.PLAYING || current.status == VoicePlaybackStatus.LOADING)
        ) {
            stop()
            return
        }
        val line = if (stylePreset.gender == VoiceGender.MALE) {
            "नमस्ते! मैं ${stylePreset.name} स्टाइल में बोल रहा हूँ। कैसा लगा मेरा अंदाज़?"
        } else {
            "नमस्ते! मैं ${stylePreset.name} स्टाइल में बोल रही हूँ। कैसी लगी मेरी आवाज़?"
        }
        speakMessage(
            messageId = previewId,
            rawText = line,
            settings = settings.copy(gender = stylePreset.gender),
            stylePreset = stylePreset,
            onNotice = onNotice
        )
    }

    fun testVoice(
        settings: VoiceSettings,
        stylePreset: VoiceStylePreset? = null,
        onNotice: (String) -> Unit = {}
    ) {
        val current = _playbackState.value
        if (current.messageId == TEST_VOICE_MESSAGE_ID &&
            (current.status == VoicePlaybackStatus.PLAYING || current.status == VoicePlaybackStatus.LOADING)
        ) {
            stop()
            return
        }
        val sample = if (settings.gender == VoiceGender.MALE) {
            HINDI_MALE_TEST_SAMPLE
        } else {
            HINDI_FEMALE_TEST_SAMPLE
        }
        speakMessage(
            messageId = TEST_VOICE_MESSAGE_ID,
            rawText = sample,
            settings = settings,
            stylePreset = stylePreset,
            onNotice = onNotice
        )
    }

    fun pause() {
        val current = _playbackState.value
        if (current.status != VoicePlaybackStatus.PLAYING &&
            current.status != VoicePlaybackStatus.LOADING
        ) return

        val player = mediaPlayer
        if (current.activeEngine == ActiveTtsEngine.GEMINI && player != null) {
            runCatching {
                if (player.isPlaying) {
                    player.pause()
                }
            }
            _playbackState.value = current.copy(status = VoicePlaybackStatus.PAUSED)
            return
        }

        // For Android TTS or during Gemini synthesis: cancel current call and remember chunk index
        sessionGeneration++
        playbackJob?.cancel()
        playbackJob = null
        speechHelper.stopSpeaking()
        _playbackState.value = current.copy(status = VoicePlaybackStatus.PAUSED)
    }

    fun resume(settings: VoiceSettings? = null, onNotice: (String) -> Unit = {}) {
        val current = _playbackState.value
        if (current.status != VoicePlaybackStatus.PAUSED) return
        if (settings != null) sessionSettings = settings

        val player = mediaPlayer
        if (current.activeEngine == ActiveTtsEngine.GEMINI && player != null) {
            val started = runCatching {
                applyPlaybackSpeed(player, sessionSettings.speed)
                player.start()
                true
            }.getOrDefault(false)
            if (started) {
                _playbackState.value = current.copy(status = VoicePlaybackStatus.PLAYING)
                return
            }
        }

        // Resume from current chunk index
        if (sessionChunks.isNotEmpty() && sessionChunkIndex in sessionChunks.indices) {
            sessionGeneration++
            playChunkAt(sessionChunkIndex, sessionGeneration, onNotice)
        } else {
            stop()
        }
    }

    fun applyLiveSpeed(speed: VoiceSpeed) {
        sessionSettings = sessionSettings.copy(speed = speed)
        val player = mediaPlayer
        if (_playbackState.value.activeEngine == ActiveTtsEngine.GEMINI && player != null) {
            runCatching {
                applyPlaybackSpeed(player, speed)
            }
        }
    }

    fun applyLiveVolume(volumePercent: Int) {
        val clamped = volumePercent.coerceIn(50, 200)
        sessionSettings = sessionSettings.copy(volumePercent = clamped)
        val player = mediaPlayer
        if (_playbackState.value.activeEngine == ActiveTtsEngine.GEMINI && player != null) {
            applyPlayerVolumeAndBoost(player, clamped)
        }
    }

    fun boostDeviceMediaVolumeToMax() {
        runCatching {
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, maxVol, AudioManager.FLAG_SHOW_UI)
        }
    }

    fun stop(invokeCallback: Boolean = false) {
        val cb = if (invokeCallback) sessionOnCompleted else null
        sessionGeneration++
        playbackJob?.cancel()
        playbackJob = null
        speechHelper.stopSpeaking()
        releaseMediaPlayer()
        sessionChunks = emptyList()
        sessionChunkIndex = 0
        sessionMessageId = null
        sessionStylePreset = null
        sessionOnCompleted = null
        forceAndroidBackupForSession = false
        _playbackState.value = VoicePlaybackState()
        cb?.invoke()
    }

    fun release() {
        stop()
        geminiTts.clearCachedAudio()
        speechHelper.release()
    }

    private fun playChunkAt(
        index: Int,
        generation: Long,
        onNotice: (String) -> Unit
    ) {
        if (generation != sessionGeneration) return
        if (index !in sessionChunks.indices) {
            stop()
            return
        }

        sessionChunkIndex = index
        val chunkText = sessionChunks[index]
        val settings = sessionSettings
        val messageId = sessionMessageId ?: return

        val shouldUseAndroid = forceAndroidBackupForSession ||
            settings.engine == VoiceEngine.ANDROID_NATIVE

        if (shouldUseAndroid) {
            playChunkWithAndroidTts(
                messageId = messageId,
                chunkText = chunkText,
                index = index,
                generation = generation,
                usedBackup = settings.engine != VoiceEngine.ANDROID_NATIVE,
                onNotice = onNotice
            )
            return
        }

        // Primary: Gemini TTS via Firebase AI Logic (no API key needed)
        releaseMediaPlayer()
        speechHelper.stopSpeaking()

        val preset = sessionStylePreset
        val displayLabel = preset?.let { "${it.name} (${it.geminiVoiceName})" }
            ?: settings.activeVoice.label

        _playbackState.value = VoicePlaybackState(
            status = VoicePlaybackStatus.LOADING,
            messageId = messageId,
            activeEngine = ActiveTtsEngine.GEMINI,
            activeVoiceName = displayLabel,
            activeGender = settings.gender,
            currentChunkIndex = index + 1,
            totalChunks = sessionChunks.size,
            statusMessage = "Gemini ($displayLabel) awaaz bana raha hai...",
            usedBackup = false
        )

        playbackJob?.cancel()
        playbackJob = scope.launch {
            try {
                val result = if (preset != null) {
                    geminiTts.synthesizeStyleToFile(
                        text = chunkText,
                        stylePreset = preset,
                        languageCode = settings.languageCode
                    )
                } else {
                    geminiTts.synthesizeToFile(
                        text = chunkText,
                        voice = settings.activeVoice,
                        gender = settings.gender,
                        languageCode = settings.languageCode
                    )
                }
                if (generation != sessionGeneration) {
                    if (result is GeminiTtsResult.Success) {
                        runCatching { result.audioFile.delete() }
                    }
                    return@launch
                }

                when (result) {
                    is GeminiTtsResult.Success -> {
                        playGeminiAudioFile(
                            file = result.audioFile,
                            messageId = messageId,
                            index = index,
                            generation = generation,
                            onNotice = onNotice
                        )
                    }
                    is GeminiTtsResult.Error -> {
                        handleGeminiFailure(
                            messageId = messageId,
                            chunkText = chunkText,
                            index = index,
                            generation = generation,
                            errorMessage = result.message,
                            onNotice = onNotice
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation != sessionGeneration) return@launch
                handleGeminiFailure(
                    messageId = messageId,
                    chunkText = chunkText,
                    index = index,
                    generation = generation,
                    errorMessage = "Gemini TTS mein problem aayi.",
                    onNotice = onNotice
                )
            }
        }
    }

    private fun handleGeminiFailure(
        messageId: String,
        chunkText: String,
        index: Int,
        generation: Long,
        errorMessage: String,
        onNotice: (String) -> Unit
    ) {
        if (generation != sessionGeneration) return
        val canFallback = sessionSettings.engine == VoiceEngine.GEMINI_AUTO_BACKUP &&
            sessionSettings.backupTtsEnabled

        if (canFallback) {
            forceAndroidBackupForSession = true
            onNotice("$errorMessage Android Hindi backup voice chalu hai.")
            playChunkWithAndroidTts(
                messageId = messageId,
                chunkText = chunkText,
                index = index,
                generation = generation,
                usedBackup = true,
                onNotice = onNotice
            )
        } else {
            val displayLabel = sessionStylePreset?.let { "${it.name} (${it.geminiVoiceName})" }
                ?: sessionSettings.activeVoice.label
            _playbackState.value = VoicePlaybackState(
                status = VoicePlaybackStatus.ERROR,
                messageId = messageId,
                activeEngine = ActiveTtsEngine.GEMINI,
                activeVoiceName = displayLabel,
                activeGender = sessionSettings.gender,
                currentChunkIndex = index + 1,
                totalChunks = sessionChunks.size,
                statusMessage = errorMessage,
                usedBackup = false
            )
            onNotice(errorMessage)
        }
    }

    private fun playGeminiAudioFile(
        file: File,
        messageId: String,
        index: Int,
        generation: Long,
        onNotice: (String) -> Unit
    ) {
        releaseMediaPlayer()
        speechHelper.stopSpeaking() // Strict mutual exclusion
        currentTempFile = file

        val player = MediaPlayer()
        mediaPlayer = player

        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            applyPlayerVolumeAndBoost(player, sessionSettings.volumePercent)
            player.setDataSource(file.absolutePath)
            player.setOnPreparedListener { mp ->
                if (generation != sessionGeneration) {
                    releaseMediaPlayer()
                    return@setOnPreparedListener
                }
                applyPlaybackSpeed(mp, sessionSettings.speed)
                applyPlayerVolumeAndBoost(mp, sessionSettings.volumePercent)
                mp.start()
                val displayLabel = sessionStylePreset?.let { "${it.name} (${it.geminiVoiceName})" }
                    ?: sessionSettings.activeVoice.label
                _playbackState.value = VoicePlaybackState(
                    status = VoicePlaybackStatus.PLAYING,
                    messageId = messageId,
                    activeEngine = ActiveTtsEngine.GEMINI,
                    activeVoiceName = displayLabel,
                    activeGender = sessionSettings.gender,
                    currentChunkIndex = index + 1,
                    totalChunks = sessionChunks.size,
                    statusMessage = null,
                    usedBackup = false
                )
            }
            player.setOnCompletionListener {
                if (generation != sessionGeneration) return@setOnCompletionListener
                releaseMediaPlayer()
                val next = index + 1
                if (next < sessionChunks.size) {
                    playChunkAt(next, generation, onNotice)
                } else {
                    stop(invokeCallback = true)
                }
            }
            player.setOnErrorListener { _, _, _ ->
                if (generation != sessionGeneration) return@setOnErrorListener true
                releaseMediaPlayer()
                handleGeminiFailure(
                    messageId = messageId,
                    chunkText = sessionChunks.getOrNull(index).orEmpty(),
                    index = index,
                    generation = generation,
                    errorMessage = "Audio play karne mein error aaya.",
                    onNotice = onNotice
                )
                true
            }
            player.prepareAsync()
        } catch (e: Exception) {
            releaseMediaPlayer()
            handleGeminiFailure(
                messageId = messageId,
                chunkText = sessionChunks.getOrNull(index).orEmpty(),
                index = index,
                generation = generation,
                errorMessage = "Audio player start nahi ho paya.",
                onNotice = onNotice
            )
        }
    }

    private fun playChunkWithAndroidTts(
        messageId: String,
        chunkText: String,
        index: Int,
        generation: Long,
        usedBackup: Boolean,
        onNotice: (String) -> Unit
    ) {
        releaseMediaPlayer() // Strict mutual exclusion

        val voiceLabel = if (usedBackup) "Android Backup" else "Android Hindi"
        _playbackState.value = VoicePlaybackState(
            status = VoicePlaybackStatus.PLAYING,
            messageId = messageId,
            activeEngine = ActiveTtsEngine.ANDROID,
            activeVoiceName = voiceLabel,
            activeGender = sessionSettings.gender,
            currentChunkIndex = index + 1,
            totalChunks = sessionChunks.size,
            statusMessage = if (usedBackup) "Android Hindi backup voice" else null,
            usedBackup = usedBackup
        )

        val preset = sessionStylePreset
        val pitch = preset?.androidPitch ?: sessionSettings.androidPitch
        val rateMultiplier = preset?.speedMultiplier ?: 1.0f
        val effectiveAndroidRate = (sessionSettings.speed.androidSpeechRate * rateMultiplier)
            .coerceIn(0.30f, 1.15f)

        val effectiveAndroidVolume = (sessionSettings.volumePercent / 100f).coerceIn(0.4f, 1.0f)
        val utteranceId = "${messageId}_chunk_$index"
        speechHelper.speakChunk(
            utteranceId = utteranceId,
            text = chunkText,
            gender = sessionSettings.gender,
            speechRate = effectiveAndroidRate,
            pitch = pitch,
            volume = effectiveAndroidVolume,
            callbacks = object : ChetiSpeechHelper.UtteranceCallbacks {
                override fun onStart(utteranceId: String) {
                    // Already marked PLAYING
                }

                override fun onDone(utteranceId: String) {
                    if (generation != sessionGeneration) return
                    val next = index + 1
                    if (next < sessionChunks.size) {
                        playChunkAt(next, generation, onNotice)
                    } else {
                        stop(invokeCallback = true)
                    }
                }

                override fun onError(utteranceId: String, reason: String) {
                    if (generation != sessionGeneration) return
                    _playbackState.value = VoicePlaybackState(
                        status = VoicePlaybackStatus.ERROR,
                        messageId = messageId,
                        activeEngine = ActiveTtsEngine.ANDROID,
                        activeVoiceName = voiceLabel,
                        activeGender = sessionSettings.gender,
                        currentChunkIndex = index + 1,
                        totalChunks = sessionChunks.size,
                        statusMessage = reason,
                        usedBackup = usedBackup
                    )
                    onNotice(reason)
                }
            }
        )
    }

    private fun applyPlaybackSpeed(player: MediaPlayer, speed: VoiceSpeed) {
        val styleMult = sessionStylePreset?.speedMultiplier ?: 1.0f
        val targetRate = (speed.geminiPlaybackRate * styleMult).coerceIn(0.65f, 1.45f)
        runCatching {
            val params: PlaybackParams = player.playbackParams ?: PlaybackParams()
            params.setSpeed(targetRate)
            player.playbackParams = params
        }
    }

    private fun applyPlayerVolumeAndBoost(player: MediaPlayer, volumePercent: Int) {
        val clamped = volumePercent.coerceIn(50, 200)
        val baseGain = (clamped / 100f).coerceIn(0.5f, 1.0f)
        runCatching { player.setVolume(baseGain, baseGain) }

        val boostPercent = (clamped - 100).coerceAtLeast(0)
        val gainMb = (boostPercent * 12).coerceIn(0, 1200) // Up to +12 dB clear boost
        runCatching {
            val sessionId = player.audioSessionId
            if (sessionId > 0) {
                val enhancer = loudnessEnhancer ?: LoudnessEnhancer(sessionId).also {
                    loudnessEnhancer = it
                }
                enhancer.setTargetGain(gainMb)
                enhancer.enabled = gainMb > 0
            }
        }
    }

    private fun releaseMediaPlayer() {
        runCatching {
            loudnessEnhancer?.enabled = false
            loudnessEnhancer?.release()
        }
        loudnessEnhancer = null
        runCatching { mediaPlayer?.setOnCompletionListener(null) }
        runCatching { mediaPlayer?.setOnPreparedListener(null) }
        runCatching { mediaPlayer?.setOnErrorListener(null) }
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        runCatching { currentTempFile?.delete() }
        currentTempFile = null
    }

    private fun stripMarkdownForSpeech(input: String): String {
        return input
            .replace(Regex("```[\\s\\S]*?```"), " code block. ")
            .replace(Regex("`([^`]+)`"), "$1")
            .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
            .replace(Regex("https?://\\S+"), "")
            .replace(Regex("[#*_~>|]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun splitIntoNaturalChunks(text: String, maxChunkChars: Int): List<String> {
        if (text.length <= maxChunkChars) return listOf(text)

        val sentences = text
            .split(Regex("(?<=[।.!?\\n])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val result = mutableListOf<String>()
        val current = StringBuilder()

        for (sentence in sentences) {
            if (sentence.length > maxChunkChars) {
                if (current.isNotEmpty()) {
                    result.add(current.toString().trim())
                    current.clear()
                }
                // Break ultra-long sentence on commas/spaces
                var remaining = sentence
                while (remaining.length > maxChunkChars) {
                    val splitAt = remaining.lastIndexOf(',', maxChunkChars)
                        .takeIf { it > maxChunkChars / 2 }
                        ?: remaining.lastIndexOf(' ', maxChunkChars)
                            .takeIf { it > 0 }
                        ?: maxChunkChars
                    result.add(remaining.substring(0, splitAt).trim())
                    remaining = remaining.substring(splitAt).trim()
                }
                if (remaining.isNotEmpty()) current.append(remaining)
            } else if (current.isEmpty()) {
                current.append(sentence)
            } else if (current.length + 1 + sentence.length <= maxChunkChars) {
                current.append(' ').append(sentence)
            } else {
                result.add(current.toString().trim())
                current.clear()
                current.append(sentence)
            }
        }
        if (current.isNotEmpty()) result.add(current.toString().trim())
        return result
    }

    companion object {
        const val TEST_VOICE_MESSAGE_ID = "__cheti_voice_test__"
        const val HINDI_FEMALE_TEST_SAMPLE =
            "नमस्ते! मैं चेती एआई हूँ। मेरी आवाज़ अब हिन्दी में तैयार है। आज मैं आपकी क्या मदद कर सकती हूँ?"
        const val HINDI_MALE_TEST_SAMPLE =
            "नमस्ते! मैं चेती एआई हूँ। मेरी पुरुष हिन्दी आवाज़ अब तैयार है। बताइए, आज मैं आपकी क्या मदद कर सकता हूँ?"
    }
}
