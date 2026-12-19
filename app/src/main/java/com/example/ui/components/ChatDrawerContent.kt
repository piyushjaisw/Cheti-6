package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ChatSession
import com.example.ui.theme.ChetiTheme

private const val MAX_CHAT_TITLE_LENGTH = 80

@Composable
fun ChatDrawerContent(
    userName: String,
    userEmail: String?,
    userPhotoUrl: String?,
    chats: List<ChatSession>,
    selectedChatId: String?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onNewChat: () -> Unit,
    onSelectChat: (String) -> Unit,
    onRenameChat: (String, String) -> Unit,
    onTogglePinChat: (ChatSession) -> Unit,
    onDeleteChat: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
    isProActive: Boolean = false,
    planLabel: String = "Free Plan",
    onOpenSubscription: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val extended = ChetiTheme.extended
    val pinnedChats = remember(chats) { chats.filter { it.isPinned } }
    val regularChats = remember(chats) { chats.filterNot { it.isPinned } }
    var renamingChatId by remember { mutableStateOf<String?>(null) }
    var renameValue by remember { mutableStateOf(TextFieldValue("")) }

    LaunchedEffect(chats, renamingChatId) {
        if (renamingChatId != null && chats.none { it.id == renamingChatId }) {
            renamingChatId = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(300.dp)
            .background(extended.sidebarBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        // Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ChetiLogoBadge(size = 36.dp, cornerRadius = 11.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CHETI AI",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
                Text(
                    text = "Cloud Sync Active",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = extended.success
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Naya Chat Gradient Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(extended.accentHorizontalGradient)
                .clickable(onClick = onNewChat)
                .testTag("new_chat_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Naya chat",
                    style = MaterialTheme.typography.labelLarge.copy(color = Color.White)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search Chats
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_chats_input"),
            placeholder = {
                Text(
                    text = "Chats dhoondho...",
                    style = MaterialTheme.typography.bodyMedium.copy(color = extended.mutedText)
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = extended.mutedText,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Search saaf karo",
                            tint = extended.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = extended.subtleBorder
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (chats.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = extended.mutedText.copy(alpha = 0.7f),
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = if (searchQuery.isBlank()) "Abhi koi chat nahi hai"
                        else "Koi chat nahi mili",
                        style = MaterialTheme.typography.bodySmall.copy(color = extended.mutedText)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (pinnedChats.isNotEmpty()) {
                    item(key = "section_pinned") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(12.dp)
                                    .rotate(45f)
                            )
                            Text(
                                text = "PINNED (${pinnedChats.size})",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                    items(pinnedChats, key = { it.id }) { chat ->
                        ChatHistoryRow(
                            chat = chat,
                            isSelected = chat.id == selectedChatId,
                            isRenaming = renamingChatId == chat.id,
                            renameValue = renameValue,
                            onRenameValueChange = { incoming ->
                                val trimmedLen = incoming.text.replace("\n", " ").take(MAX_CHAT_TITLE_LENGTH)
                                renameValue = incoming.copy(
                                    text = trimmedLen,
                                    selection = TextRange(
                                        incoming.selection.start.coerceAtMost(trimmedLen.length),
                                        incoming.selection.end.coerceAtMost(trimmedLen.length)
                                    )
                                )
                            },
                            onConfirmRename = {
                                val cleaned = renameValue.text.replace("\n", " ").trim()
                                if (cleaned.isNotEmpty()) {
                                    onRenameChat(chat.id, cleaned.take(MAX_CHAT_TITLE_LENGTH))
                                }
                                renamingChatId = null
                            },
                            onCancelRename = { renamingChatId = null },
                            onStartRename = {
                                val initial = chat.title.take(MAX_CHAT_TITLE_LENGTH)
                                renameValue = TextFieldValue(
                                    text = initial,
                                    selection = TextRange(initial.length)
                                )
                                renamingChatId = chat.id
                            },
                            onSelect = { onSelectChat(chat.id) },
                            onTogglePin = { onTogglePinChat(chat) },
                            onDelete = { onDeleteChat(chat.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }

                if (regularChats.isNotEmpty()) {
                    item(key = "section_recent") {
                        Text(
                            text = "PURANI CHATS (${regularChats.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = extended.mutedText,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.padding(
                                start = 6.dp,
                                end = 6.dp,
                                top = if (pinnedChats.isNotEmpty()) 10.dp else 4.dp,
                                bottom = 4.dp
                            )
                        )
                    }
                    items(regularChats, key = { it.id }) { chat ->
                        ChatHistoryRow(
                            chat = chat,
                            isSelected = chat.id == selectedChatId,
                            isRenaming = renamingChatId == chat.id,
                            renameValue = renameValue,
                            onRenameValueChange = { incoming ->
                                val trimmedLen = incoming.text.replace("\n", " ").take(MAX_CHAT_TITLE_LENGTH)
                                renameValue = incoming.copy(
                                    text = trimmedLen,
                                    selection = TextRange(
                                        incoming.selection.start.coerceAtMost(trimmedLen.length),
                                        incoming.selection.end.coerceAtMost(trimmedLen.length)
                                    )
                                )
                            },
                            onConfirmRename = {
                                val cleaned = renameValue.text.replace("\n", " ").trim()
                                if (cleaned.isNotEmpty()) {
                                    onRenameChat(chat.id, cleaned.take(MAX_CHAT_TITLE_LENGTH))
                                }
                                renamingChatId = null
                            },
                            onCancelRename = { renamingChatId = null },
                            onStartRename = {
                                val initial = chat.title.take(MAX_CHAT_TITLE_LENGTH)
                                renameValue = TextFieldValue(
                                    text = initial,
                                    selection = TextRange(initial.length)
                                )
                                renamingChatId = chat.id
                            },
                            onSelect = { onSelectChat(chat.id) },
                            onTogglePin = { onTogglePinChat(chat) },
                            onDelete = { onDeleteChat(chat.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = extended.subtleBorder)
        Spacer(modifier = Modifier.height(10.dp))

        // Subscription / Upgrade to Pro Entry Card
        Surface(
            onClick = onOpenSubscription,
            shape = RoundedCornerShape(14.dp),
            color = if (isProActive) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            },
            border = BorderStroke(
                1.dp,
                if (isProActive) extended.subtleBorder
                else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .testTag("drawer_subscription_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isProActive) MaterialTheme.colorScheme.surfaceVariant
                            else MaterialTheme.colorScheme.primary
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = if (isProActive) MaterialTheme.colorScheme.primary else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isProActive) "CHETI AI Pro" else "Upgrade to Pro",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = if (isProActive) "$planLabel • Manage" else "Monthly & Yearly plans • Razorpay",
                        style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
                    )
                }
            }
        }

        // Bottom Profile, Settings & Sign Out Footer
        Surface(
            onClick = onOpenSettings,
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extended.subtleBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("drawer_settings_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(extended.accentGradient),
                    contentAlignment = Alignment.Center
                ) {
                    if (!userPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userPhotoUrl,
                            contentDescription = userName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(36.dp).clip(CircleShape)
                        )
                    } else {
                        Text(
                            text = userName.firstOrNull()?.uppercaseChar()?.toString() ?: "D",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = userEmail ?: "Settings aur backup",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("drawer_open_settings_icon")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings kholo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("drawer_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = "Sign out karo",
                        tint = extended.mutedText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatHistoryRow(
    chat: ChatSession,
    isSelected: Boolean,
    isRenaming: Boolean,
    renameValue: TextFieldValue,
    onRenameValueChange: (TextFieldValue) -> Unit,
    onConfirmRename: () -> Unit,
    onCancelRename: () -> Unit,
    onStartRename: () -> Unit,
    onSelect: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = ChetiTheme.extended
    var menuExpanded by remember { mutableStateOf(false) }

    if (isRenaming) {
        val focusRequester = remember { FocusRequester() }
        val canSave = renameValue.text.isNotBlank()
        LaunchedEffect(isRenaming) {
            focusRequester.requestFocus()
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = renameValue,
                        onValueChange = onRenameValueChange,
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Naya naam likho...",
                                style = MaterialTheme.typography.bodySmall.copy(color = extended.mutedText)
                            )
                        },
                        textStyle = MaterialTheme.typography.bodySmall,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = { if (canSave) onConfirmRename() }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .testTag("rename_chat_input")
                    )
                    IconButton(
                        onClick = onConfirmRename,
                        enabled = canSave,
                        modifier = Modifier.testTag("confirm_rename_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Naam save karo",
                            tint = if (canSave) extended.success else extended.mutedText.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onCancelRename,
                        modifier = Modifier.testTag("cancel_rename_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Rename cancel karo",
                            tint = extended.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (renameValue.text.length >= 60) {
                    Text(
                        text = "${renameValue.text.length}/$MAX_CHAT_TITLE_LENGTH",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (renameValue.text.length >= MAX_CHAT_TITLE_LENGTH) MaterialTheme.colorScheme.error
                            else extended.mutedText
                        ),
                        modifier = Modifier.padding(start = 6.dp, top = 2.dp)
                    )
                }
            }
        }
        return
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        else Color.Transparent,
        border = if (isSelected) BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        ) else null,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onSelect,
                onLongClick = { menuExpanded = true }
            )
            .testTag("chat_history_item")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (chat.isPinned) Icons.Rounded.PushPin
                else Icons.Outlined.ChatBubbleOutline,
                contentDescription = if (chat.isPinned) "Pinned chat" else null,
                tint = if (chat.isPinned || isSelected) MaterialTheme.colorScheme.primary
                else extended.mutedText,
                modifier = Modifier
                    .size(16.dp)
                    .then(if (chat.isPinned) Modifier.rotate(45f) else Modifier)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = chat.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (isSelected) MaterialTheme.colorScheme.onBackground
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                ),
                modifier = Modifier.weight(1f)
            )
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("chat_options_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Chat options",
                        tint = extended.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(if (chat.isPinned) "Unpin karo" else "Pin karo") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (chat.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                contentDescription = null,
                                tint = if (chat.isPinned) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = if (chat.isPinned) Modifier.rotate(45f) else Modifier
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onTogglePin()
                        },
                        modifier = Modifier.testTag("menu_pin_chat")
                    )
                    DropdownMenuItem(
                        text = { Text("Rename karo") },
                        leadingIcon = {
                            Icon(Icons.Outlined.Edit, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onStartRename()
                        },
                        modifier = Modifier.testTag("menu_rename_chat")
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Delete karo",
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                        modifier = Modifier.testTag("menu_delete_chat")
                    )
                }
            }
        }
    }
}
