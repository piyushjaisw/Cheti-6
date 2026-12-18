package com.example.data.util

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice as AndroidTtsVoice
import com.example.data.model.AndroidVoiceInfo
import com.example.data.model.VoiceGender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Handles:
 * 1. Speech-to-Text mic input via Android SpeechRecognizer.
 * 2. Android Native Text-to-Speech (Backup & Offline Hindi Female Voice engine)
 *    with default `hi-IN`, speech rate `0.46`, pitch `1.10`, volume `1.0`,
 *    best Hindi female voice selection, and voice availability reporting.
 */
class ChetiSpeechHelper(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsInitializing = false
    private val pendingReadyCallbacks = mutableListOf<() -> Unit>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var recognitionSessionId: Long = 0L
    private var lastPartialText: String = ""
    private var resultDeliveredForSession: Boolean = false

    private var currentUtteranceCallback: UtteranceCallbacks? = null

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _micRmsLevel = MutableStateFlow(0f)
    val micRmsLevel: StateFlow<Float> = _micRmsLevel.asStateFlow()

    private val _androidVoiceInfo = MutableStateFlow(AndroidVoiceInfo())
    val androidVoiceInfo: StateFlow<AndroidVoiceInfo> = _androidVoiceInfo.asStateFlow()

    interface UtteranceCallbacks {
        fun onStart(utteranceId: String)
        fun onDone(utteranceId: String)
        fun onError(utteranceId: String, reason: String)
    }

    private var lastProbedGender: VoiceGender = VoiceGender.FEMALE

    /** Lazily checks device Hindi TTS availability for the requested gender. */
    fun probeAndroidVoices(gender: VoiceGender = lastProbedGender) {
        lastProbedGender = gender
        ensureTtsInitialized(onReady = {
            inspectAndSelectBestHindiVoice(tts, gender)
        }, onFailed = {
            _androidVoiceInfo.value = AndroidVoiceInfo(
                initialized = true,
                available = false,
                hindiAvailable = false,
                preferredGenderAvailable = false,
                gender = gender,
                selectedVoiceName = "Unavailable",
                statusLabel = "Is device par Android TTS available nahi hai."
            )
        })
    }

    private fun ensureTtsInitialized(
        onReady: () -> Unit,
        onFailed: (() -> Unit)? = null
    ) {
        if (ttsReady && tts != null) {
            onReady()
            return
        }
        pendingReadyCallbacks.add(onReady)
        if (ttsInitializing) return
        ttsInitializing = true
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsInitializing = false
            ttsReady = (status == TextToSpeech.SUCCESS)
            val engine = tts
            engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    if (utteranceId != null) {
                        currentUtteranceCallback?.onStart(utteranceId)
                    }
                }

                override fun onDone(utteranceId: String?) {
                    if (_speakingMessageId.value == utteranceId) {
                        _speakingMessageId.value = null
                    }
                    if (utteranceId != null) {
                        currentUtteranceCallback?.onDone(utteranceId)
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (_speakingMessageId.value == utteranceId) {
                        _speakingMessageId.value = null
                    }
                    if (utteranceId != null) {
                        currentUtteranceCallback?.onError(utteranceId, "Android TTS playback error.")
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (_speakingMessageId.value == utteranceId) {
                        _speakingMessageId.value = null
                    }
                    if (utteranceId != null) {
                        currentUtteranceCallback?.onError(
                            utteranceId,
                            "Android TTS error ($errorCode)."
                        )
                    }
                }
            })

            val callbacks = pendingReadyCallbacks.toList()
            pendingReadyCallbacks.clear()
            if (ttsReady && engine != null) {
                runCatching {
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                }
                inspectAndSelectBestHindiVoice(engine, lastProbedGender)
                callbacks.forEach { it.invoke() }
            } else {
                _speakingMessageId.value = null
                _androidVoiceInfo.value = AndroidVoiceInfo(
                    initialized = true,
                    available = false,
                    hindiAvailable = false,
                    preferredGenderAvailable = false,
                    gender = lastProbedGender,
                    selectedVoiceName = "Unavailable",
                    statusLabel = "Android TTS start nahi ho paya."
                )
                onFailed?.invoke()
                currentUtteranceCallback?.onError("", "Android TTS available nahi hai.")
            }
        }
    }

    /**
     * Selects the best installed Hindi (hi-IN) voice matching the requested gender.
     * Falls back cleanly to any installed Hindi voice, then Indian English.
     */
    private fun inspectAndSelectBestHindiVoice(
        engine: TextToSpeech?,
        gender: VoiceGender
    ): AndroidVoiceInfo {
        if (engine == null) {
            return AndroidVoiceInfo(
                initialized = true,
                available = false,
                gender = gender,
                statusLabel = "Android TTS unavailable hai."
            )
        }

        val hiIn = Locale.forLanguageTag("hi-IN")
        val hiAvail = engine.isLanguageAvailable(hiIn)
        val hindiSupported = hiAvail >= TextToSpeech.LANG_AVAILABLE

        val voices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        val hindiVoices = voices.filter { v ->
            val lang = v.locale?.language.orEmpty().lowercase(Locale.ROOT)
            lang == "hi"
        }

        val bestPreferredHindi = hindiVoices
            .filter { voiceMatchesGender(it, gender) }
            .maxByOrNull { scoreVoiceQuality(it, preferIndia = true, gender = gender) }

        val bestAnyHindi = bestPreferredHindi
            ?: hindiVoices.maxByOrNull { scoreVoiceQuality(it, preferIndia = true, gender = gender) }

        val chosen = bestAnyHindi ?: voices
            .filter { it.locale?.language.equals("en", ignoreCase = true) }
            .maxByOrNull { scoreVoiceQuality(it, preferIndia = true, gender = gender) }

        if (chosen != null) {
            runCatching { engine.voice = chosen }
        } else if (hindiSupported) {
            runCatching { engine.language = hiIn }
        } else {
            runCatching { engine.language = Locale.forLanguageTag("en-IN") }
        }

        val genderWord = if (gender == VoiceGender.MALE) "male" else "female"
        val info = when {
            bestPreferredHindi != null -> AndroidVoiceInfo(
                initialized = true,
                available = true,
                hindiAvailable = true,
                preferredGenderAvailable = true,
                gender = gender,
                selectedVoiceName = prettifyVoiceName(bestPreferredHindi),
                statusLabel = "Hindi $genderWord voice ready hai (${prettifyVoiceName(bestPreferredHindi)})"
            )
            bestAnyHindi != null || hindiSupported -> {
                val label = bestAnyHindi?.let { prettifyVoiceName(it) } ?: "Hindi (hi-IN)"
                AndroidVoiceInfo(
                    initialized = true,
                    available = true,
                    hindiAvailable = true,
                    preferredGenderAvailable = false,
                    gender = gender,
                    selectedVoiceName = label,
                    statusLabel = "Hindi voice ready hai ($genderWord pitch tuning active hai)"
                )
            }
            else -> AndroidVoiceInfo(
                initialized = true,
                available = true,
                hindiAvailable = false,
                preferredGenderAvailable = false,
                gender = gender,
                selectedVoiceName = chosen?.let { prettifyVoiceName(it) } ?: "Default",
                statusLabel = "Hindi voice pack missing hai — English backup use hoga"
            )
        }
        _androidVoiceInfo.value = info
        return info
    }

    private fun voiceMatchesGender(voice: AndroidTtsVoice, gender: VoiceGender): Boolean {
        val name = voice.name.lowercase(Locale.ROOT)
        return if (gender == VoiceGender.MALE) {
            if (name.contains("female") || name.contains("woman") || name.contains("girl")) {
                return false
            }
            val maleHints = listOf(
                "male", "man", "boy",
                "hi-in-x-hic", "hi-in-x-hig", "hi-in-x-hie-male",
                "hi-in-x-hib", "hin-ind-x-him", "hemant", "rishi", "prabhat", "madhur"
            )
            maleHints.any { hint -> name.contains(hint) }
        } else {
            if (name.contains("male") && !name.contains("female")) return false
            if (name.contains("hi-in-x-hic") || name.contains("hie-male")) return false
            val femaleHints = listOf(
                "female", "woman", "girl",
                "hi-in-x-hia", "hi-in-x-hid", "hi-in-x-hif", "hi-in-x-hie",
                "lekha", "aditi", "kajal", "neelima", "tara", "swara", "kalpana"
            )
            femaleHints.any { hint -> name.contains(hint) }
        }
    }

    private fun scoreVoiceQuality(
        voice: AndroidTtsVoice,
        preferIndia: Boolean,
        gender: VoiceGender
    ): Int {
        var score = voice.quality
        if (preferIndia && voice.locale?.country.equals("IN", ignoreCase = true)) score += 300
        if (!voice.isNetworkConnectionRequired) score += 120
        val lower = voice.name.lowercase(Locale.ROOT)
        if (gender == VoiceGender.MALE && lower.contains("male") && !lower.contains("female")) score += 200
        if (gender == VoiceGender.FEMALE && lower.contains("female")) score += 200
        if (lower.contains("wavenet") || lower.contains("neural") || lower.contains("hd")) score += 80
        return score
    }

    private fun prettifyVoiceName(voice: AndroidTtsVoice): String {
        val tag = "${voice.locale?.language.orEmpty()}-${voice.locale?.country.orEmpty()}".trim('-')
        val offline = if (voice.isNetworkConnectionRequired) "Online" else "Offline"
        val clean = voice.name
            .replace("-local", "")
            .replace("-network", "")
            .replace("_", " ")
        return "$clean ($tag • $offline)"
    }

    /**
     * Speaks a single chunk with Android Native TTS configured for natural
     * Hindi (India) tone: default speechRate 0.46, volume 1.0,
     * pitch 0.90 (Male) or 1.10 (Female).
     */
    fun speakChunk(
        utteranceId: String,
        text: String,
        gender: VoiceGender = VoiceGender.FEMALE,
        speechRate: Float = DEFAULT_ANDROID_SPEECH_RATE,
        pitch: Float = gender.androidPitch,
        volume: Float = DEFAULT_ANDROID_VOLUME,
        callbacks: UtteranceCallbacks
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            callbacks.onDone(utteranceId)
            return
        }
        lastProbedGender = gender
        currentUtteranceCallback = callbacks
        ensureTtsInitialized(
            onReady = {
                val engine = tts ?: run {
                    callbacks.onError(utteranceId, "Android TTS unavailable hai.")
                    return@ensureTtsInitialized
                }
                inspectAndSelectBestHindiVoice(engine, gender)
                engine.setSpeechRate(speechRate.coerceIn(0.25f, 1.5f))
                engine.setPitch(pitch.coerceIn(0.75f, 1.4f))

                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1.0f))
                }
                _speakingMessageId.value = utteranceId
                engine.stop()
                val result = engine.speak(
                    cleanText.take(3800),
                    TextToSpeech.QUEUE_FLUSH,
                    params,
                    utteranceId
                )
                if (result == TextToSpeech.ERROR) {
                    _speakingMessageId.value = null
                    callbacks.onError(utteranceId, "Android TTS bolne mein fail hua.")
                }
            },
            onFailed = {
                callbacks.onError(utteranceId, "Is device par Android TTS available nahi hai.")
            }
        )
    }

    fun stopSpeaking() {
        pendingReadyCallbacks.clear()
        currentUtteranceCallback = null
        runCatching { tts?.stop() }
        _speakingMessageId.value = null
    }

    fun startListening(
        preferHindi: Boolean,
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onPartialResult: ((String) -> Unit)? = null
    ) {
        val runStart: () -> Unit = {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onError("Is device par voice recognition available nahi hai.")
            } else {
                destroyRecognizerInternal()
                val sessionId = ++recognitionSessionId
                lastPartialText = ""
                resultDeliveredForSession = false
                _partialTranscript.value = ""
                _micRmsLevel.value = 0f
                _isListening.value = true

                val recognizer = runCatching {
                    SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
                }.getOrNull()

                if (recognizer == null) {
                    _isListening.value = false
                    onError("Mic service start nahi ho payi. Dobara try karo.")
                } else {
                    speechRecognizer = recognizer
                    recognizer.setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            if (sessionId != recognitionSessionId) return
                            _isListening.value = true
                        }

                        override fun onBeginningOfSpeech() {}

                        override fun onRmsChanged(rmsdB: Float) {
                            if (sessionId != recognitionSessionId) return
                            // Normalize typical SpeechRecognizer range (-2f..10f) to 0f..1f
                            _micRmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        }

                        override fun onBufferReceived(buffer: ByteArray?) {}

                        override fun onEndOfSpeech() {
                            if (sessionId != recognitionSessionId) return
                            _micRmsLevel.value = 0f
                            // Keep _isListening true briefly until onResults/onError finalizes
                        }

                        override fun onError(error: Int) {
                            if (sessionId != recognitionSessionId) return
                            _isListening.value = false
                            _micRmsLevel.value = 0f
                            val rescued = lastPartialText.trim()
                            lastPartialText = ""
                            _partialTranscript.value = ""

                            // Rescue partial speech if Google returned NO_MATCH/TIMEOUT after hearing words
                            if (!resultDeliveredForSession &&
                                rescued.isNotEmpty() &&
                                (error == SpeechRecognizer.ERROR_NO_MATCH ||
                                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                            ) {
                                resultDeliveredForSession = true
                                destroyRecognizerInternal()
                                onResult(rescued)
                                return
                            }

                            destroyRecognizerInternal()
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_NO_MATCH ->
                                    "Awaaz clear nahi suni. Mic ke paas bolkar dobara try karo."
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                    "Kuch sunai nahi diya. Bolo tab mic active ho."
                                SpeechRecognizer.ERROR_AUDIO ->
                                    "Mic busy hai ya audio error aaya. Dobara try karo."
                                SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                                    "Voice service busy hai. Ek second baad dobara bolo."
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                    "Mic permission dena zaroori hai."
                                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                    "Internet slow ya band hai. Connection check karo."
                                SpeechRecognizer.ERROR_CLIENT ->
                                    ""
                                else -> "Voice input band ho gaya. Dobara try karo."
                            }
                            if (msg.isNotEmpty()) {
                                onError(msg)
                            }
                        }

                        override fun onResults(results: Bundle?) {
                            if (sessionId != recognitionSessionId) return
                            _isListening.value = false
                            _micRmsLevel.value = 0f
                            val candidates = results
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                .orEmpty()
                            val best = candidates.firstOrNull { !it.isNullOrBlank() }?.trim()
                                ?: lastPartialText.trim()
                            lastPartialText = ""
                            _partialTranscript.value = ""
                            destroyRecognizerInternal()

                            if (!resultDeliveredForSession && best.isNotEmpty()) {
                                resultDeliveredForSession = true
                                onResult(best)
                            } else if (!resultDeliveredForSession) {
                                onError("Awaaz clear nahi suni. Dobara bolo.")
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            if (sessionId != recognitionSessionId) return
                            val text = partialResults
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull { !it.isNullOrBlank() }
                                ?.trim()
                                .orEmpty()
                            if (text.isNotEmpty()) {
                                lastPartialText = text
                                _partialTranscript.value = text
                                onPartialResult?.invoke(text)
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })

                    val primaryLocale = if (preferHindi) "hi-IN" else "en-IN"
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                        )
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, primaryLocale)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, primaryLocale)
                        putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
                        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                        putExtra(
                            RecognizerIntent.EXTRA_CALLING_PACKAGE,
                            context.applicationContext.packageName
                        )
                        // Give users comfortable pauses while speaking Hindi/Hinglish sentences
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L)
                        putExtra(
                            RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                            1800L
                        )
                        putExtra(
                            RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                            2200L
                        )
                    }
                    runCatching {
                        recognizer.startListening(intent)
                    }.onFailure {
                        _isListening.value = false
                        destroyRecognizerInternal()
                        onError("Mic start nahi ho paya. Dobara try karo.")
                    }
                }
            }
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            runStart()
        } else {
            mainHandler.post(runStart)
        }
    }

    fun stopListening() {
        val runStop = {
            recognitionSessionId++
            lastPartialText = ""
            resultDeliveredForSession = false
            destroyRecognizerInternal()
            _isListening.value = false
            _partialTranscript.value = ""
            _micRmsLevel.value = 0f
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runStop()
        } else {
            mainHandler.post(runStop)
        }
    }

    private fun destroyRecognizerInternal() {
        val old = speechRecognizer
        speechRecognizer = null
        if (old != null) {
            runCatching { old.setRecognitionListener(null) }
            runCatching { old.cancel() }
            runCatching { old.destroy() }
        }
    }

    fun release() {
        stopListening()
        stopSpeaking()
        runCatching { tts?.shutdown() }
        tts = null
        ttsReady = false
    }

    companion object {
        const val DEFAULT_ANDROID_SPEECH_RATE = 0.46f
        const val DEFAULT_ANDROID_PITCH = 1.10f
        const val DEFAULT_ANDROID_VOLUME = 1.0f
    }
}
