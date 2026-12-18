package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.credentials.CredentialManager
import com.example.data.model.ChatPersona
import com.example.data.model.GeminiModel
import com.example.data.model.VoicePlaybackStatus
import com.example.data.model.VoiceSpeed
import com.example.ui.auth.signOutUser
import com.example.ui.components.ChatComposer
import com.example.ui.components.ChatDrawerContent
import com.example.ui.components.ChatMessageList
import com.example.ui.components.ChetiLogoBadge
import com.example.ui.components.CreatorStudioSheet
import com.example.ui.components.DailyLifeSheet
import com.example.ui.components.LearningModeSheet
import com.example.ui.components.LiveVoiceConversationSheet
import com.example.ui.components.MemoryManagerSheet
import com.example.ui.components.PersonalityVoiceStudioSheet
import com.example.ui.components.PhoneAssistantSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.components.SuperAiHubSheet
import com.example.ui.components.TranslatorSheet
import com.example.ui.components.VoiceControlBar
import com.example.ui.components.VoiceSettingsSheet
import com.example.ui.components.WelcomeView
import com.example.ui.theme.ChetiTheme
import kotlinx.coroutines.launch

@Composable
fun ChetiChatScreen(viewModel: ChetiViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val chats by viewModel.filteredChats.collectAsStateWithLifecycle()
    val currentChatId by viewModel.currentChatId.collectAsStateWithLifecycle()
    val messages by viewModel.currentMessages.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val composerText by viewModel.composerText.collectAsStateWithLifecycle()
    val pendingAttachments by viewModel.pendingAttachments.collectAsStateWithLifecycle()
    val streamingState by viewModel.streamingState.collectAsStateWithLifecycle()
    val followUpSuggestions by viewModel.followUpSuggestions.collectAsStateWithLifecycle()
    val inChatSearchOpen by viewModel.inChatSearchOpen.collectAsStateWithLifecycle()
    val inChatSearchQuery by viewModel.inChatSearchQuery.collectAsStateWithLifecycle()
    val inChatMatchIds by viewModel.inChatMatchIds.collectAsStateWithLifecycle()
    val activeMatchIndex by viewModel.activeMatchIndex.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettingsSheet.collectAsStateWithLifecycle()
    val showVoiceSettings by viewModel.showVoiceSettingsSheet.collectAsStateWithLifecycle()
    val showStudio by viewModel.showStudioSheet.collectAsStateWithLifecycle()
    val showLiveVoice by viewModel.showLiveVoiceSheet.collectAsStateWithLifecycle()
    val showMemory by viewModel.showMemorySheet.collectAsStateWithLifecycle()
    val showSuperHub by viewModel.showSuperHubSheet.collectAsStateWithLifecycle()
    val showDailyLife by viewModel.showDailyLifeSheet.collectAsStateWithLifecycle()
    val showPhoneAssistant by viewModel.showPhoneAssistantSheet.collectAsStateWithLifecycle()
    val showCreator by viewModel.showCreatorSheet.collectAsStateWithLifecycle()
    val showTranslator by viewModel.showTranslatorSheet.collectAsStateWithLifecycle()
    val showLearning by viewModel.showLearningSheet.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val dailyLifeItems by viewModel.dailyLifeItems.collectAsStateWithLifecycle()
    val learningProgress by viewModel.learningProgress.collectAsStateWithLifecycle()
    val deviceStatus by viewModel.deviceStatus.collectAsStateWithLifecycle()
    val creatorLoading by viewModel.creatorLoading.collectAsStateWithLifecycle()
    val creatorOutput by viewModel.creatorOutput.collectAsStateWithLifecycle()
    val translatorLoading by viewModel.translatorLoading.collectAsStateWithLifecycle()
    val translatorOutput by viewModel.translatorOutput.collectAsStateWithLifecycle()
    val learningLoading by viewModel.learningLoading.collectAsStateWithLifecycle()
    val learningOutput by viewModel.learningOutput.collectAsStateWithLifecycle()
    val handsFreeAutoListen by viewModel.handsFreeAutoListen.collectAsStateWithLifecycle()
    val pendingMemoryCandidate by viewModel.pendingMemoryCandidate.collectAsStateWithLifecycle()
    val voiceSettings by viewModel.voiceSettings.collectAsStateWithLifecycle()
    val companionSettings by viewModel.companionSettings.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val detectedMood by viewModel.detectedMood.collectAsStateWithLifecycle()
    val liveVoicePhase by viewModel.liveVoicePhase.collectAsStateWithLifecycle()
    val liveUserTranscript by viewModel.liveUserTranscript.collectAsStateWithLifecycle()
    val liveAiReply by viewModel.liveAiReply.collectAsStateWithLifecycle()
    val liveStatusHint by viewModel.liveStatusHint.collectAsStateWithLifecycle()
    val micRmsLevel by viewModel.micRmsLevel.collectAsStateWithLifecycle()
    val voicePlaybackState by viewModel.voicePlaybackState.collectAsStateWithLifecycle()
    val androidVoiceInfo by viewModel.androidVoiceInfo.collectAsStateWithLifecycle()
    val isListening by viewModel.speechHelper.isListening.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.speechHelper.partialTranscript.collectAsStateWithLifecycle()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Stop playback and live voice cleanly if user leaves the chat screen
    DisposableEffect(Unit) {
        onDispose {
            viewModel.endLiveConversation()
            viewModel.stopVoice()
        }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val listState = rememberLazyListState()

    val highlightedMessageId = inChatMatchIds.getOrNull(activeMatchIndex)

    // Scroll to active search match when jumping prev/next
    LaunchedEffect(highlightedMessageId, messages.size) {
        if (highlightedMessageId != null) {
            val idx = messages.indexOfFirst { it.id == highlightedMessageId }
            if (idx >= 0) {
                listState.animateScrollToItem(idx)
            }
        }
    }

    // SAF Markdown export
    var pendingExportContent by remember { mutableStateOf<String?>(null) }
    val exportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val md = pendingExportContent
        pendingExportContent = null
        if (uri != null && md != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(md.toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
            viewModel.showMessage(
                if (ok) "Chat Markdown file save ho gayi!" else "Export save nahi ho paya."
            )
        }
    }

    // SAF JSON Backup Export
    var pendingBackupJson by remember { mutableStateOf<String?>(null) }
    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingBackupJson
        pendingBackupJson = null
        if (uri != null && json != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
            viewModel.showMessage(
                if (ok) "Backup JSON save ho gaya!" else "Backup save nahi ho paya."
            )
        }
    }

    // SAF JSON Backup Import
    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importJsonBackupFromUri(uri)
        }
    }

    // Zero-permission Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachUri(uri, forceImage = true)
        }
    }

    // Code/Text file picker
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.attachUri(uri, forceImage = false)
        }
    }

    // Runtime RECORD_AUDIO permission flow (for dictation & Live Voice)
    var pendingLiveVoiceAfterPerm by remember { mutableStateOf(false) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val startLive = pendingLiveVoiceAfterPerm
        pendingLiveVoiceAfterPerm = false
        if (granted) {
            if (startLive) viewModel.startLiveConversation()
            else viewModel.startVoiceInput()
        } else {
            viewModel.showMessage("Voice feature ke liye mic permission chahiye.")
        }
    }

    // Runtime POST_NOTIFICATIONS permission flow (Android 13+ local task reminders)
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingNotificationAction
        pendingNotificationAction = null
        if (granted) {
            action?.invoke()
        } else {
            viewModel.showMessage("Task reminder ke liye notification permission chahiye.")
        }
    }

    val scheduleWithNotificationPerm: (com.example.data.local.DailyLifeItem, Long, String) -> Unit =
        { item, triggerAtMillis, label ->
            val doSchedule = { viewModel.scheduleTaskNotification(item, triggerAtMillis, label) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    doSchedule()
                } else {
                    pendingNotificationAction = doSchedule
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            } else {
                doSchedule()
            }
        }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.exportEvents.collect { (fileName, markdown) ->
            pendingExportContent = markdown
            exportDocLauncher.launch(fileName)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.backupExportEvents.collect { (fileName, json) ->
            pendingBackupJson = json
            backupExportLauncher.launch(fileName)
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    BackHandler(enabled = !drawerState.isOpen && inChatSearchOpen) {
        viewModel.toggleInChatSearch()
    }

    BackHandler(enabled = !drawerState.isOpen && !inChatSearchOpen && currentChatId != null) {
        viewModel.startNewChat()
    }

    val handleMicClick: () -> Unit = {
        if (isListening) {
            viewModel.stopVoiceInput()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.startVoiceInput()
            } else {
                pendingLiveVoiceAfterPerm = false
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val handleLiveVoiceClick: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startLiveConversation()
        } else {
            pendingLiveVoiceAfterPerm = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val handleSignOut: () -> Unit = {
        viewModel.prepareForSignOut()
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    val drawerBody: @Composable (closeOnSelect: Boolean) -> Unit = { closeOnSelect ->
        ChatDrawerContent(
            userName = settings.userName,
            userEmail = viewModel.userEmail,
            userPhotoUrl = viewModel.userPhotoUrl,
            chats = chats,
            selectedChatId = currentChatId,
            searchQuery = searchQuery,
            onSearchChange = viewModel::updateSearchQuery,
            onNewChat = {
                viewModel.startNewChat()
                if (closeOnSelect) scope.launch { drawerState.close() }
            },
            onSelectChat = { chatId ->
                viewModel.selectChat(chatId)
                if (closeOnSelect) scope.launch { drawerState.close() }
            },
            onRenameChat = viewModel::renameChat,
            onTogglePinChat = viewModel::togglePinChat,
            onDeleteChat = viewModel::deleteChat,
            onOpenSettings = {
                if (closeOnSelect) scope.launch { drawerState.close() }
                viewModel.openSettings()
            },
            onSignOut = {
                if (closeOnSelect) scope.launch { drawerState.close() }
                handleSignOut()
            }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpanded = maxWidth >= 840.dp

        val mainContent: @Composable () -> Unit = {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    ChetiTopBar(
                        showMenuButton = !isExpanded,
                        selectedModel = settings.model,
                        selectedPersona = settings.persona,
                        hasMessages = messages.isNotEmpty(),
                        inChatSearchOpen = inChatSearchOpen,
                        darkTheme = settings.darkTheme,
                        voiceActive = voicePlaybackState.status != VoicePlaybackStatus.IDLE ||
                            voiceSettings.autoSpeak,
                        onOpenMenu = { scope.launch { drawerState.open() } },
                        onSelectModel = viewModel::selectModel,
                        onOpenSuperHub = viewModel::openSuperHub,
                        onOpenVoiceSettings = viewModel::openStudio,
                        onToggleSearch = viewModel::toggleInChatSearch,
                        onExportChat = viewModel::exportCurrentChat,
                        onToggleTheme = viewModel::toggleTheme
                    )

                    // Honest Offline Mode Banner
                    AnimatedVisibility(visible = !isOnline) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("offline_mode_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiOff,
                                    contentDescription = "Offline Mode",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Offline Mode — saved chats, Daily Life tasks/notes aur Android TTS kaam karenge.",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }

                    // Collapsible In-Chat Search Bar
                    AnimatedVisibility(visible = inChatSearchOpen && messages.isNotEmpty()) {
                        InChatSearchBar(
                            query = inChatSearchQuery,
                            matchCount = inChatMatchIds.size,
                            activeIndex = activeMatchIndex,
                            onQueryChange = viewModel::updateInChatSearchQuery,
                            onPrev = viewModel::prevSearchMatch,
                            onNext = viewModel::nextSearchMatch,
                            onClose = viewModel::toggleInChatSearch
                        )
                    }

                    // Active Hindi Female Voice Control Bar
                    VoiceControlBar(
                        playbackState = voicePlaybackState,
                        voiceSettings = voiceSettings,
                        onPause = viewModel::pauseVoice,
                        onResume = viewModel::resumeVoice,
                        onStop = viewModel::stopVoice,
                        onToggleAutoSpeak = viewModel::toggleAutoSpeak,
                        onCycleSpeed = {
                            val speeds = VoiceSpeed.entries
                            val next = speeds[(voiceSettings.speed.ordinal + 1) % speeds.size]
                            viewModel.selectVoiceSpeed(next)
                        },
                        onOpenVoiceSettings = viewModel::openStudio
                    )

                    HorizontalDivider(color = ChetiTheme.extended.subtleBorder)

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        val isNewChatEmpty = messages.isEmpty() &&
                            !(streamingState.isStreaming && streamingState.activeChatId == currentChatId)
                        AnimatedContent(
                            targetState = isNewChatEmpty,
                            transitionSpec = {
                                (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)))
                                    .togetherWith(fadeOut(tween(160)))
                            },
                            label = "welcome_to_chat_transition"
                        ) { showWelcome ->
                            if (showWelcome) {
                                WelcomeView(
                                    userName = settings.userName,
                                    selectedPersona = settings.persona,
                                    onSelectPersona = viewModel::selectPersona,
                                    onSuggestionClick = { prompt -> viewModel.sendPrompt(prompt) }
                                )
                            } else {
                                ChatMessageList(
                                    messages = messages,
                                    streamingState = streamingState,
                                    activeChatId = currentChatId,
                                    voicePlaybackState = voicePlaybackState,
                                    followUpSuggestions = followUpSuggestions,
                                    highlightedMessageId = highlightedMessageId,
                                    listState = listState,
                                    onCopyToast = { viewModel.showMessage("Copy ho gaya!") },
                                    onToggleReadAloud = viewModel::toggleReadAloud,
                                    onPauseVoice = viewModel::pauseVoice,
                                    onResumeVoice = viewModel::resumeVoice,
                                    onStopVoice = viewModel::stopVoice,
                                    onRegenerateLast = viewModel::regenerateLastResponse,
                                    onEditAndResend = viewModel::editUserMessageAndResend,
                                    onBranchChat = viewModel::branchChatFromMessage,
                                    onFollowUpClick = { prompt -> viewModel.sendPrompt(prompt) }
                                )
                            }
                        }
                    }

                    // Privacy-First Memory Approval Suggestion Banner
                    AnimatedVisibility(visible = pendingMemoryCandidate != null) {
                        val candidate = pendingMemoryCandidate
                        if (candidate != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .testTag("memory_approval_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Psychology,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Yaad rakh loon?",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = "${candidate.label}: ${candidate.value}",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Medium
                                            )
                                        )
                                    }
                                    TextButton(
                                        onClick = viewModel::dismissPendingMemory,
                                        modifier = Modifier.testTag("memory_ignore_button")
                                    ) {
                                        Text("Nahi")
                                    }
                                    TextButton(
                                        onClick = viewModel::approvePendingMemory,
                                        modifier = Modifier.testTag("memory_save_button")
                                    ) {
                                        Text("Save", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    ChatComposer(
                        text = composerText,
                        attachments = pendingAttachments,
                        isStreaming = streamingState.isStreaming && streamingState.activeChatId == currentChatId,
                        isListening = isListening,
                        partialTranscript = partialTranscript,
                        onTextChange = viewModel::updateComposerText,
                        onSend = { viewModel.sendPrompt() },
                        onStop = viewModel::stopStreaming,
                        onPickPhoto = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPickFile = {
                            filePickerLauncher.launch(arrayOf("*/*"))
                        },
                        onRemoveAttachment = viewModel::removeAttachment,
                        onMicClick = handleMicClick,
                        onLiveVoiceClick = handleLiveVoiceClick,
                        applyNavigationBarsInset = false
                    )

                    // Compact M3 Bottom Navigation Bar (Chat • Hub • Daily Life)
                    val pendingTaskCount = dailyLifeItems.count { !it.completed }
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 2.dp
                    ) {
                        NavigationBarItem(
                            selected = !showSuperHub && !showDailyLife,
                            onClick = {
                                viewModel.closeSuperHub()
                                viewModel.closeDailyLifeSheet()
                            },
                            icon = {
                                Icon(
                                    imageVector = if (!showSuperHub && !showDailyLife) {
                                        Icons.Rounded.ChatBubble
                                    } else {
                                        Icons.Outlined.ChatBubbleOutline
                                    },
                                    contentDescription = "Chat"
                                )
                            },
                            label = { Text("Chat") },
                            modifier = Modifier.testTag("bottom_nav_chat")
                        )
                        NavigationBarItem(
                            selected = showSuperHub,
                            onClick = {
                                viewModel.closeDailyLifeSheet()
                                viewModel.openSuperHub()
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.GridView,
                                    contentDescription = "Super AI Hub"
                                )
                            },
                            label = { Text("Hub") },
                            modifier = Modifier.testTag("bottom_nav_hub")
                        )
                        NavigationBarItem(
                            selected = showDailyLife,
                            onClick = {
                                viewModel.closeSuperHub()
                                viewModel.openDailyLifeSheet()
                            },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (pendingTaskCount > 0) {
                                            Badge {
                                                Text(
                                                    text = if (pendingTaskCount > 9) "9+" else pendingTaskCount.toString()
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Checklist,
                                        contentDescription = "Daily Life"
                                    )
                                }
                            },
                            label = { Text("Daily") },
                            modifier = Modifier.testTag("bottom_nav_daily")
                        )
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 62.dp, start = 16.dp, end = 16.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (isExpanded) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        drawerContainerColor = ChetiTheme.extended.sidebarBg,
                        modifier = Modifier.width(300.dp)
                    ) {
                        drawerBody(false)
                    }
                },
                content = mainContent
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                scrimColor = Color.Black.copy(alpha = 0.6f),
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = ChetiTheme.extended.sidebarBg
                    ) {
                        drawerBody(true)
                    }
                },
                content = mainContent
            )
        }
    }

    if (showSettings) {
        SettingsSheet(
            currentSettings = settings,
            voiceSettings = voiceSettings,
            companionSettings = companionSettings,
            memoryCount = memories.size,
            userEmail = viewModel.userEmail,
            onDismiss = viewModel::closeSettings,
            onSave = viewModel::saveSettings,
            onOpenVoiceSettings = {
                viewModel.closeSettings()
                viewModel.openVoiceSettings()
            },
            onOpenStudio = {
                viewModel.closeSettings()
                viewModel.openStudio()
            },
            onOpenMemory = {
                viewModel.closeSettings()
                viewModel.openMemorySheet()
            },
            onToggleAutoSpeak = viewModel::toggleAutoSpeak,
            onExportBackup = { viewModel.requestJsonBackupExport() },
            onImportBackup = { backupImportLauncher.launch(arrayOf("application/json", "*/*")) },
            onDeleteAllChats = { viewModel.deleteAllChats() },
            onSignOut = {
                viewModel.closeSettings()
                handleSignOut()
            }
        )
    }

    if (showVoiceSettings) {
        VoiceSettingsSheet(
            currentSettings = voiceSettings,
            playbackState = voicePlaybackState,
            androidVoiceInfo = androidVoiceInfo,
            onDismiss = viewModel::closeVoiceSettings,
            onSave = viewModel::saveVoiceSettings,
            onProbeGender = viewModel::probeAndroidVoiceForGender,
            onTestVoice = { preview -> viewModel.testVoice(preview) },
            onStopVoice = viewModel::stopVoice,
            onLiveVolumeChange = viewModel::setVoiceVolumePercent,
            onBoostPhoneVolume = viewModel::boostPhoneVolumeMax
        )
    }

    if (showStudio) {
        PersonalityVoiceStudioSheet(
            companionSettings = companionSettings,
            voiceSettings = voiceSettings,
            playbackState = voicePlaybackState,
            androidVoiceInfo = androidVoiceInfo,
            onDismiss = viewModel::closeStudio,
            onProbeGender = viewModel::probeAndroidVoiceForGender,
            onPreviewStyle = { preset, previewVoice ->
                viewModel.previewVoiceStyle(preset, previewVoice)
            },
            onStopVoice = viewModel::stopVoice,
            onLiveVolumeChange = viewModel::setVoiceVolumePercent,
            onBoostPhoneVolume = viewModel::boostPhoneVolumeMax,
            onSave = viewModel::saveStudioSettings,
            onReset = viewModel::resetStudioSettings
        )
    }

    if (showLiveVoice) {
        val activeStyle = companionSettings.styleFor(voiceSettings.gender)
        LiveVoiceConversationSheet(
            phase = liveVoicePhase,
            statusHint = liveStatusHint,
            activeStyle = activeStyle,
            personalityMode = companionSettings.personalityMode,
            detectedMood = detectedMood,
            micRmsLevel = micRmsLevel,
            volumePercent = voiceSettings.volumePercent,
            liveUserTranscript = liveUserTranscript,
            liveAiReply = liveAiReply,
            gender = voiceSettings.gender,
            avatarStyleIndex = companionSettings.avatarStyleIndex,
            handsFreeAutoListen = handsFreeAutoListen,
            onToggleHandsFree = viewModel::toggleHandsFreeAutoListen,
            onVolumeChange = viewModel::setVoiceVolumePercent,
            onBoostPhoneVolume = viewModel::boostPhoneVolumeMax,
            onTapMicOrInterrupt = viewModel::interruptAndListen,
            onPauseResume = viewModel::pauseResumeLiveVoice,
            onStopAudio = viewModel::stopLiveAudioOnly,
            onOpenStudio = {
                viewModel.endLiveConversation()
                viewModel.openStudio()
            },
            onEndConversation = viewModel::endLiveConversation
        )
    }

    if (showMemory) {
        MemoryManagerSheet(
            memoryEnabled = companionSettings.memoryEnabled,
            privateMode = companionSettings.privateMode,
            memories = memories,
            onDismiss = viewModel::closeMemorySheet,
            onToggleMemoryEnabled = viewModel::toggleMemoryEnabled,
            onTogglePrivateMode = viewModel::togglePrivateMode,
            onAddMemory = viewModel::addMemory,
            onUpdateMemory = viewModel::updateMemory,
            onDeleteMemory = viewModel::deleteMemory,
            onClearAll = viewModel::clearAllMemories
        )
    }

    if (showSuperHub) {
        SuperAiHubSheet(
            companionSettings = companionSettings,
            voiceGender = voiceSettings.gender,
            isOnline = isOnline,
            taskPendingCount = dailyLifeItems.count { !it.completed },
            memoryCount = memories.size,
            onDismiss = viewModel::closeSuperHub,
            onSelectExpert = viewModel::selectExpert,
            onCycleAvatarStyle = viewModel::cycleAvatarStyle,
            onOpenLiveVoice = {
                viewModel.closeSuperHub()
                handleLiveVoiceClick()
            },
            onOpenStudio = {
                viewModel.closeSuperHub()
                viewModel.openStudio()
            },
            onOpenCreator = viewModel::openCreatorStudio,
            onOpenDailyLife = viewModel::openDailyLifeSheet,
            onOpenPhoneAssistant = viewModel::openPhoneAssistant,
            onOpenTranslator = viewModel::openTranslatorSheet,
            onOpenLearning = viewModel::openLearningSheet,
            onOpenMemory = {
                viewModel.closeSuperHub()
                viewModel.openMemorySheet()
            }
        )
    }

    if (showDailyLife) {
        DailyLifeSheet(
            items = dailyLifeItems,
            onDismiss = viewModel::closeDailyLifeSheet,
            onAdd = viewModel::addDailyItem,
            onUpdate = viewModel::updateDailyItem,
            onToggleComplete = viewModel::toggleDailyComplete,
            onDelete = viewModel::deleteDailyItem,
            onCreateCalendarReminder = viewModel::createCalendarReminder,
            onScheduleNotification = scheduleWithNotificationPerm
        )
    }

    if (showPhoneAssistant) {
        PhoneAssistantSheet(
            status = deviceStatus,
            onDismiss = viewModel::closePhoneAssistant,
            onRefreshStatus = viewModel::refreshDeviceStatus,
            onToggleFlashlight = viewModel::toggleFlashlight,
            onOpenApp = viewModel::openInstalledApp,
            onSetAlarm = viewModel::setAlarm,
            onCreateCalendarReminder = { title -> viewModel.createCalendarReminder(title) },
            onOpenSettingsPage = viewModel::openSettingsPage,
            onBoostPhoneVolume = viewModel::boostPhoneVolumeMax
        )
    }

    if (showCreator) {
        CreatorStudioSheet(
            isGenerating = creatorLoading,
            outputText = creatorOutput,
            onDismiss = viewModel::closeCreatorStudio,
            onGenerate = viewModel::generateCreatorContent,
            onShareText = viewModel::sharePlainText,
            onSendToChat = { text ->
                viewModel.closeCreatorStudio()
                viewModel.sendPrompt(overrideText = "Isko aur better banao:\n\n$text")
            },
            onCopiedToast = { viewModel.showMessage("Copy ho gaya!") }
        )
    }

    if (showTranslator) {
        TranslatorSheet(
            isTranslating = translatorLoading,
            translatedText = translatorOutput,
            onDismiss = viewModel::closeTranslatorSheet,
            onTranslate = viewModel::translateText,
            onSpeakText = viewModel::speakToolText,
            onShareText = viewModel::sharePlainText,
            onCopiedToast = { viewModel.showMessage("Translation copy ho gaya!") }
        )
    }

    if (showLearning) {
        LearningModeSheet(
            progress = learningProgress,
            isGenerating = learningLoading,
            outputText = learningOutput,
            onDismiss = viewModel::closeLearningSheet,
            onGenerateLesson = viewModel::generateLearningLesson,
            onGenerateQuiz = viewModel::generateLearningQuiz,
            onSpeakText = viewModel::speakToolText
        )
    }
}

