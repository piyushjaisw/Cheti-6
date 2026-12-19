package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.AttachmentItem
import com.example.data.model.ChatMessage
import com.example.data.model.GroundingSource
import com.example.data.model.MessageRole
import com.example.data.model.VoicePlaybackState
import com.example.data.model.VoicePlaybackStatus
import com.example.ui.StreamingUiState
import com.example.ui.theme.ChetiTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatMessageList(
    messages: List<ChatMessage>,
    streamingState: StreamingUiState,
    activeChatId: String?,
    voicePlaybackState: VoicePlaybackState,
    followUpSuggestions: List<String>,
    highlightedMessageId: String?,
    listState: LazyListState,
    onCopyToast: () -> Unit,
    onToggleReadAloud: (ChatMessage) -> Unit,
    onPauseVoice: () -> Unit,
    onResumeVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onRegenerateLast: () -> Unit,
    onEditAndResend: (ChatMessage, String) -> Unit,
    onBranchChat: (ChatMessage) -> Unit,
    onFollowUpClick: (String) -> Unit,
    isGeneratingImageInChat: Boolean = false,
    onDownloadImage: (String) -> Unit = {},
    onRegenerateImage: (ChatMessage) -> Unit = {},
    allSearchMatchIds: Set<String> = emptySet(),
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val isStreamingInCurrentChat = streamingState.isStreaming &&
        streamingState.activeChatId == activeChatId
    val showStreamingItem = isStreamingInCurrentChat &&
        messages.none { it.id == streamingState.messageId }

    val isNearBottom by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val total = layout.totalItemsCount
            if (total == 0) true
            else {
                val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= total - 2
            }
        }
    }

    LaunchedEffect(messages.size, streamingState.partialText.length, showStreamingItem, isGeneratingImageInChat) {
        val totalItems = messages.size + (if (showStreamingItem) 1 else 0) + (if (isGeneratingImageInChat) 1 else 0)
        if (totalItems > 0 && isNearBottom) {
            listState.scrollToItem(totalItems - 1)
        }
    }

    var editingMessageId by remember { mutableStateOf<String?>(null) }
    var editingText by remember { mutableStateOf("") }
    var fullScreenImagePath by remember { mutableStateOf<String?>(null) }
    val lastModelIndex = messages.indexOfLast { it.role == MessageRole.MODEL }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("chat_message_list"),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            itemsIndexed(
                items = messages,
                key = { _, msg -> msg.id }
            ) { index, message ->
                val isActiveMatch = highlightedMessageId == message.id
                val isSecondaryMatch = !isActiveMatch && message.id in allSearchMatchIds
                Box(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth()
                        .then(
                            when {
                                isActiveMatch -> Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(
                                        2.dp,
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(18.dp)
                                    )
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f))
                                    .padding(8.dp)
                                isSecondaryMatch -> Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
                                        RoundedCornerShape(18.dp)
                                    )
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.10f))
                                    .padding(6.dp)
                                else -> Modifier
                            }
                        )
                ) {
                    if (message.role == MessageRole.USER) {
                        UserMessageBubble(
                            message = message,
                            isEditing = editingMessageId == message.id,
                            editText = editingText,
                            canEdit = !isStreamingInCurrentChat,
                            onEditTextChange = { editingText = it },
                            onStartEdit = {
                                editingMessageId = message.id
                                editingText = message.text
                            },
                            onCancelEdit = { editingMessageId = null },
                            onSaveAndResend = {
                                editingMessageId = null
                                onEditAndResend(message, editingText)
                            },
                            onBranch = { onBranchChat(message) }
                        )
                    } else {
                        val msgVoiceStatus = if (voicePlaybackState.messageId == message.id) {
                            voicePlaybackState.status
                        } else {
                            VoicePlaybackStatus.IDLE
                        }
                        AssistantMessageBlock(
                            message = message,
                            isStreaming = false,
                            voiceStatus = msgVoiceStatus,
                            showRegenerate = (index == lastModelIndex) && !isStreamingInCurrentChat,
                            onCopyToast = onCopyToast,
                            onToggleReadAloud = { onToggleReadAloud(message) },
                            onPauseVoice = onPauseVoice,
                            onResumeVoice = onResumeVoice,
                            onStopVoice = onStopVoice,
                            onRegenerate = onRegenerateLast,
                            onBranch = { onBranchChat(message) },
                            onDownloadImage = onDownloadImage,
                            onRegenerateImage = { onRegenerateImage(message) },
                            onPreviewImage = { path -> fullScreenImagePath = path }
                        )
                    }
                }
            }

            if (showStreamingItem) {
                item(key = "streaming_${streamingState.messageId ?: "item"}") {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxWidth()
                    ) {
                        val tempMessage = ChatMessage(
                            id = streamingState.messageId ?: "streaming",
                            chatId = activeChatId.orEmpty(),
                            role = MessageRole.MODEL,
                            text = streamingState.partialText,
                            sources = streamingState.sources
                        )
                        AssistantMessageBlock(
                            message = tempMessage,
                            isStreaming = true,
                            voiceStatus = VoicePlaybackStatus.IDLE,
                            showRegenerate = false,
                            onCopyToast = onCopyToast,
                            onToggleReadAloud = {},
                            onPauseVoice = {},
                            onResumeVoice = {},
                            onStopVoice = {},
                            onRegenerate = {},
                            onBranch = {},
                            onDownloadImage = {},
                            onRegenerateImage = {},
                            onPreviewImage = {}
                        )
                    }
                }
            }

            if (isGeneratingImageInChat) {
                item(key = "generating_image_placeholder") {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ChetiLogoBadge(
                            size = 28.dp,
                            cornerRadius = 9.dp,
                            showGlow = false,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        ImageGenerationShimmerCard(
                            label = "AI Image ban rahi hai...\n(30–60 seconds lag sakte hain)",
                            modifier = Modifier
                                .widthIn(max = 280.dp)
                                .fillMaxWidth(0.82f)
                                .height(240.dp)
                                .testTag("chat_image_loading_shimmer")
                        )
                    }
                }
            }

            // Follow-up Suggestion Chips after the last AI reply
            if (!isStreamingInCurrentChat && followUpSuggestions.isNotEmpty()) {
                item(key = "follow_up_chips") {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxWidth()
                            .padding(start = 38.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            followUpSuggestions.forEach { suggestion ->
                                Surface(
                                    onClick = { onFollowUpClick(suggestion) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier.testTag("follow_up_chip")
                                ) {
                                    Text(
                                        text = suggestion,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(10.dp)) }
        }

        // Scroll-to-bottom floating button
        AnimatedVisibility(
            visible = !isNearBottom && messages.size > 2,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        ) {
            SmallFloatingActionButton(
                onClick = {
                    scope.launch {
                        val last = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                        listState.animateScrollToItem(last)
                    }
                },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(48.dp)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                        CircleShape
                    )
                    .testTag("scroll_to_bottom_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Neeche jao",
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }

    if (fullScreenImagePath != null) {
        val path = fullScreenImagePath!!
        FullScreenImagePreviewDialog(
            imagePath = path,
            onDownload = { onDownloadImage(path) },
            onDismiss = { fullScreenImagePath = null }
        )
    }
}

@Composable
private fun UserMessageBubble(
    message: ChatMessage,
    isEditing: Boolean,
    editText: String,
    canEdit: Boolean,
    onEditTextChange: (String) -> Unit,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveAndResend: () -> Unit,
    onBranch: () -> Unit
) {
    val extended = ChetiTheme.extended
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        if (isEditing) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(0.92f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    OutlinedTextField(
                        value = editText,
                        onValueChange = onEditTextChange,
                        minLines = 2,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_message_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onCancelEdit) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = onSaveAndResend,
                            enabled = editText.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("save_edit_resend_button")
                        ) {
                            Text("Save & Bhejo")
                        }
                    }
                }
            }
            return@Column
        }

        if (message.attachments.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .widthIn(max = 300.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                message.attachments.forEach { attachment ->
                    UserAttachmentPreview(attachment)
                }
            }
        }

        if (message.text.isNotBlank()) {
            Box(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 20.dp,
                            topEnd = 20.dp,
                            bottomStart = 20.dp,
                            bottomEnd = 6.dp
                        )
                    )
                    .background(extended.accentGradient)
                    .padding(horizontal = 15.dp, vertical = 11.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = extended.userBubbleText,
                        fontSize = extended.messageFontSizeSp.sp,
                        lineHeight = (extended.messageFontSizeSp * 1.48f).sp
                    )
                )
            }
        }

        // User message actions: Edit & Branch
        Row(
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (canEdit && message.text.isNotBlank()) {
                IconButton(
                    onClick = onStartEdit,
                    modifier = Modifier.testTag("edit_user_message_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Message edit karo",
                        tint = extended.mutedText.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            IconButton(
                onClick = onBranch,
                modifier = Modifier.testTag("branch_user_message_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CallSplit,
                    contentDescription = "Yahan se branch chat banao",
                    tint = extended.mutedText.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun UserAttachmentPreview(attachment: AttachmentItem) {
    if (attachment.isImage && attachment.localPreviewUri != null) {
        val file = remember(attachment.localPreviewUri) { File(attachment.localPreviewUri) }
        AsyncImage(
            model = file,
            contentDescription = attachment.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(92.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, ChetiTheme.extended.subtleBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = attachment.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.widthIn(max = 140.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssistantMessageBlock(
    message: ChatMessage,
    isStreaming: Boolean,
    voiceStatus: VoicePlaybackStatus,
    showRegenerate: Boolean,
    onCopyToast: () -> Unit,
    onToggleReadAloud: () -> Unit,
    onPauseVoice: () -> Unit,
    onResumeVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onRegenerate: () -> Unit,
    onBranch: () -> Unit,
    onDownloadImage: (String) -> Unit,
    onRegenerateImage: () -> Unit,
    onPreviewImage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val extended = ChetiTheme.extended
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ChetiLogoBadge(
            size = 28.dp,
            cornerRadius = 9.dp,
            showGlow = false,
            modifier = Modifier.padding(top = 2.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            if (message.isError) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extended.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        )
                        if (showRegenerate) {
                            Button(
                                onClick = onRegenerate,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("error_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Dobara try karo")
                            }
                        }
                    }
                }
            } else {
                if (message.text.isNotBlank()) {
                    ChetiMarkdown(
                        markdown = message.text,
                        isStreaming = isStreaming
                    )
                }

                val imageAttachments = message.attachments.filter { it.isImage && !it.localPreviewUri.isNullOrBlank() }
                if (imageAttachments.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    imageAttachments.forEach { att ->
                        val imagePath = att.localPreviewUri.orEmpty()
                        Column(
                            modifier = Modifier
                                .widthIn(max = 290.dp)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { onPreviewImage(imagePath) }
                                    .testTag("chat_generated_image")
                            ) {
                                AsyncImage(
                                    model = File(imagePath),
                                    contentDescription = att.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(260.dp)
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { onDownloadImage(imagePath) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, extended.subtleBorder),
                                    modifier = Modifier.testTag("chat_image_download_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = "Image save karo",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Download",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                                Surface(
                                    onClick = onRegenerateImage,
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, extended.subtleBorder),
                                    modifier = Modifier.testTag("chat_image_regenerate_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Dobara generate karo",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Regenerate",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (message.sources.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Sources (Google Search)",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = extended.mutedText,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    message.sources.forEach { source ->
                        SourceChip(
                            source = source,
                            onClick = { runCatching { uriHandler.openUri(source.uri) } }
                        )
                    }
                }
            }

            // Action Buttons Row (Copy, Read aloud, Branch, Regenerate)
            if (!isStreaming && message.text.isNotBlank() && !message.isError) {
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(message.text))
                            copied = true
                            onCopyToast()
                        },
                        modifier = Modifier.testTag("copy_message_button")
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = "Copy karo",
                            tint = if (copied) extended.success else extended.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    when (voiceStatus) {
                        VoicePlaybackStatus.LOADING -> {
                            IconButton(
                                onClick = onStopVoice,
                                modifier = Modifier.testTag("stop_voice_loading_button")
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        VoicePlaybackStatus.PLAYING -> {
                            IconButton(
                                onClick = onPauseVoice,
                                modifier = Modifier.testTag("pause_voice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Pause,
                                    contentDescription = "Voice pause karo",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(
                                onClick = onStopVoice,
                                modifier = Modifier.testTag("stop_voice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.StopCircle,
                                    contentDescription = "Sunana roko",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        VoicePlaybackStatus.PAUSED -> {
                            IconButton(
                                onClick = onResumeVoice,
                                modifier = Modifier.testTag("resume_voice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Voice resume karo",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = onStopVoice,
                                modifier = Modifier.testTag("stop_voice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.StopCircle,
                                    contentDescription = "Sunana roko",
                                    tint = extended.mutedText,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        VoicePlaybackStatus.IDLE, VoicePlaybackStatus.ERROR -> {
                            IconButton(
                                onClick = onToggleReadAloud,
                                modifier = Modifier.testTag("read_aloud_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Bolke sunao",
                                    tint = extended.mutedText,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onBranch,
                        modifier = Modifier.testTag("branch_ai_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallSplit,
                            contentDescription = "Yahan se branch chat banao",
                            tint = extended.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (showRegenerate) {
                        IconButton(
                            onClick = onRegenerate,
                            modifier = Modifier.testTag("regenerate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Dobara banao",
                                tint = extended.mutedText,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceChip(
    source: GroundingSource,
    onClick: () -> Unit
) {
    val extended = ChetiTheme.extended
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, extended.subtleBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Link,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = source.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.widthIn(max = 180.dp)
            )
        }
    }
}
