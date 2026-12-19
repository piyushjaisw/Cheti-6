package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CompanionStore
import com.example.data.local.CreatorDraft
import com.example.data.local.CreatorDraftStore
import com.example.data.local.DailyItemType
import com.example.data.local.DailyLifeItem
import com.example.data.local.DailyLifeStore
import com.example.data.local.LearningProgress
import com.example.data.local.SettingsStore
import com.example.data.local.UsageQuotaStore
import com.example.data.model.AiExpert
import com.example.data.model.AppSettings
import com.example.data.model.AttachmentItem
import com.example.data.model.ChatMessage
import com.example.data.model.ChatPersona
import com.example.data.model.ChatSession
import com.example.data.model.AndroidVoiceInfo
import com.example.data.model.CompanionSettings
import com.example.data.model.DetectedMood
import com.example.data.model.GeminiModel
import com.example.data.model.GeminiVoice
import com.example.data.model.GroundingSource
import com.example.data.model.LiveVoicePhase
import com.example.data.model.MemoryItem
import com.example.data.model.MessageRole
import com.example.data.model.VoiceEngine
import com.example.data.model.VoiceGender
import com.example.data.model.VoicePlaybackState
import com.example.data.model.VoiceSettings
import com.example.data.model.VoiceSpeed
import com.example.data.model.VoiceStylePreset
import com.example.data.model.BillingCycle
import com.example.data.model.PaywallReason
import com.example.data.model.SubscriptionState
import com.example.data.model.UsageQuotaState
import com.example.data.remote.CreateSubscriptionResult
import com.example.data.remote.FirestoreChatRepository
import com.example.data.remote.FreeImageClient
import com.example.data.remote.GeminiImageClient
import com.example.data.remote.GeminiStreamResult
import com.example.data.remote.GeminiStreamingClient
import com.example.data.remote.ImageGenResult
import com.example.data.remote.ImageStylePreset
import com.example.data.remote.SubscriptionRepository
import com.example.data.remote.VerifySubscriptionResult
import com.example.data.util.AttachmentHelper
import com.example.data.util.AttachmentLoadResult
import com.example.data.util.ChetiSpeechHelper
import com.example.data.util.ChetiVoiceManager
import com.example.data.util.ConnectivityMonitor
import com.example.data.util.DeviceStatusSnapshot
import com.example.data.util.ImageStorageHelper
import com.example.data.util.MemoryCandidate
import com.example.data.util.MoodAndCommandEngine
import com.example.data.util.PhoneAssistantHelper
import com.example.data.util.RazorpayPaymentBridge
import com.example.data.util.RazorpayPaymentEvent
import com.example.data.util.SpecialVoiceCommand
import com.example.data.util.TaskReminderScheduler
import com.example.ui.components.CreatorModule
import com.example.ui.components.InChatSearchFilter
import com.example.ui.components.InChatSearchMatch
import android.app.Activity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class StreamingUiState(
    val isStreaming: Boolean = false,
    val activeChatId: String? = null,
    val messageId: String? = null,
    val partialText: String = "",
    val sources: List<GroundingSource> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class ChetiViewModel(
    private val appContext: Context,
    private val uid: String,
    db: FirebaseFirestore,
    initialDisplayName: String,
    val userEmail: String?,
    val userPhotoUrl: String?
) : ViewModel() {

    private val repository = FirestoreChatRepository(db = db, appContext = appContext, uid = uid)
    private val subscriptionRepository = SubscriptionRepository(db = db, uid = uid)
    private val usageQuotaStore = UsageQuotaStore(appContext, uid)
    private val settingsStore = SettingsStore(appContext)
    private val companionStore = CompanionStore(appContext)
    private val dailyLifeStore = DailyLifeStore(appContext)
    private val creatorDraftStore = CreatorDraftStore(appContext)
    private val phoneAssistant = PhoneAssistantHelper(appContext)
    private val connectivityMonitor = ConnectivityMonitor(appContext)
    private val geminiClient = GeminiStreamingClient()
    private val imageClient = GeminiImageClient()
    private val freeImageClient = FreeImageClient()
    val speechHelper = ChetiSpeechHelper(appContext)
    val voiceManager = ChetiVoiceManager(
        context = appContext,
        scope = viewModelScope,
        speechHelper = speechHelper
    )

    val isOnline: StateFlow<Boolean> = connectivityMonitor.isOnline

    val creatorDrafts: StateFlow<List<CreatorDraft>> = creatorDraftStore.draftsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val dailyLifeItems: StateFlow<List<DailyLifeItem>> = dailyLifeStore.itemsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val learningProgress: StateFlow<LearningProgress> = dailyLifeStore.learningProgressFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = LearningProgress()
        )

    private val _deviceStatus = MutableStateFlow(
        DeviceStatusSnapshot(
            batteryPercent = -1,
            isCharging = false,
            isOnline = true,
            networkLabel = "Checking...",
            flashlightAvailable = false,
            flashlightOn = false
        )
    )
    val deviceStatus: StateFlow<DeviceStatusSnapshot> = _deviceStatus.asStateFlow()

    val voiceSettings: StateFlow<VoiceSettings> = settingsStore.voiceSettingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = VoiceSettings()
        )

    val companionSettings: StateFlow<CompanionSettings> = companionStore.companionSettingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = CompanionSettings()
        )

    val memories: StateFlow<List<MemoryItem>> = companionStore.memoriesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val voicePlaybackState: StateFlow<VoicePlaybackState> = voiceManager.playbackState
    val androidVoiceInfo: StateFlow<AndroidVoiceInfo> = voiceManager.androidVoiceInfo
    val micRmsLevel: StateFlow<Float> = speechHelper.micRmsLevel

    private val _detectedMood = MutableStateFlow(DetectedMood.NEUTRAL)
    val detectedMood: StateFlow<DetectedMood> = _detectedMood.asStateFlow()

    private val _liveVoicePhase = MutableStateFlow(LiveVoicePhase.IDLE)
    val liveVoicePhase: StateFlow<LiveVoicePhase> = _liveVoicePhase.asStateFlow()

    private val _liveUserTranscript = MutableStateFlow("")
    val liveUserTranscript: StateFlow<String> = _liveUserTranscript.asStateFlow()

    private val _liveAiReply = MutableStateFlow("")
    val liveAiReply: StateFlow<String> = _liveAiReply.asStateFlow()

    private val _liveStatusHint = MutableStateFlow("Tap karke bolo")
    val liveStatusHint: StateFlow<String> = _liveStatusHint.asStateFlow()

    private val _showVoiceSettingsSheet = MutableStateFlow(false)
    val showVoiceSettingsSheet: StateFlow<Boolean> = _showVoiceSettingsSheet.asStateFlow()

    private val _showStudioSheet = MutableStateFlow(false)
    val showStudioSheet: StateFlow<Boolean> = _showStudioSheet.asStateFlow()

    private val _showLiveVoiceSheet = MutableStateFlow(false)
    val showLiveVoiceSheet: StateFlow<Boolean> = _showLiveVoiceSheet.asStateFlow()

    private val _showMemorySheet = MutableStateFlow(false)
    val showMemorySheet: StateFlow<Boolean> = _showMemorySheet.asStateFlow()

    private val _showSuperHubSheet = MutableStateFlow(false)
    val showSuperHubSheet: StateFlow<Boolean> = _showSuperHubSheet.asStateFlow()

    private val _showDailyLifeSheet = MutableStateFlow(false)
    val showDailyLifeSheet: StateFlow<Boolean> = _showDailyLifeSheet.asStateFlow()

    private val _showPhoneAssistantSheet = MutableStateFlow(false)
    val showPhoneAssistantSheet: StateFlow<Boolean> = _showPhoneAssistantSheet.asStateFlow()

    private val _showCreatorSheet = MutableStateFlow(false)
    val showCreatorSheet: StateFlow<Boolean> = _showCreatorSheet.asStateFlow()

    private val _showTranslatorSheet = MutableStateFlow(false)
    val showTranslatorSheet: StateFlow<Boolean> = _showTranslatorSheet.asStateFlow()

    private val _showLearningSheet = MutableStateFlow(false)
    val showLearningSheet: StateFlow<Boolean> = _showLearningSheet.asStateFlow()

    private val _creatorLoading = MutableStateFlow(false)
    val creatorLoading: StateFlow<Boolean> = _creatorLoading.asStateFlow()

    private val _creatorOutput = MutableStateFlow("")
    val creatorOutput: StateFlow<String> = _creatorOutput.asStateFlow()

    private val _translatorLoading = MutableStateFlow(false)
    val translatorLoading: StateFlow<Boolean> = _translatorLoading.asStateFlow()

    private val _translatorOutput = MutableStateFlow("")
    val translatorOutput: StateFlow<String> = _translatorOutput.asStateFlow()

    private val _learningLoading = MutableStateFlow(false)
    val learningLoading: StateFlow<Boolean> = _learningLoading.asStateFlow()

    private val _learningOutput = MutableStateFlow("")
    val learningOutput: StateFlow<String> = _learningOutput.asStateFlow()

    private val _handsFreeAutoListen = MutableStateFlow(true)
    val handsFreeAutoListen: StateFlow<Boolean> = _handsFreeAutoListen.asStateFlow()

    private val _pendingMemoryCandidate = MutableStateFlow<MemoryCandidate?>(null)
    val pendingMemoryCandidate: StateFlow<MemoryCandidate?> = _pendingMemoryCandidate.asStateFlow()

    val isBillingConfigured: Boolean get() = subscriptionRepository.isBillingConfigured

    val usageQuota: StateFlow<UsageQuotaState> = usageQuotaStore.quotaFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UsageQuotaState()
        )

    val subscriptionState: StateFlow<SubscriptionState> = subscriptionRepository.observeSubscription()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(SubscriptionState())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SubscriptionState()
        )

    private val _showPaywallSheet = MutableStateFlow(false)
    val showPaywallSheet: StateFlow<Boolean> = _showPaywallSheet.asStateFlow()

    private val _paywallReason = MutableStateFlow(PaywallReason.MANUAL_MANAGE)
    val paywallReason: StateFlow<PaywallReason> = _paywallReason.asStateFlow()

    private val _paywallProcessing = MutableStateFlow(false)
    val paywallProcessing: StateFlow<Boolean> = _paywallProcessing.asStateFlow()

    private val _paywallMessage = MutableStateFlow<String?>(null)
    val paywallMessage: StateFlow<String?> = _paywallMessage.asStateFlow()

    private val _paywallIsError = MutableStateFlow(false)
    val paywallIsError: StateFlow<Boolean> = _paywallIsError.asStateFlow()

    // --- AI Image Generation Studio & Inline Chat Image State ---
    private val _showImageGenSheet = MutableStateFlow(false)
    val showImageGenSheet: StateFlow<Boolean> = _showImageGenSheet.asStateFlow()

    private val _imageGenPrompt = MutableStateFlow("")
    val imageGenPrompt: StateFlow<String> = _imageGenPrompt.asStateFlow()

    private val _imageGenStyle = MutableStateFlow(ImageStylePreset.REALISTIC)
    val imageGenStyle: StateFlow<ImageStylePreset> = _imageGenStyle.asStateFlow()

    private val _imageGenInputPath = MutableStateFlow<String?>(null)
    val imageGenInputPath: StateFlow<String?> = _imageGenInputPath.asStateFlow()

    private val _imageGenOutputAttachment = MutableStateFlow<AttachmentItem?>(null)
    val imageGenOutputAttachment: StateFlow<AttachmentItem?> = _imageGenOutputAttachment.asStateFlow()

    private val _imageGenLoading = MutableStateFlow(false)
    val imageGenLoading: StateFlow<Boolean> = _imageGenLoading.asStateFlow()

    private val _imageGenError = MutableStateFlow<String?>(null)
    val imageGenError: StateFlow<String?> = _imageGenError.asStateFlow()

    private val _isGeneratingImageInChat = MutableStateFlow(false)
    val isGeneratingImageInChat: StateFlow<Boolean> = _isGeneratingImageInChat.asStateFlow()

    private val _imageModeEnabled = MutableStateFlow(false)
    val imageModeEnabled: StateFlow<Boolean> = _imageModeEnabled.asStateFlow()

    private var liveSessionActive = false
    private var liveSessionPaused = false
    private var liveListenJob: Job? = null
    private var liveSilentRetryCount = 0

    private val fallbackName = initialDisplayName.ifBlank { "Dost" }

    init {
        // Populate hardware status off the main thread so initial SurfaceSyncGroup never stalls
        viewModelScope.launch(Dispatchers.IO) {
            _deviceStatus.value = runCatching { phoneAssistant.getDeviceStatus() }
                .getOrElse { _deviceStatus.value }
        }
        viewModelScope.launch {
            RazorpayPaymentBridge.events.collect { event ->
                when (event) {
                    is RazorpayPaymentEvent.Success -> {
                        _paywallProcessing.value = true
                        _paywallIsError.value = false
                        _paywallMessage.value = "Payment verify ho raha hai..."
                        when (val verify = subscriptionRepository.verifySubscription(
                            paymentId = event.paymentId,
                            subscriptionId = event.subscriptionId,
                            signature = event.signature
                        )) {
                            is VerifySubscriptionResult.Verified -> {
                                subscriptionRepository.refreshSubscription()
                                _paywallIsError.value = false
                                _paywallMessage.value = verify.message
                                emitToast(verify.message)
                            }
                            is VerifySubscriptionResult.Failed -> {
                                _paywallIsError.value = true
                                _paywallMessage.value = verify.message
                                emitToast(verify.message)
                            }
                        }
                        _paywallProcessing.value = false
                    }
                    is RazorpayPaymentEvent.Error -> {
                        _paywallProcessing.value = false
                        _paywallIsError.value = !event.cancelled
                        _paywallMessage.value = event.message
                        emitToast(event.message)
                    }
                }
            }
        }
    }

    val settings: StateFlow<AppSettings> = repository.observeSettings(fallbackName)
        .onEach { remote ->
            // Keep local theme cache warm for instant cold-start styling
            settingsStore.saveSettings(remote)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emitToast(firestoreError?.message ?: "Settings sync nahi ho payi.")
            emit(AppSettings(userName = fallbackName))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppSettings(userName = fallbackName)
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val allChats: StateFlow<List<ChatSession>> = repository.observeChats()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emitToast(firestoreError?.message ?: "Chats load nahi ho payi.")
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val filteredChats: StateFlow<List<ChatSession>> = combine(
        allChats,
        _searchQuery
    ) { chats, query ->
        val q = query.trim()
        if (q.isEmpty()) chats
        else chats.filter { it.title.contains(q, ignoreCase = true) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _currentChatId = MutableStateFlow<String?>(null)
    val currentChatId: StateFlow<String?> = _currentChatId.asStateFlow()

    val currentMessages: StateFlow<List<ChatMessage>> = _currentChatId
        .flatMapLatest { chatId ->
            if (chatId == null) flowOf(emptyList())
            else repository.observeMessages(chatId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emitToast(firestoreError?.message ?: "Messages load nahi ho paye.")
                    emit(emptyList())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _composerText = MutableStateFlow("")
    val composerText: StateFlow<String> = _composerText.asStateFlow()

    private val _pendingAttachments = MutableStateFlow<List<AttachmentItem>>(emptyList())
    val pendingAttachments: StateFlow<List<AttachmentItem>> = _pendingAttachments.asStateFlow()

    private val _streamingState = MutableStateFlow(StreamingUiState())
    val streamingState: StateFlow<StreamingUiState> = _streamingState.asStateFlow()

    private val _followUpSuggestions = MutableStateFlow<List<String>>(emptyList())
    val followUpSuggestions: StateFlow<List<String>> = _followUpSuggestions.asStateFlow()

    // In-chat search state
    private val _inChatSearchOpen = MutableStateFlow(false)
    val inChatSearchOpen: StateFlow<Boolean> = _inChatSearchOpen.asStateFlow()

    private val _inChatSearchQuery = MutableStateFlow("")
    val inChatSearchQuery: StateFlow<String> = _inChatSearchQuery.asStateFlow()

    private val _inChatSearchFilter = MutableStateFlow(InChatSearchFilter.ALL)
    val inChatSearchFilter: StateFlow<InChatSearchFilter> = _inChatSearchFilter.asStateFlow()

    val inChatMatchItems: StateFlow<List<InChatSearchMatch>> = combine(
        currentMessages,
        _inChatSearchQuery,
        _inChatSearchFilter
    ) { messages, query, filter ->
        val q = query.trim()
        if (q.isEmpty()) return@combine emptyList()
        messages.mapNotNull { msg ->
            val roleOk = when (filter) {
                InChatSearchFilter.ALL -> true
                InChatSearchFilter.USER -> msg.role == MessageRole.USER
                InChatSearchFilter.AI -> msg.role == MessageRole.MODEL
            }
            if (!roleOk) return@mapNotNull null

            val normalizedText = msg.text.replace(Regex("\\s+"), " ").trim()
            val textIdx = normalizedText.indexOf(q, ignoreCase = true)
            if (textIdx >= 0) {
                val (snippet, start, end) = extractSearchSnippet(normalizedText, textIdx, q.length)
                return@mapNotNull InChatSearchMatch(
                    messageId = msg.id,
                    role = msg.role,
                    snippet = snippet,
                    matchStart = start,
                    matchEnd = end,
                    timestamp = msg.timestamp
                )
            }

            val attMatch = msg.attachments.firstOrNull { att ->
                att.name.contains(q, ignoreCase = true) || att.textContent.contains(q, ignoreCase = true)
            }
            if (attMatch != null) {
                val sourceText = if (attMatch.name.contains(q, ignoreCase = true)) {
                    attMatch.name
                } else {
                    attMatch.textContent.replace(Regex("\\s+"), " ").trim()
                }
                val idx = sourceText.indexOf(q, ignoreCase = true).coerceAtLeast(0)
                val (snippet, start, end) = extractSearchSnippet(sourceText, idx, q.length)
                return@mapNotNull InChatSearchMatch(
                    messageId = msg.id,
                    role = msg.role,
                    snippet = snippet,
                    matchStart = start,
                    matchEnd = end,
                    timestamp = msg.timestamp,
                    matchSource = if (attMatch.isImage) "Image" else "File"
                )
            }

            val srcMatch = msg.sources.firstOrNull { it.title.contains(q, ignoreCase = true) }
            if (srcMatch != null) {
                val idx = srcMatch.title.indexOf(q, ignoreCase = true).coerceAtLeast(0)
                val (snippet, start, end) = extractSearchSnippet(srcMatch.title, idx, q.length)
                return@mapNotNull InChatSearchMatch(
                    messageId = msg.id,
                    role = msg.role,
                    snippet = snippet,
                    matchStart = start,
                    matchEnd = end,
                    timestamp = msg.timestamp,
                    matchSource = "Source"
                )
            }

            null
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    val inChatMatchIds: StateFlow<List<String>> = combine(
        inChatMatchItems,
        _inChatSearchQuery
    ) { items, _ -> items.map { it.messageId } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    private val _activeMatchIndex = MutableStateFlow(0)
    val activeMatchIndex: StateFlow<Int> = _activeMatchIndex.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _exportEvents = MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 2)
    val exportEvents: SharedFlow<Pair<String, String>> = _exportEvents.asSharedFlow()

    private val _backupExportEvents = MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 2)
    val backupExportEvents: SharedFlow<Pair<String, String>> = _backupExportEvents.asSharedFlow()

    private var streamJob: Job? = null
    private var extrasJob: Job? = null

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateComposerText(text: String) {
        _composerText.value = text
    }

    fun toggleInChatSearch() {
        val next = !_inChatSearchOpen.value
        _inChatSearchOpen.value = next
        if (!next) {
            _inChatSearchQuery.value = ""
            _inChatSearchFilter.value = InChatSearchFilter.ALL
            _activeMatchIndex.value = 0
        }
    }

    fun updateInChatSearchQuery(query: String) {
        _inChatSearchQuery.value = query
        // Default to the most recent match when searching inside long threads
        val count = countMatches(query, _inChatSearchFilter.value)
        _activeMatchIndex.value = if (count > 0) count - 1 else 0
    }

    fun setInChatSearchFilter(filter: InChatSearchFilter) {
        _inChatSearchFilter.value = filter
        val count = countMatches(_inChatSearchQuery.value, filter)
        _activeMatchIndex.value = if (count > 0) count - 1 else 0
    }

    fun nextSearchMatch() {
        val total = inChatMatchIds.value.size
        if (total == 0) return
        _activeMatchIndex.value = (_activeMatchIndex.value + 1) % total
    }

    fun prevSearchMatch() {
        val total = inChatMatchIds.value.size
        if (total == 0) return
        _activeMatchIndex.value = (_activeMatchIndex.value - 1 + total) % total
    }

    fun jumpToSearchMatch(messageId: String) {
        val idx = inChatMatchIds.value.indexOf(messageId)
        if (idx >= 0) {
            _activeMatchIndex.value = idx
        }
    }

    private fun countMatches(query: String, filter: InChatSearchFilter): Int {
        val q = query.trim()
        if (q.isEmpty()) return 0
        return currentMessages.value.count { msg ->
            val roleOk = when (filter) {
                InChatSearchFilter.ALL -> true
                InChatSearchFilter.USER -> msg.role == MessageRole.USER
                InChatSearchFilter.AI -> msg.role == MessageRole.MODEL
            }
            roleOk && (
                msg.text.contains(q, ignoreCase = true) ||
                    msg.attachments.any {
                        it.name.contains(q, ignoreCase = true) ||
                            it.textContent.contains(q, ignoreCase = true)
                    } ||
                    msg.sources.any { it.title.contains(q, ignoreCase = true) }
                )
        }
    }

    private fun extractSearchSnippet(
        text: String,
        matchIndex: Int,
        matchLength: Int,
        windowRadius: Int = 46
    ): Triple<String, Int, Int> {
        if (text.isEmpty()) return Triple("", 0, 0)
        val safeStart = (matchIndex - windowRadius).coerceAtLeast(0)
        val safeEnd = (matchIndex + matchLength + windowRadius).coerceAtMost(text.length)
        val prefix = if (safeStart > 0) "…" else ""
        val suffix = if (safeEnd < text.length) "…" else ""
        val body = text.substring(safeStart, safeEnd)
        val snippet = "$prefix$body$suffix"
        val relStart = prefix.length + (matchIndex - safeStart).coerceAtLeast(0)
        val relEnd = (relStart + matchLength).coerceAtMost(snippet.length)
        return Triple(snippet, relStart, relEnd)
    }

    fun openSettings() {
        _showSettingsSheet.value = true
    }

    fun closeSettings() {
        _showSettingsSheet.value = false
    }

    fun saveSettings(newSettings: AppSettings) {
        viewModelScope.launch {
            settingsStore.saveSettings(newSettings)
            repository.saveSettings(newSettings)
                .onSuccess {
                    _showSettingsSheet.value = false
                    emitToast("Settings save ho gayi!")
                }
                .onFailure {
                    _showSettingsSheet.value = false
                    emitToast("Settings cloud pe save nahi ho payi.")
                }
        }
    }

    fun selectModel(model: GeminiModel) {
        viewModelScope.launch {
            val updated = settings.value.copy(model = model)
            settingsStore.saveSettings(updated)
            repository.saveSettings(updated)
            emitToast("${model.shortLabel} select hua")
        }
    }

    fun selectPersona(persona: ChatPersona) {
        viewModelScope.launch {
            val updated = settings.value.copy(persona = persona)
            settingsStore.saveSettings(updated)
            repository.saveSettings(updated)
            emitToast("${persona.label} mode active")
        }
    }

    fun toggleTheme() {
        viewModelScope.launch {
            val updated = settings.value.copy(darkTheme = !settings.value.darkTheme)
            settingsStore.updateDarkTheme(updated.darkTheme)
            repository.saveSettings(updated)
        }
    }

    fun startNewChat() {
        stopStreaming()
        extrasJob?.cancel()
        voiceManager.stop()
        _currentChatId.value = null
        _pendingAttachments.value = emptyList()
        _composerText.value = ""
        _followUpSuggestions.value = emptyList()
        _inChatSearchOpen.value = false
        _inChatSearchQuery.value = ""
        _inChatSearchFilter.value = InChatSearchFilter.ALL
        _activeMatchIndex.value = 0
    }

    fun selectChat(chatId: String) {
        if (_currentChatId.value == chatId) return
        stopStreaming()
        extrasJob?.cancel()
        voiceManager.stop()
        _currentChatId.value = chatId
        _followUpSuggestions.value = emptyList()
        _inChatSearchOpen.value = false
        _inChatSearchQuery.value = ""
        _inChatSearchFilter.value = InChatSearchFilter.ALL
        _activeMatchIndex.value = 0
    }

    fun renameChat(chatId: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameChat(chatId, newTitle)
                .onSuccess { emitToast("Chat naam badal gaya!") }
                .onFailure { emitToast("Chat rename nahi ho payi.") }
        }
    }

    fun togglePinChat(chat: ChatSession) {
        viewModelScope.launch {
            val next = !chat.isPinned
            repository.setChatPinned(chat.id, next)
                .onSuccess { emitToast(if (next) "Chat pin ho gayi!" else "Chat unpin ho gayi.") }
                .onFailure { emitToast("Pin update nahi ho paya.") }
        }
    }

    fun deleteChat(chatId: String) {
        viewModelScope.launch {
            if (_streamingState.value.activeChatId == chatId) {
                stopStreaming()
            }
            repository.deleteChat(chatId)
                .onSuccess {
                    if (_currentChatId.value == chatId) {
                        _currentChatId.value = null
                        _followUpSuggestions.value = emptyList()
                    }
                    emitToast("Chat hata di gayi.")
                }
                .onFailure { emitToast("Chat delete nahi ho payi.") }
        }
    }

    fun deleteAllChats() {
        viewModelScope.launch {
            stopStreaming()
            extrasJob?.cancel()
            voiceManager.stop()
            repository.deleteAllChats()
                .onSuccess {
                    _currentChatId.value = null
                    _followUpSuggestions.value = emptyList()
                    emitToast("Saari chats hata di gayi.")
                }
                .onFailure { emitToast("Saari chats delete nahi ho payi.") }
        }
    }

    fun attachUri(uri: Uri, forceImage: Boolean) {
        viewModelScope.launch {
            when (val result = AttachmentHelper.loadFromUri(appContext, uri, forceImage)) {
                is AttachmentLoadResult.Success -> {
                    _pendingAttachments.update { current ->
                        if (current.size >= 5) {
                            emitToast("Ek baar mein maximum 5 files jodo.")
                            current
                        } else {
                            current + result.item
                        }
                    }
                }
                is AttachmentLoadResult.Error -> {
                    emitToast(result.message)
                }
            }
        }
    }

    fun removeAttachment(id: String) {
        _pendingAttachments.update { list -> list.filterNot { it.id == id } }
    }

    fun startVoiceInput() {
        val preferHindi = companionSettings.value.voiceLanguage != "english" &&
            settings.value.replyLanguage.key != "english"
        speechHelper.startListening(
            preferHindi = preferHindi,
            onResult = { spoken ->
                handleSpokenText(spoken, isLiveMode = false)
            },
            onError = { err ->
                emitToast(err)
            }
        )
    }

    fun stopVoiceInput() {
        speechHelper.stopListening()
    }

    // --- Personality & Voice Studio Actions ---
    fun openStudio() {
        voiceManager.probeAndroidVoices(voiceSettings.value.gender)
        _showStudioSheet.value = true
    }

    fun closeStudio() {
        _showStudioSheet.value = false
    }

    fun saveStudioSettings(companion: CompanionSettings, voice: VoiceSettings) {
        viewModelScope.launch {
            companionStore.saveCompanionSettings(companion)
            settingsStore.saveVoiceSettings(voice)
            voiceManager.applyLiveSpeed(voice.speed)
            voiceManager.probeAndroidVoices(voice.gender)
            _showStudioSheet.value = false
            val style = companion.styleFor(voice.gender)
            emitToast("${style.name} • ${companion.personalityMode.label} save ho gaya!")
        }
    }

    fun resetStudioSettings() {
        viewModelScope.launch {
            companionStore.resetCompanionSettings()
            settingsStore.saveVoiceSettings(VoiceSettings())
            voiceManager.probeAndroidVoices(VoiceGender.FEMALE)
            emitToast("Default Personality & Voice reset ho gaya!")
        }
    }

    fun previewVoiceStyle(preset: VoiceStylePreset, previewVoice: VoiceSettings = voiceSettings.value) {
        voiceManager.previewStyle(preset, previewVoice) { notice ->
            emitToast(notice)
        }
    }

    // --- Personal Memory & Private Mode Actions ---
    fun openMemorySheet() {
        _showMemorySheet.value = true
    }

    fun closeMemorySheet() {
        _showMemorySheet.value = false
    }

    fun toggleMemoryEnabled() {
        val updated = companionSettings.value.copy(memoryEnabled = !companionSettings.value.memoryEnabled)
        viewModelScope.launch {
            companionStore.saveCompanionSettings(updated)
            emitToast(if (updated.memoryEnabled) "Memory ON ho gayi" else "Memory OFF ho gayi")
        }
    }

    fun togglePrivateMode() {
        val updated = companionSettings.value.copy(privateMode = !companionSettings.value.privateMode)
        viewModelScope.launch {
            companionStore.saveCompanionSettings(updated)
            emitToast(if (updated.privateMode) "Private Mode ON (memory hidden)" else "Private Mode OFF")
        }
    }

    fun addMemory(label: String, value: String, category: String) {
        viewModelScope.launch {
            companionStore.addMemory(label, value, category)
            emitToast("Memory save ho gayi!")
        }
    }

    fun updateMemory(id: String, label: String, value: String, category: String) {
        viewModelScope.launch {
            companionStore.updateMemory(id, label, value, category)
            emitToast("Memory update ho gayi!")
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch {
            companionStore.deleteMemory(id)
            emitToast("Memory delete ho gayi.")
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            companionStore.clearAllMemories()
            emitToast("Saari memories delete ho gayi.")
        }
    }

    fun toggleHandsFreeAutoListen() {
        val next = !_handsFreeAutoListen.value
        _handsFreeAutoListen.value = next
        emitToast(if (next) "Hands-Free Auto-Listen ON" else "Hands-Free OFF (tap karke bolo)")
    }

    fun approvePendingMemory() {
        val candidate = _pendingMemoryCandidate.value ?: return
        _pendingMemoryCandidate.value = null
        viewModelScope.launch {
            companionStore.addMemory(candidate.label, candidate.value, candidate.category)
            emitToast("Memory saved: ${candidate.label} = ${candidate.value}")
        }
    }

    fun dismissPendingMemory() {
        _pendingMemoryCandidate.value = null
    }

    fun scheduleTaskNotification(item: DailyLifeItem, triggerAtMillis: Long, label: String) {
        TaskReminderScheduler.scheduleReminder(
            context = appContext,
            itemId = item.id,
            title = item.title,
            note = item.note,
            triggerAtMillis = triggerAtMillis,
            label = label
        ).onSuccess { msg ->
            emitToast(msg)
        }.onFailure { err ->
            emitToast(err.message ?: "Reminder set nahi ho paya.")
        }
    }

    // --- Live Voice Conversation Loop (with Barge-In, Commands & Smart Hands-Free Retry) ---
    fun startLiveConversation() {
        liveListenJob?.cancel()
        voiceManager.stop()
        speechHelper.stopListening()
        liveSessionActive = true
        liveSessionPaused = false
        liveSilentRetryCount = 0
        _liveUserTranscript.value = ""
        _liveAiReply.value = ""
        _liveStatusHint.value = "Mic khul raha hai..."
        _showLiveVoiceSheet.value = true
        liveListenTurn(settleDelayMs = 350L)
    }

    private fun liveListenTurn(settleDelayMs: Long = 450L) {
        if (!liveSessionActive || liveSessionPaused) return
        liveListenJob?.cancel()
        _liveVoicePhase.value = LiveVoicePhase.LISTENING
        _liveStatusHint.value = if (liveSilentRetryCount > 0) {
            "Phir se sun raha hoon... bolo!"
        } else {
            "Mic ready ho raha hai..."
        }

        liveListenJob = viewModelScope.launch {
            if (settleDelayMs > 0L) {
                delay(settleDelayMs)
            }
            if (!liveSessionActive || liveSessionPaused) return@launch
            _liveStatusHint.value = "Bolo, main sun raha hoon..."
            val preferHindi = companionSettings.value.voiceLanguage != "english"
            speechHelper.startListening(
                preferHindi = preferHindi,
                onPartialResult = { partial ->
                    if (!liveSessionActive || liveSessionPaused) return@startListening
                    _liveUserTranscript.value = partial
                },
                onResult = { spoken ->
                    if (!liveSessionActive || liveSessionPaused) return@startListening
                    liveSilentRetryCount = 0
                    _liveStatusHint.value = "Samajh gaya!"
                    handleSpokenText(spoken, isLiveMode = true)
                },
                onError = { err ->
                    if (!liveSessionActive || liveSessionPaused) return@startListening
                    val isSilentTimeout = err.contains("sunai nahi", ignoreCase = true) ||
                        err.contains("clear nahi", ignoreCase = true)
                    if (_handsFreeAutoListen.value && isSilentTimeout && liveSilentRetryCount < 3) {
                        liveSilentRetryCount++
                        _liveStatusHint.value = "Kuch sunai nahi diya — dobara sun raha hoon..."
                        liveListenTurn(settleDelayMs = 650L)
                    } else {
                        liveSilentRetryCount = 0
                        _liveVoicePhase.value = LiveVoicePhase.IDLE
                        _liveStatusHint.value = err
                    }
                }
            )
        }
    }

    fun interruptAndListen() {
        if (!liveSessionActive) {
            startLiveConversation()
            return
        }
        // Barge-in: immediately stop AI speech/stream and listen after short audio settle delay
        liveSessionPaused = false
        liveListenJob?.cancel()
        stopStreaming()
        voiceManager.stop()
        speechHelper.stopListening()
        _liveUserTranscript.value = ""
        liveListenTurn(settleDelayMs = 300L)
    }

    fun pauseResumeLiveVoice() {
        if (!liveSessionActive) return
        if (liveSessionPaused) {
            liveSessionPaused = false
            liveListenTurn(settleDelayMs = 250L)
        } else {
            liveSessionPaused = true
            liveListenJob?.cancel()
            speechHelper.stopListening()
            voiceManager.pause()
            _liveVoicePhase.value = LiveVoicePhase.PAUSED
            _liveStatusHint.value = "Paused hai — Resume dabao"
        }
    }

    fun stopLiveAudioOnly() {
        liveListenJob?.cancel()
        stopStreaming()
        voiceManager.stop()
        speechHelper.stopListening()
        if (liveSessionActive && !liveSessionPaused) {
            _liveVoicePhase.value = LiveVoicePhase.IDLE
            _liveStatusHint.value = "Roka gaya — Mic tap karke bolo"
        }
    }

    fun endLiveConversation() {
        liveSessionActive = false
        liveSessionPaused = false
        liveListenJob?.cancel()
        stopStreaming()
        speechHelper.stopListening()
        voiceManager.stop()
        _liveVoicePhase.value = LiveVoicePhase.ENDED
        _showLiveVoiceSheet.value = false
    }

    private fun handleSpokenText(rawText: String, isLiveMode: Boolean) {
        val text = rawText.trim()
        if (text.isEmpty()) {
            if (isLiveMode) _liveVoicePhase.value = LiveVoicePhase.IDLE
            return
        }
        if (isLiveMode) {
            _liveUserTranscript.value = text
        }

        val command = MoodAndCommandEngine.parseVoiceCommand(text)
        if (command != null) {
            executeVoiceCommand(command, isLiveMode)
            return
        }

        if (isLiveMode) {
            _liveVoicePhase.value = LiveVoicePhase.THINKING
            sendPrompt(overrideText = text, isLiveVoiceTurn = true)
        } else {
            _composerText.update { prev ->
                if (prev.isBlank()) text else "$prev $text"
            }
        }
    }

    private fun executeVoiceCommand(command: SpecialVoiceCommand, isLiveMode: Boolean) {
        val replyText: String? = when (command) {
            SpecialVoiceCommand.StopSpeaking -> {
                voiceManager.stop()
                if (isLiveMode) _liveVoicePhase.value = LiveVoicePhase.IDLE
                emitToast("CHETI chup ho gayi.")
                null
            }
            SpecialVoiceCommand.RepeatLastAnswer -> {
                val lastAi = currentMessages.value.lastOrNull { it.role == MessageRole.MODEL && !it.isError }
                if (lastAi != null) {
                    speakWithActiveStyle(
                        messageId = lastAi.id,
                        text = lastAi.text,
                        isLiveMode = isLiveMode
                    )
                    null
                } else {
                    "Abhi repeat karne ke liye koi jawab nahi hai."
                }
            }
            SpecialVoiceCommand.WakeAck -> {
                "Haan bolo! Main sun raha hoon, kya help chahiye?"
            }
            is SpecialVoiceCommand.SetPersonality -> {
                val currentComp = companionSettings.value
                val updated = currentComp.copy(
                    personalityMode = command.mode,
                    attitudeLevel = command.attitudeLevel ?: currentComp.attitudeLevel
                )
                viewModelScope.launch { companionStore.saveCompanionSettings(updated) }
                "Done! Ab ${command.mode.label} mode active hai."
            }
            is SpecialVoiceCommand.SetGender -> {
                val updatedVoice = voiceSettings.value.copy(gender = command.gender)
                voiceManager.probeAndroidVoices(command.gender)
                viewModelScope.launch { settingsStore.saveVoiceSettings(updatedVoice) }
                "Ho gaya! Ab ${command.gender.shortLabel} voice active hai."
            }
            is SpecialVoiceCommand.OpenApp -> {
                phoneAssistant.openInstalledApp(command.packageName, command.appLabel)
                    .fold(
                        onSuccess = { it },
                        onFailure = { it.message ?: "${command.appLabel} nahi khul paya." }
                    )
            }
            is SpecialVoiceCommand.ToggleFlashlight -> {
                phoneAssistant.toggleFlashlight(command.on)
                    .fold(
                        onSuccess = { on ->
                            _deviceStatus.value = phoneAssistant.getDeviceStatus()
                            if (on) "Flashlight ON kar di!" else "Flashlight OFF kar di!"
                        },
                        onFailure = { it.message ?: "Flashlight control nahi ho paya." }
                    )
            }
            SpecialVoiceCommand.CheckBattery -> {
                val status = phoneAssistant.getDeviceStatus()
                _deviceStatus.value = status
                if (status.batteryPercent >= 0) {
                    val chg = if (status.isCharging) " aur charging chal rahi hai" else ""
                    "Phone ki battery ${status.batteryPercent}% hai$chg."
                } else {
                    "Battery status abhi read nahi ho paya."
                }
            }
            SpecialVoiceCommand.CheckInternet -> {
                val status = phoneAssistant.getDeviceStatus()
                _deviceStatus.value = status
                "Internet status: ${status.networkLabel}."
            }
            SpecialVoiceCommand.OpenSettings -> {
                phoneAssistant.openSettingsPage(android.provider.Settings.ACTION_SETTINGS, "Settings")
                    .fold(onSuccess = { it }, onFailure = { "Settings nahi khul payi." })
            }
            SpecialVoiceCommand.OpenAlarm -> {
                phoneAssistant.setAlarm(7, 0, "CHETI Reminder")
                    .fold(onSuccess = { it }, onFailure = { "Alarm screen nahi khul payi." })
            }
        }

        if (replyText != null) {
            emitToast(replyText)
            if (isLiveMode) {
                _liveAiReply.value = replyText
                speakWithActiveStyle(
                    messageId = "cmd_${System.currentTimeMillis()}",
                    text = replyText,
                    isLiveMode = true
                )
            }
        }
    }

    private fun speakWithActiveStyle(messageId: String, text: String, isLiveMode: Boolean) {
        val currentVoice = voiceSettings.value
        val activeStyle = companionSettings.value.styleFor(currentVoice.gender)
        if (isLiveMode) {
            _liveVoicePhase.value = LiveVoicePhase.SPEAKING
        }
        voiceManager.speakMessage(
            messageId = messageId,
            rawText = text,
            settings = currentVoice,
            stylePreset = activeStyle,
            onCompleted = {
                if (isLiveMode && liveSessionActive && !liveSessionPaused) {
                    liveListenTurn()
                }
            },
            onNotice = { notice -> emitToast(notice) }
        )
    }

    fun openVoiceSettings() {
        voiceManager.probeAndroidVoices(voiceSettings.value.gender)
        _showVoiceSettingsSheet.value = true
    }

    fun closeVoiceSettings() {
        _showVoiceSettingsSheet.value = false
    }

    fun probeAndroidVoiceForGender(gender: VoiceGender) {
        voiceManager.probeAndroidVoices(gender)
    }

    fun saveVoiceSettings(updated: VoiceSettings) {
        viewModelScope.launch {
            settingsStore.saveVoiceSettings(updated)
            voiceManager.applyLiveSpeed(updated.speed)
            voiceManager.probeAndroidVoices(updated.gender)
            emitToast("${updated.gender.shortLabel} voice (${updated.activeVoice.label}) save ho gayi!")
        }
    }

    fun toggleAutoSpeak() {
        val updated = voiceSettings.value.copy(autoSpeak = !voiceSettings.value.autoSpeak)
        viewModelScope.launch {
            settingsStore.saveVoiceSettings(updated)
            emitToast(if (updated.autoSpeak) "Auto Speak ON ho gaya" else "Auto Speak OFF ho gaya")
        }
    }

    fun selectVoiceGender(gender: VoiceGender) {
        val updated = voiceSettings.value.copy(gender = gender)
        voiceManager.probeAndroidVoices(gender)
        viewModelScope.launch {
            settingsStore.saveVoiceSettings(updated)
            emitToast("${gender.shortLabel} voice (${updated.activeVoice.label}) active")
        }
    }

    fun selectVoiceEngine(engine: VoiceEngine) {
        val updated = voiceSettings.value.copy(engine = engine)
        viewModelScope.launch {
            settingsStore.saveVoiceSettings(updated)
            emitToast("${engine.label} chuna gaya")
        }
    }

    fun selectGeminiVoice(voice: GeminiVoice) {
        val current = voiceSettings.value
        val updated = if (voice.category == VoiceGender.MALE) {
            current.copy(gender = VoiceGender.MALE, maleVoice = voice)
        } else {
            current.copy(gender = VoiceGender.FEMALE, femaleVoice = voice)
        }
        viewModelScope.launch {
            settingsStore.saveVoiceSettings(updated)
            emitToast("Voice: ${voice.label}")
        }
    }

    fun selectVoiceSpeed(speed: VoiceSpeed) {
        val updated = voiceSettings.value.copy(speed = speed)
        voiceManager.applyLiveSpeed(speed)
        viewModelScope.launch {
            settingsStore.saveVoiceSettings(updated)
            emitToast("Voice speed: ${speed.label}")
        }
    }

    fun setVoiceVolumePercent(volumePercent: Int) {
        val clamped = volumePercent.coerceIn(50, 200)
        val updated = voiceSettings.value.copy(volumePercent = clamped)
        voiceManager.applyLiveVolume(clamped)
        viewModelScope.launch {
            settingsStore.saveVoiceSettings(updated)
        }
    }

    fun boostPhoneVolumeMax() {
        voiceManager.boostDeviceMediaVolumeToMax()
        emitToast("Phone media volume full kar diya!")
    }

    fun toggleBackupTts() {
        val updated = voiceSettings.value.copy(backupTtsEnabled = !voiceSettings.value.backupTtsEnabled)
        viewModelScope.launch {
            settingsStore.saveVoiceSettings(updated)
            emitToast(if (updated.backupTtsEnabled) "Android Backup ON" else "Android Backup OFF")
        }
    }

    fun testVoice(previewSettings: VoiceSettings = voiceSettings.value) {
        val activeStyle = companionSettings.value.styleFor(previewSettings.gender)
        voiceManager.testVoice(previewSettings, stylePreset = activeStyle) { notice ->
            emitToast(notice)
        }
    }

    fun toggleReadAloud(message: ChatMessage) {
        val currentVoice = voiceSettings.value
        val activeStyle = companionSettings.value.styleFor(currentVoice.gender)
        voiceManager.toggleMessagePlayback(
            messageId = message.id,
            rawText = message.text,
            settings = currentVoice,
            stylePreset = activeStyle,
            onNotice = { notice -> emitToast(notice) }
        )
    }

    fun pauseVoice() {
        voiceManager.pause()
    }

    fun resumeVoice() {
        voiceManager.resume(voiceSettings.value) { notice ->
            emitToast(notice)
        }
    }

    fun stopVoice() {
        voiceManager.stop()
    }

    fun sendPrompt(overrideText: String? = null, isLiveVoiceTurn: Boolean = false) {
        val currentSettings = settings.value
        if (_streamingState.value.isStreaming) return

        val text = (overrideText ?: _composerText.value).trim()
        val attachments = if (overrideText == null) _pendingAttachments.value else emptyList()
        if (text.isEmpty() && attachments.isEmpty()) return

        // Check daily message limit before consuming a prompt
        val sub = subscriptionState.value
        val quota = usageQuota.value
        if (quota.messagesUsedToday >= sub.dailyMessageLimit) {
            if (isLiveVoiceTurn) _liveVoicePhase.value = LiveVoicePhase.IDLE
            openPaywall(PaywallReason.MESSAGE_LIMIT)
            return
        }

        if (overrideText == null) {
            _composerText.value = ""
            _pendingAttachments.value = emptyList()
        }
        _followUpSuggestions.value = emptyList()
        extrasJob?.cancel()
        voiceManager.stop()
        viewModelScope.launch { usageQuotaStore.incrementMessageCount() }

        // Privacy-first: detect personal facts locally and ask user before saving
        val comp = companionSettings.value
        if (comp.memoryEnabled && !comp.privateMode && text.isNotBlank()) {
            val candidate = MoodAndCommandEngine.detectMemoryCandidate(text)
            if (candidate != null) {
                val alreadySaved = memories.value.any {
                    it.value.equals(candidate.value, ignoreCase = true)
                }
                if (!alreadySaved) {
                    _pendingMemoryCandidate.value = candidate
                }
            }
        }

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val isBrandNewChat = _currentChatId.value == null
            val chatId = _currentChatId.value ?: UUID.randomUUID().toString().also { newId ->
                val rawTitle = text.ifBlank { attachments.firstOrNull()?.name ?: "Naya chat" }
                val cleanTitle = rawTitle.replace("\n", " ").trim().take(54)
                val createResult = repository.createChat(
                    ChatSession(
                        id = newId,
                        title = cleanTitle,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                if (createResult.isFailure) {
                    emitToast("Nayi chat banayi nahi ja saki. Internet check karo.")
                    if (isLiveVoiceTurn) _liveVoicePhase.value = LiveVoicePhase.IDLE
                    return@launch
                }
                _currentChatId.value = newId
            }

            val userMsg = ChatMessage(
                id = UUID.randomUUID().toString(),
                chatId = chatId,
                role = MessageRole.USER,
                text = text,
                attachments = attachments,
                timestamp = now
            )
            val saveRes = repository.saveMessage(userMsg)
            if (saveRes.isFailure) {
                emitToast("Message save nahi ho paya.")
            }

            // Route Image Mode toggle, /image command, or detected image requests directly to image generation
            val attachedImage = attachments.firstOrNull { it.isImage && !it.localPreviewUri.isNullOrBlank() }
            val imagePrompt = when {
                isLiveVoiceTurn || text.isBlank() -> null
                _imageModeEnabled.value -> text.removePrefix("/image ").trim().ifBlank { text }
                else -> GeminiImageClient.detectImageGenerationIntent(
                    rawText = text,
                    hasAttachedImage = attachedImage != null
                )
            }

            if (imagePrompt != null) {
                runImageGenerationInChat(
                    chatId = chatId,
                    prompt = imagePrompt,
                    style = GeminiImageClient.inferStyleFromPrompt(imagePrompt),
                    inputImagePath = attachedImage?.localPreviewUri
                )
                return@launch
            }

            val history = repository.getMessagesSnapshot(chatId).ifEmpty { listOf(userMsg) }
            launchGeminiStream(
                chatId = chatId,
                history = history,
                activeSettings = currentSettings,
                lastUserPrompt = text,
                autoGenerateTitle = isBrandNewChat && text.isNotBlank(),
                isLiveVoiceTurn = isLiveVoiceTurn
            )
        }
    }

    fun editUserMessageAndResend(original: ChatMessage, updatedText: String) {
        val currentSettings = settings.value
        val clean = updatedText.trim()
        if (clean.isEmpty() || _streamingState.value.isStreaming) return

        _followUpSuggestions.value = emptyList()
        extrasJob?.cancel()

        viewModelScope.launch {
            repository.deleteMessagesFrom(original.chatId, original.timestamp)
            val edited = original.copy(
                id = UUID.randomUUID().toString(),
                text = clean,
                timestamp = System.currentTimeMillis()
            )
            repository.saveMessage(edited)
            val history = repository.getMessagesSnapshot(original.chatId).ifEmpty { listOf(edited) }
            launchGeminiStream(
                chatId = original.chatId,
                history = history,
                activeSettings = currentSettings,
                lastUserPrompt = clean,
                autoGenerateTitle = false
            )
        }
    }

    fun branchChatFromMessage(message: ChatMessage) {
        viewModelScope.launch {
            val sourceTitle = allChats.value.firstOrNull { it.id == message.chatId }?.title
                ?: "Chat"
            repository.branchChatFromMessage(
                sourceChatId = message.chatId,
                sourceTitle = sourceTitle,
                targetMessageId = message.id
            ).onSuccess { newChatId ->
                if (newChatId != null) {
                    stopStreaming()
                    extrasJob?.cancel()
                    _followUpSuggestions.value = emptyList()
                    _currentChatId.value = newChatId
                    emitToast("Nayi branch chat ban gayi!")
                }
            }.onFailure {
                emitToast("Branch chat nahi ban payi.")
            }
        }
    }

    fun regenerateLastResponse() {
        val currentSettings = settings.value
        if (_streamingState.value.isStreaming) return
        val chatId = _currentChatId.value ?: return

        _followUpSuggestions.value = emptyList()
        extrasJob?.cancel()

        viewModelScope.launch {
            val snapshot = repository.getMessagesSnapshot(chatId)
            val last = snapshot.lastOrNull() ?: return@launch
            if (last.role == MessageRole.MODEL) {
                repository.deleteMessage(chatId, last.id)
            }
            val updatedHistory = repository.getMessagesSnapshot(chatId)
            if (updatedHistory.isEmpty()) return@launch
            val lastUser = updatedHistory.lastOrNull { it.role == MessageRole.USER }?.text.orEmpty()
            launchGeminiStream(
                chatId = chatId,
                history = updatedHistory,
                activeSettings = currentSettings,
                lastUserPrompt = lastUser,
                autoGenerateTitle = false
            )
        }
    }

    fun stopStreaming() {
        geminiClient.cancelActiveStream()
        streamJob?.cancel()
        streamJob = null
        val active = _streamingState.value
        if (active.isStreaming && active.activeChatId != null && active.messageId != null) {
            val partial = active.partialText.trim()
            val sources = active.sources
            val chatId = active.activeChatId
            val msgId = active.messageId
            _streamingState.value = StreamingUiState()
            if (partial.isNotEmpty()) {
                viewModelScope.launch {
                    repository.saveMessage(
                        ChatMessage(
                            id = msgId,
                            chatId = chatId,
                            role = MessageRole.MODEL,
                            text = partial,
                            sources = sources,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
            }
        } else {
            _streamingState.value = StreamingUiState()
        }
    }

    fun prepareForSignOut() {
        liveSessionActive = false
        liveSessionPaused = false
        stopStreaming()
        extrasJob?.cancel()
        voiceManager.stop()
        speechHelper.stopListening()
    }

    fun exportCurrentChat() {
        val chatId = _currentChatId.value
        if (chatId == null) {
            emitToast("Export karne ke liye koi chat kholo.")
            return
        }
        viewModelScope.launch {
            val messages = repository.getMessagesSnapshot(chatId)
            if (messages.isEmpty()) {
                emitToast("Is chat mein abhi koi message nahi hai.")
                return@launch
            }
            val chatTitle = allChats.value.firstOrNull { it.id == chatId }?.title
                ?: messages.firstOrNull()?.text?.take(40)
                ?: "cheti-chat"
            val markdown = repository.buildMarkdownExport(chatTitle, messages)
            val safeName = chatTitle
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
                .take(36)
                .ifBlank { "cheti-chat" }
            _exportEvents.tryEmit("$safeName.md" to markdown)
        }
    }

    fun requestJsonBackupExport() {
        viewModelScope.launch {
            repository.exportAllChatsBackupJson()
                .onSuccess { json ->
                    val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                    _backupExportEvents.tryEmit("cheti-ai-backup-$stamp.json" to json)
                }
                .onFailure {
                    emitToast("Backup export nahi ho paya.")
                }
        }
    }

    fun importJsonBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    }.orEmpty()
                }.getOrDefault("")
            }
            if (raw.isBlank()) {
                emitToast("Backup file read nahi ho payi.")
                return@launch
            }
            repository.importChatsBackupJson(raw)
                .onSuccess { count ->
                    emitToast("$count chats restore ho gayi!")
                }
                .onFailure { err ->
                    emitToast(err.message ?: "Valid backup file nahi hai.")
                }
        }
    }

    fun showMessage(msg: String) {
        emitToast(msg)
    }

    private fun launchGeminiStream(
        chatId: String,
        history: List<ChatMessage>,
        activeSettings: AppSettings,
        lastUserPrompt: String,
        autoGenerateTitle: Boolean,
        isLiveVoiceTurn: Boolean = false
    ) {
        val responseId = UUID.randomUUID().toString()
        val textBuffer = StringBuilder()
        var collectedSources: List<GroundingSource> = emptyList()

        // Detect mood on every turn so Attitude & Roast auto-disable when needed
        val mood = MoodAndCommandEngine.detectMood(lastUserPrompt)
        _detectedMood.value = mood

        val comp = companionSettings.value
        val activeMemories = if (comp.memoryEnabled && !comp.privateMode) {
            memories.value
        } else {
            emptyList()
        }

        _streamingState.value = StreamingUiState(
            isStreaming = true,
            activeChatId = chatId,
            messageId = responseId,
            partialText = "",
            sources = emptyList()
        )
        if (isLiveVoiceTurn) {
            _liveAiReply.value = ""
            _liveVoicePhase.value = LiveVoicePhase.THINKING
        }

        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            val result = geminiClient.streamChat(
                settings = activeSettings,
                history = history,
                companionSettings = comp,
                detectedMood = mood,
                memories = activeMemories,
                isLiveVoiceTurn = isLiveVoiceTurn,
                onChunk = { chunk ->
                    textBuffer.append(chunk)
                    val currentText = textBuffer.toString()
                    _streamingState.update { state ->
                        if (state.messageId == responseId) {
                            state.copy(partialText = currentText)
                        } else state
                    }
                    if (isLiveVoiceTurn) {
                        _liveAiReply.value = currentText
                    }
                },
                onSources = { sources ->
                    collectedSources = sources
                    _streamingState.update { state ->
                        if (state.messageId == responseId) {
                            state.copy(sources = sources)
                        } else state
                    }
                }
            )

            val finalText = textBuffer.toString().trim()
            var succeededWithText = false
            when (result) {
                GeminiStreamResult.Completed -> {
                    if (finalText.isNotEmpty()) {
                        succeededWithText = true
                        repository.saveMessage(
                            ChatMessage(
                                id = responseId,
                                chatId = chatId,
                                role = MessageRole.MODEL,
                                text = finalText,
                                sources = collectedSources,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    } else {
                        repository.saveMessage(
                            ChatMessage(
                                id = responseId,
                                chatId = chatId,
                                role = MessageRole.MODEL,
                                text = "Maaf karo, is baar khaali jawab mila. Dobara try karo.",
                                timestamp = System.currentTimeMillis(),
                                isError = true
                            )
                        )
                    }
                }
                GeminiStreamResult.Cancelled -> {
                    if (finalText.isNotEmpty()) {
                        repository.saveMessage(
                            ChatMessage(
                                id = responseId,
                                chatId = chatId,
                                role = MessageRole.MODEL,
                                text = finalText,
                                sources = collectedSources,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }
                }
                is GeminiStreamResult.Error -> {
                    repository.saveMessage(
                        ChatMessage(
                            id = responseId,
                            chatId = chatId,
                            role = MessageRole.MODEL,
                            text = if (finalText.isNotEmpty()) {
                                "$finalText\n\n> ${result.message}"
                            } else {
                                result.message
                            },
                            sources = collectedSources,
                            timestamp = System.currentTimeMillis(),
                            isError = true
                        )
                    )
                }
            }

            if (_streamingState.value.messageId == responseId) {
                _streamingState.value = StreamingUiState()
            }

            if (succeededWithText) {
                // Speak using the active 24-voice style preset
                val currentVoice = voiceSettings.value
                if (isLiveVoiceTurn && liveSessionActive && !liveSessionPaused) {
                    _liveAiReply.value = finalText
                    speakWithActiveStyle(
                        messageId = responseId,
                        text = finalText,
                        isLiveMode = true
                    )
                } else if (currentVoice.autoSpeak && _currentChatId.value == chatId) {
                    speakWithActiveStyle(
                        messageId = responseId,
                        text = finalText,
                        isLiveMode = false
                    )
                }

                extrasJob?.cancel()
                extrasJob = viewModelScope.launch {
                    if (autoGenerateTitle) {
                        val smartTitle = geminiClient.generateShortTitle(
                            userPrompt = lastUserPrompt,
                            assistantReply = finalText
                        )
                        if (!smartTitle.isNullOrBlank()) {
                            repository.renameChat(chatId, smartTitle)
                        }
                    }
                    val suggestions = geminiClient.generateFollowUpSuggestions(
                        userPrompt = lastUserPrompt,
                        assistantReply = finalText
                    )
                    if (_currentChatId.value == chatId && !_streamingState.value.isStreaming) {
                        _followUpSuggestions.value = suggestions
                    }
                }
            } else if (isLiveVoiceTurn && liveSessionActive && !liveSessionPaused) {
                _liveVoicePhase.value = LiveVoicePhase.IDLE
            }
        }
    }

    private fun emitToast(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    // --- Super AI Hub, Experts, Avatar & Daily Life Actions ---
    fun openSuperHub() {
        _showSuperHubSheet.value = true
    }

    fun closeSuperHub() {
        _showSuperHubSheet.value = false
    }

    fun selectExpert(expert: AiExpert) {
        val updated = companionSettings.value.copy(activeExpert = expert)
        viewModelScope.launch {
            companionStore.saveCompanionSettings(updated)
            emitToast("${expert.label} mode active!")
        }
    }

    fun cycleAvatarStyle() {
        val current = companionSettings.value
        val nextIndex = (current.avatarStyleIndex + 1) % 4
        viewModelScope.launch {
            companionStore.saveCompanionSettings(current.copy(avatarStyleIndex = nextIndex))
            emitToast("Avatar look #${nextIndex + 1} set ho gaya!")
        }
    }

    fun openDailyLifeSheet() {
        _showSuperHubSheet.value = false
        _showDailyLifeSheet.value = true
    }

    fun closeDailyLifeSheet() {
        _showDailyLifeSheet.value = false
    }

    fun addDailyItem(title: String, note: String, type: DailyItemType, dueText: String) {
        viewModelScope.launch {
            dailyLifeStore.addItem(title, note, type, dueText)
            emitToast("${type.label} save ho gaya!")
        }
    }

    fun updateDailyItem(id: String, title: String, note: String, type: DailyItemType, dueText: String) {
        viewModelScope.launch {
            dailyLifeStore.updateItem(id, title, note, type, dueText)
            emitToast("${type.label} update ho gaya!")
        }
    }

    fun toggleDailyComplete(id: String) {
        viewModelScope.launch { dailyLifeStore.toggleComplete(id) }
    }

    fun deleteDailyItem(id: String) {
        viewModelScope.launch {
            dailyLifeStore.deleteItem(id)
            emitToast("Item hata diya gaya.")
        }
    }

    // --- Phone Assistant Actions ---
    fun openPhoneAssistant() {
        _showSuperHubSheet.value = false
        refreshDeviceStatus()
        _showPhoneAssistantSheet.value = true
    }

    fun closePhoneAssistant() {
        _showPhoneAssistantSheet.value = false
    }

    fun refreshDeviceStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            _deviceStatus.value = runCatching { phoneAssistant.getDeviceStatus() }
                .getOrElse { _deviceStatus.value }
        }
    }

    fun toggleFlashlight() {
        phoneAssistant.toggleFlashlight()
            .onSuccess { on ->
                refreshDeviceStatus()
                emitToast(if (on) "Flashlight ON ho gayi!" else "Flashlight OFF ho gayi!")
            }
            .onFailure { emitToast(it.message ?: "Flashlight unavailable hai.") }
    }

    fun openInstalledApp(label: String, packageName: String) {
        phoneAssistant.openInstalledApp(packageName, label)
            .onSuccess { emitToast(it) }
            .onFailure { emitToast(it.message ?: "$label nahi khul paya.") }
    }

    fun setAlarm(hour: Int, minute: Int, label: String) {
        phoneAssistant.setAlarm(hour, minute, label)
            .onSuccess { emitToast(it) }
            .onFailure { emitToast(it.message ?: "Alarm app nahi mili.") }
    }

    fun createCalendarReminder(title: String, note: String = "") {
        phoneAssistant.createCalendarEvent(title, note)
            .onSuccess { emitToast(it) }
            .onFailure { emitToast(it.message ?: "Calendar app nahi mili.") }
    }

    fun openSettingsPage(action: String, label: String) {
        phoneAssistant.openSettingsPage(action, label)
            .onSuccess { emitToast(it) }
            .onFailure { emitToast(it.message ?: "$label nahi khul paya.") }
    }

    fun sharePlainText(text: String) {
        phoneAssistant.shareText(text)
            .onFailure { emitToast("Share nahi ho paya.") }
    }

    // --- Creator Studio, Live Translator & Personal Learning Mode ---
    fun openCreatorStudio() {
        _showSuperHubSheet.value = false
        _showCreatorSheet.value = true
    }

    fun closeCreatorStudio() {
        _showCreatorSheet.value = false
    }

    fun generateCreatorContent(
        module: CreatorModule,
        topic: String,
        optionsSummary: String = "",
        extraInstruction: String = ""
    ) {
        if (_creatorLoading.value) return
        val sub = subscriptionState.value
        val quota = usageQuota.value
        if (quota.creatorGenerationsToday >= sub.dailyCreatorLimit) {
            openPaywall(PaywallReason.CREATOR_LIMIT)
            return
        }
        _creatorLoading.value = true
        _creatorOutput.value = ""
        viewModelScope.launch {
            usageQuotaStore.incrementCreatorCount()
            val prompt = buildString {
                appendLine("Topic: $topic")
                if (extraInstruction.isNotBlank()) {
                    appendLine("Requirements: $extraInstruction")
                }
                appendLine()
                appendLine("Format cleanly with clear markdown headings and ready-to-use output.")
            }
            val result = geminiClient.generateSuperToolText(
                prompt = prompt,
                systemInstruction = module.systemPrompt,
                temperature = 0.85f
            )
            result.onSuccess { _creatorOutput.value = it }
                .onFailure { err -> emitToast(err.message ?: "Generate nahi ho paya.") }
            _creatorLoading.value = false
        }
    }

    fun saveCreatorDraft(
        module: CreatorModule,
        title: String,
        content: String,
        metaSummary: String
    ) {
        viewModelScope.launch {
            creatorDraftStore.saveDraft(
                moduleKey = module.key,
                moduleLabel = module.label,
                title = title,
                content = content,
                metaSummary = metaSummary
            )
            emitToast("${module.label} draft save ho gaya!")
        }
    }

    fun deleteCreatorDraft(id: String) {
        viewModelScope.launch {
            creatorDraftStore.deleteDraft(id)
            emitToast("Draft delete ho gaya.")
        }
    }

    // --- Subscription & Razorpay Checkout Actions ---
    fun openPaywall(reason: PaywallReason) {
        _paywallReason.value = reason
        _paywallMessage.value = null
        _paywallIsError.value = false
        _showPaywallSheet.value = true
    }

    fun closePaywall() {
        _showPaywallSheet.value = false
        _paywallMessage.value = null
        _paywallIsError.value = false
    }

    fun startRazorpayCheckout(activity: Activity?, billingCycle: BillingCycle) {
        if (_paywallProcessing.value) return
        if (activity == null) {
            _paywallIsError.value = true
            _paywallMessage.value = "Checkout screen open nahi ho paya. Dobara try karo."
            return
        }
        _paywallProcessing.value = true
        _paywallIsError.value = false
        _paywallMessage.value = "Razorpay order ready ho raha hai..."

        viewModelScope.launch {
            when (val created = subscriptionRepository.createSubscription(billingCycle)) {
                is CreateSubscriptionResult.Ready -> {
                    val launched = RazorpayPaymentBridge.openSubscriptionCheckout(
                        activity = activity,
                        keyId = created.razorpayKeyId,
                        subscriptionId = created.subscriptionId,
                        billingCycle = billingCycle,
                        userEmail = userEmail,
                        userName = settings.value.userName
                    )
                    if (launched.isFailure) {
                        _paywallProcessing.value = false
                        _paywallIsError.value = true
                        _paywallMessage.value = "Razorpay checkout open nahi ho paya. Dobara try karo."
                    } else {
                        _paywallMessage.value = "Razorpay checkout mein payment complete karo..."
                    }
                }
                is CreateSubscriptionResult.NotConfigured -> {
                    _paywallProcessing.value = false
                    _paywallIsError.value = true
                    _paywallMessage.value = created.message
                }
                is CreateSubscriptionResult.Failed -> {
                    _paywallProcessing.value = false
                    _paywallIsError.value = true
                    _paywallMessage.value = created.message
                }
            }
        }
    }

    fun refreshSubscriptionStatus() {
        if (_paywallProcessing.value) return
        _paywallProcessing.value = true
        _paywallIsError.value = false
        viewModelScope.launch {
            val result = subscriptionRepository.refreshSubscription()
            result.onSuccess { sub ->
                val msg = if (sub.isProActive) {
                    "CHETI AI Pro active hai!"
                } else {
                    "Current plan: ${sub.statusLabel}"
                }
                _paywallMessage.value = msg
                _paywallIsError.value = false
                emitToast(msg)
            }.onFailure {
                val msg = "Plan status refresh nahi ho paya. Internet check karo."
                _paywallMessage.value = msg
                _paywallIsError.value = true
            }
            _paywallProcessing.value = false
        }
    }

    fun openTranslatorSheet() {
        _showSuperHubSheet.value = false
        _showTranslatorSheet.value = true
    }

    fun closeTranslatorSheet() {
        _showTranslatorSheet.value = false
    }

    fun translateText(text: String, sourceLang: String, targetLang: String) {
        if (_translatorLoading.value) return
        _translatorLoading.value = true
        _translatorOutput.value = ""
        viewModelScope.launch {
            val sys = "You are a precise multilingual translator. Translate accurately into $targetLang preserving tone and meaning. Return ONLY the translation without extra commentary."
            val prompt = "Source language: $sourceLang\nTarget language: $targetLang\n\nText:\n$text"
            val result = geminiClient.generateSuperToolText(
                prompt = prompt,
                systemInstruction = sys,
                temperature = 0.3f
            )
            result.onSuccess { _translatorOutput.value = it }
                .onFailure { err -> emitToast(err.message ?: "Translate nahi ho paya.") }
            _translatorLoading.value = false
        }
    }

    fun openLearningSheet() {
        _showSuperHubSheet.value = false
        _showLearningSheet.value = true
    }

    fun closeLearningSheet() {
        _showLearningSheet.value = false
    }

    fun generateLearningLesson(topic: String, level: String) {
        if (_learningLoading.value) return
        _learningLoading.value = true
        _learningOutput.value = ""
        viewModelScope.launch {
            val sys = "You are a warm Indian personal teacher. Explain clearly in Hinglish with 3 practical examples and 1 quick daily practice exercise."
            val result = geminiClient.generateSuperToolText(
                prompt = "Teach a focused 5-minute daily lesson on '$topic' for a $level learner.",
                systemInstruction = sys,
                temperature = 0.6f
            )
            result.onSuccess {
                _learningOutput.value = it
                dailyLifeStore.recordLessonCompleted(topic)
            }.onFailure { err ->
                emitToast(err.message ?: "Lesson load nahi ho paya.")
            }
            _learningLoading.value = false
        }
    }

    fun generateLearningQuiz(topic: String, level: String) {
        if (_learningLoading.value) return
        _learningLoading.value = true
        _learningOutput.value = ""
        viewModelScope.launch {
            val sys = "Create a fun 5-question multiple-choice practice quiz in Hinglish with an Answer Key at the bottom."
            val result = geminiClient.generateSuperToolText(
                prompt = "Create a $level practice quiz for '$topic'.",
                systemInstruction = sys,
                temperature = 0.65f
            )
            result.onSuccess {
                _learningOutput.value = it
                dailyLifeStore.recordQuizSolved(topic)
            }.onFailure { err ->
                emitToast(err.message ?: "Quiz load nahi ho paya.")
            }
            _learningLoading.value = false
        }
    }

    fun speakToolText(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        speakWithActiveStyle(
            messageId = "tool_${System.currentTimeMillis()}",
            text = clean,
            isLiveMode = false
        )
    }

    // --- AI Image Generation & Editing Studio ---
    fun openImageGenerator(prefillPrompt: String = "") {
        if (prefillPrompt.isNotBlank()) {
            _imageGenPrompt.value = prefillPrompt
        } else if (_imageGenPrompt.value.isBlank() && _composerText.value.isNotBlank()) {
            _imageGenPrompt.value = _composerText.value.trim()
        }
        _imageGenError.value = null
        _showImageGenSheet.value = true
    }

    fun closeImageGenerator() {
        _showImageGenSheet.value = false
    }

    fun updateImageGenPrompt(value: String) {
        _imageGenPrompt.value = value
        if (_imageGenError.value != null) _imageGenError.value = null
    }

    fun updateImageGenStyle(style: ImageStylePreset) {
        _imageGenStyle.value = style
    }

    fun setImageGenInputUri(uri: Uri) {
        viewModelScope.launch {
            ImageStorageHelper.copyPickedImageToAppCache(appContext, uri)
                .onSuccess { cachedPath ->
                    _imageGenInputPath.value = cachedPath
                    _imageGenError.value = null
                    emitToast("Photo upload ho gayi! Ab edit instruction likho.")
                }
                .onFailure {
                    emitToast("Photo load nahi ho payi. Dusri image try karo.")
                }
        }
    }

    fun clearImageGenInputImage() {
        _imageGenInputPath.value = null
    }

    fun toggleImageMode() {
        val next = !_imageModeEnabled.value
        _imageModeEnabled.value = next
        emitToast(if (next) "Free Image Mode ON — prompt likh ke bhejo!" else "Chat Mode wapas ON.")
    }

    fun generateImageInStudio() {
        if (_imageGenLoading.value) return
        val prompt = _imageGenPrompt.value.trim()
        if (prompt.isEmpty()) {
            _imageGenError.value = "Image banane ke liye pehle prompt likho."
            return
        }

        val sub = subscriptionState.value
        val quota = usageQuota.value
        if (quota.imagesGeneratedToday >= sub.dailyImageLimit) {
            val friendly = if (sub.isProActive) {
                "Aaj ka Pro image limit (${sub.dailyImageLimit}/day) poora ho gaya hai. Kal phir milega!"
            } else {
                "Aaj ki ${sub.dailyImageLimit} free AI images use ho gayi hain. Kal phir free quota milega ya Pro upgrade karo."
            }
            _imageGenError.value = friendly
            if (!sub.isProActive) openPaywall(PaywallReason.IMAGE_LIMIT)
            return
        }

        val style = _imageGenStyle.value
        val inputPath = _imageGenInputPath.value
        _imageGenLoading.value = true
        _imageGenError.value = null

        viewModelScope.launch {
            val inputBitmap = inputPath?.let {
                ImageStorageHelper.loadScaledBitmapFromPathOrUri(appContext, it, maxSidePx = 1024)
            }

            // Use FreeImageClient (zero-key, no Blaze plan required) for text-to-image;
            // use GeminiImageClient for uploaded-photo editing / background replacement.
            val res = if (inputBitmap != null) {
                imageClient.generateOrEditImage(prompt, style, inputBitmap)
            } else {
                freeImageClient.generateImage(prompt, style)
            }

            when (res) {
                is ImageGenResult.Success -> {
                    usageQuotaStore.incrementImageCount()
                    ImageStorageHelper.saveGeneratedBitmapToAppStorage(
                        context = appContext,
                        bitmap = res.bitmap,
                        promptHint = res.effectivePrompt
                    ).onSuccess { att ->
                        _imageGenOutputAttachment.value = att
                        _imageGenError.value = null
                    }.onFailure { err ->
                        _imageGenError.value = err.message ?: "Generated image save nahi ho payi."
                    }
                }
                is ImageGenResult.QuotaExceeded -> {
                    _imageGenError.value = res.message
                    emitToast(res.message)
                }
                is ImageGenResult.Error -> {
                    _imageGenError.value = res.message
                }
            }
            _imageGenLoading.value = false
        }
    }

    fun sendStudioImageToChat() {
        val attachment = _imageGenOutputAttachment.value ?: return
        val prompt = _imageGenPrompt.value.trim()
        val style = _imageGenStyle.value
        _showImageGenSheet.value = false

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val chatId = _currentChatId.value ?: UUID.randomUUID().toString().also { newId ->
                val cleanTitle = prompt.replace("\n", " ").trim().take(54).ifBlank { "AI Image" }
                val createRes = repository.createChat(
                    ChatSession(id = newId, title = cleanTitle, createdAt = now, updatedAt = now)
                )
                if (createRes.isFailure) {
                    emitToast("Chat create nahi ho payi.")
                    return@launch
                }
                _currentChatId.value = newId
            }

            if (prompt.isNotBlank()) {
                repository.saveMessage(
                    ChatMessage(
                        id = UUID.randomUUID().toString(),
                        chatId = chatId,
                        role = MessageRole.USER,
                        text = prompt,
                        timestamp = now
                    )
                )
            }

            repository.saveMessage(
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    chatId = chatId,
                    role = MessageRole.MODEL,
                    text = "Ye rahi aapki **${style.label}** AI image!",
                    attachments = listOf(attachment),
                    timestamp = now + 1
                )
            )
        }
    }

    private suspend fun runImageGenerationInChat(
        chatId: String,
        prompt: String,
        style: ImageStylePreset,
        inputImagePath: String?
    ) {
        if (_isGeneratingImageInChat.value) return
        val sub = subscriptionState.value
        val quota = usageQuota.value
        if (quota.imagesGeneratedToday >= sub.dailyImageLimit) {
            val msg = if (sub.isProActive) {
                "Aaj ka Pro image quota (${sub.dailyImageLimit}/day) poora ho gaya hai. Kal dobara try karo!"
            } else {
                "Aaj ki ${sub.dailyImageLimit} free AI images poori ho gayi hain. Kal phir 3 free milengi, ya Pro se 25 images/day banao."
            }
            repository.saveMessage(
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    chatId = chatId,
                    role = MessageRole.MODEL,
                    text = msg,
                    timestamp = System.currentTimeMillis(),
                    isError = true
                )
            )
            if (!sub.isProActive) openPaywall(PaywallReason.IMAGE_LIMIT)
            return
        }

        _isGeneratingImageInChat.value = true
        try {
            val inputBitmap = inputImagePath?.let {
                ImageStorageHelper.loadScaledBitmapFromPathOrUri(appContext, it, maxSidePx = 1024)
            }
            val res = if (inputBitmap != null) {
                imageClient.generateOrEditImage(prompt, style, inputBitmap)
            } else {
                freeImageClient.generateImage(prompt, style)
            }
            when (res) {
                is ImageGenResult.Success -> {
                    usageQuotaStore.incrementImageCount()
                    ImageStorageHelper.saveGeneratedBitmapToAppStorage(
                        context = appContext,
                        bitmap = res.bitmap,
                        promptHint = res.effectivePrompt
                    ).onSuccess { att ->
                        repository.saveMessage(
                            ChatMessage(
                                id = UUID.randomUUID().toString(),
                                chatId = chatId,
                                role = MessageRole.MODEL,
                                text = "Lo, aapki **${style.label}** image ready hai!",
                                attachments = listOf(att),
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }.onFailure { err ->
                        repository.saveMessage(
                            ChatMessage(
                                id = UUID.randomUUID().toString(),
                                chatId = chatId,
                                role = MessageRole.MODEL,
                                text = err.message ?: "Image save nahi ho payi.",
                                timestamp = System.currentTimeMillis(),
                                isError = true
                            )
                        )
                    }
                }
                is ImageGenResult.QuotaExceeded -> {
                    repository.saveMessage(
                        ChatMessage(
                            id = UUID.randomUUID().toString(),
                            chatId = chatId,
                            role = MessageRole.MODEL,
                            text = res.message,
                            timestamp = System.currentTimeMillis(),
                            isError = true
                        )
                    )
                }
                is ImageGenResult.Error -> {
                    repository.saveMessage(
                        ChatMessage(
                            id = UUID.randomUUID().toString(),
                            chatId = chatId,
                            role = MessageRole.MODEL,
                            text = res.message,
                            timestamp = System.currentTimeMillis(),
                            isError = true
                        )
                    )
                }
            }
        } finally {
            _isGeneratingImageInChat.value = false
        }
    }

    fun regenerateImageFromChatMessage(aiMessage: ChatMessage) {
        val chatId = _currentChatId.value ?: return
        val history = currentMessages.value
        val aiIndex = history.indexOfFirst { it.id == aiMessage.id }
        val userPromptMsg = if (aiIndex > 0) {
            history.take(aiIndex).lastOrNull { it.role == MessageRole.USER }
        } else null
        val prompt = userPromptMsg?.text?.trim().orEmpty()
        if (prompt.isEmpty()) {
            openImageGenerator()
            return
        }
        val refImagePath = userPromptMsg?.attachments
            ?.firstOrNull { it.isImage && !it.localPreviewUri.isNullOrBlank() }
            ?.localPreviewUri

        viewModelScope.launch {
            runImageGenerationInChat(
                chatId = chatId,
                prompt = prompt,
                style = GeminiImageClient.inferStyleFromPrompt(prompt),
                inputImagePath = refImagePath
            )
        }
    }

    fun downloadImageToGallery(localFilePath: String) {
        viewModelScope.launch {
            ImageStorageHelper.saveImageToGallery(appContext, localFilePath)
                .onSuccess { msg -> emitToast(msg) }
                .onFailure { err -> emitToast(err.message ?: "Image save nahi ho payi.") }
        }
    }

    override fun onCleared() {
        connectivityMonitor.unregister()
        geminiClient.cancelActiveStream()
        voiceManager.release()
        super.onCleared()
    }
}