@Composable
private fun InChatSearchBar(
    query: String,
    matchCount: Int,
    activeIndex: Int,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    val extended = ChetiTheme.extended
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("in_chat_search_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = { Text("Is chat mein dhoondho...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = extended.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                },
                textStyle = MaterialTheme.typography.bodyMedium,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("in_chat_search_input")
            )
            if (query.isNotBlank()) {
                Text(
                    text = if (matchCount == 0) "0/0" else "${activeIndex + 1}/$matchCount",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (matchCount == 0) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
            IconButton(
                onClick = onPrev,
                enabled = matchCount > 0,
                modifier = Modifier.testTag("search_prev_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Pichhla match"
                )
            }
            IconButton(
                onClick = onNext,
                enabled = matchCount > 0,
                modifier = Modifier.testTag("search_next_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Agla match"
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Search band karo"
                )
            }
        }
    }
}

@Composable
private fun ChetiTopBar(
    showMenuButton: Boolean,
    selectedModel: GeminiModel,
    selectedPersona: ChatPersona,
    hasMessages: Boolean,
    inChatSearchOpen: Boolean,
    darkTheme: Boolean,
    voiceActive: Boolean,
    onOpenMenu: () -> Unit,
    onSelectModel: (GeminiModel) -> Unit,
    onOpenSuperHub: () -> Unit,
    onOpenVoiceSettings: () -> Unit,
    onToggleSearch: () -> Unit,
    onExportChat: () -> Unit,
    onToggleTheme: () -> Unit
) {
    var modelMenuExpanded by remember { mutableStateOf(false) }
    val extended = ChetiTheme.extended

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showMenuButton) {
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.testTag("menu_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "Chats menu kholo",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        } else {
            Spacer(modifier = Modifier.width(12.dp))
        }

        Box {
            Surface(
                onClick = { modelMenuExpanded = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extended.subtleBorder),
                modifier = Modifier.testTag("model_selector_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChetiLogoBadge(size = 22.dp, cornerRadius = 7.dp, showGlow = false)
                    Text(
                        text = if (selectedPersona != ChatPersona.GENERAL) {
                            "${selectedModel.shortLabel} · ${selectedPersona.label}"
                        } else {
                            selectedModel.shortLabel
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Model badlo",
                        tint = extended.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = modelMenuExpanded,
                onDismissRequest = { modelMenuExpanded = false }
            ) {
                GeminiModel.entries.forEach { model ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = model.displayName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (model == selectedModel) FontWeight.Bold
                                        else FontWeight.Normal,
                                        color = if (model == selectedModel) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Text(
                                    text = model.description,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = extended.mutedText
                                    )
                                )
                            }
                        },
                        onClick = {
                            modelMenuExpanded = false
                            onSelectModel(model)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        if (hasMessages) {
            IconButton(
                onClick = onToggleSearch,
                modifier = Modifier.testTag("in_chat_search_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Chat mein dhoondho",
                    tint = if (inChatSearchOpen) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(
                onClick = onExportChat,
                modifier = Modifier.testTag("export_markdown_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.FileDownload,
                    contentDescription = "Markdown export",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        IconButton(
            onClick = onOpenSuperHub,
            modifier = Modifier.testTag("top_super_hub_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.GridView,
                contentDescription = "Super AI Hub kholo",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(21.dp)
            )
        }

        IconButton(
            onClick = onOpenVoiceSettings,
            modifier = Modifier.testTag("top_voice_settings_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.RecordVoiceOver,
                contentDescription = "Hindi Voice Settings kholo",
                tint = if (voiceActive) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(21.dp)
            )
        }

        IconButton(
            onClick = onToggleTheme,
            modifier = Modifier.testTag("top_theme_toggle_button")
        ) {
            Icon(
                imageVector = if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = "Theme badlo",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}
