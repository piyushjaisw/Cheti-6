package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MessageRole
import com.example.ui.theme.ChetiTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class InChatSearchFilter(val label: String) {
    ALL("All"),
    USER("You"),
    AI("CHETI AI")
}

@Immutable
data class InChatSearchMatch(
    val messageId: String,
    val role: MessageRole,
    val snippet: String,
    val matchStart: Int,
    val matchEnd: Int,
    val timestamp: Long,
    val matchSource: String = ""
)

@Composable
fun InChatSearchBar(
    query: String,
    activeFilter: InChatSearchFilter,
    matches: List<InChatSearchMatch>,
    activeIndex: Int,
    onQueryChange: (String) -> Unit,
    onFilterChange: (InChatSearchFilter) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onJumpToMatch: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = ChetiTheme.extended
    val focusRequester = remember { FocusRequester() }
    var showResultsList by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(query, matches.size) {
        if (query.isBlank() || matches.isEmpty()) {
            showResultsList = false
        }
    }

    val safeIndex = if (matches.isEmpty()) 0 else activeIndex.coerceIn(0, matches.lastIndex)
    val activeMessageId = matches.getOrNull(safeIndex)?.messageId
    // Display newest matches first in the jump list for quick scanning
    val orderedMatches = remember(matches) { matches.asReversed() }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("in_chat_search_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Purane messages dhoondho...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("in_chat_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Search clear karo",
                                    tint = extended.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onPrev() }),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = extended.subtleBorder,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .testTag("in_chat_search_input")
                )

                IconButton(
                    onClick = onPrev,
                    enabled = matches.isNotEmpty(),
                    modifier = Modifier.testTag("search_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Purana match"
                    )
                }
                IconButton(
                    onClick = onNext,
                    enabled = matches.isNotEmpty(),
                    modifier = Modifier.testTag("search_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Naya match"
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("in_chat_search_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Search band karo"
                    )
                }
            }

            // Filter Chips + Counter + Jump-list Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InChatSearchFilter.entries.forEach { filter ->
                    val selected = filter == activeFilter
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterChange(filter) },
                        label = {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("search_filter_${filter.name.lowercase(Locale.ROOT)}")
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                if (query.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (matches.isEmpty()) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        }
                    ) {
                        Text(
                            text = if (matches.isEmpty()) "0/0" else "${safeIndex + 1}/${matches.size}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (matches.isEmpty()) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            ),
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("search_match_counter")
                        )
                    }
                }

                if (matches.size > 1) {
                    Surface(
                        onClick = { showResultsList = !showResultsList },
                        shape = RoundedCornerShape(10.dp),
                        color = if (showResultsList) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(1.dp, extended.subtleBorder),
                        modifier = Modifier.testTag("search_toggle_list_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FormatListBulleted,
                                contentDescription = if (showResultsList) "Matches chhupao" else "Saare matches dekho",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (showResultsList) "Hide" else "List",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }

            // Friendly Empty State
            AnimatedVisibility(visible = query.isNotBlank() && matches.isEmpty()) {
                Text(
                    text = "\"${query.trim().take(36)}\" is chat mein nahi mila.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("search_empty_state")
                )
            }

            // Expandable Quick-Jump Snippet List for Long Threads
            AnimatedVisibility(
                visible = showResultsList && orderedMatches.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(top = 4.dp),
                        color = extended.subtleBorder
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .testTag("search_results_list")
                    ) {
                        items(
                            items = orderedMatches,
                            key = { it.messageId }
                        ) { item ->
                            val isActive = item.messageId == activeMessageId
                            SearchResultSnippetRow(
                                match = item,
                                isActive = isActive,
                                onClick = {
                                    onJumpToMatch(item.messageId)
                                    showResultsList = false
                                }
                            )
                            HorizontalDivider(
                                color = extended.subtleBorder.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultSnippetRow(
    match: InChatSearchMatch,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val extended = ChetiTheme.extended
    val timeLabel = remember(match.timestamp) { formatSearchTimestamp(match.timestamp) }
    val highlightColor = MaterialTheme.colorScheme.primary
    val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)

    val annotatedSnippet = remember(match.snippet, match.matchStart, match.matchEnd, highlightColor, highlightBg) {
        buildAnnotatedString {
            append(match.snippet)
            val start = match.matchStart.coerceIn(0, match.snippet.length)
            val end = match.matchEnd.coerceIn(start, match.snippet.length)
            if (end > start) {
                addStyle(
                    style = SpanStyle(
                        color = highlightColor,
                        background = highlightBg,
                        fontWeight = FontWeight.Bold
                    ),
                    start = start,
                    end = end
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.surfaceContainerLow
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("search_result_row"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (match.role == MessageRole.USER) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    }
                ) {
                    Text(
                        text = if (match.role == MessageRole.USER) "You" else "CHETI AI",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = if (match.role == MessageRole.USER) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (match.matchSource.isNotBlank()) {
                    Text(
                        text = "• ${match.matchSource}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
                )
            }
            Text(
                text = annotatedSnippet,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatSearchTimestamp(millis: Long): String {
    if (millis <= 0L) return ""
    return runCatching {
        val now = System.currentTimeMillis()
        val sameDay = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(now)) ==
            SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(millis))
        val pattern = if (sameDay) "h:mm a" else "d MMM, h:mm a"
        SimpleDateFormat(pattern, Locale.US).format(Date(millis))
    }.getOrDefault("")
}
