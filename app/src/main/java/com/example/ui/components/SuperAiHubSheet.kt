package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AiExpert
import com.example.data.model.CompanionSettings
import com.example.data.model.LiveVoicePhase
import com.example.data.model.VoiceGender
import com.example.ui.theme.ChetiTheme

/**
 * Central CHETI AI Super Friend Hub:
 * - Animated Avatar preview + quick look switcher
 * - 1-tap access to all 8 real working modules
 * - 10 Specialized AI Experts selector
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SuperAiHubSheet(
    companionSettings: CompanionSettings,
    voiceGender: VoiceGender,
    isOnline: Boolean,
    taskPendingCount: Int,
    memoryCount: Int,
    onDismiss: () -> Unit,
    onSelectExpert: (AiExpert) -> Unit,
    onCycleAvatarStyle: () -> Unit,
    onOpenLiveVoice: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenCreator: () -> Unit,
    onOpenDailyLife: () -> Unit,
    onOpenPhoneAssistant: () -> Unit,
    onOpenTranslator: () -> Unit,
    onOpenLearning: () -> Unit,
    onOpenMemory: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = ChetiTheme.extended
    val activeStyle = companionSettings.styleFor(voiceGender)
    val styleColor = Color(activeStyle.badgeColorHex)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CHETI Super AI Hub",
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = if (isOnline) "Online • Saare tools ready hain"
                        else "Offline • Local tasks, notes & Android TTS ready",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isOnline) extended.success else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_super_hub_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Super Hub band karo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(color = extended.subtleBorder)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Talking Avatar Preview Card (tap to change look)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, styleColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onCycleAvatarStyle() }
                        .testTag("hub_avatar_card")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ChetiTalkingAvatar(
                            gender = voiceGender,
                            phase = LiveVoicePhase.IDLE,
                            accentColor = styleColor,
                            avatarStyleIndex = companionSettings.avatarStyleIndex,
                            size = 64.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Talking Avatar • ${activeStyle.name}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${companionSettings.personalityMode.label} • ${companionSettings.activeExpert.label}",
                                style = MaterialTheme.typography.bodySmall.copy(color = styleColor),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Look ${companionSettings.avatarStyleIndex + 1}/4 — tap karke badlo",
                                style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
                            )
                        }
                    }
                }

                // 2x4 Real Feature Grid
                val tiles = listOf(
                    HubTileData("Live Voice", "Avatar + Barge-in", Icons.Rounded.GraphicEq, styleColor, "hub_live_voice", onOpenLiveVoice),
                    HubTileData("Voice Studio", "24 Voices + Boost", Icons.Outlined.RecordVoiceOver, Color(0xFF8B5CF6), "hub_studio", onOpenStudio),
                    HubTileData("Creator Studio", "YT, Prompts, Music", Icons.Outlined.MovieCreation, Color(0xFFF97316), "hub_creator", onOpenCreator),
                    HubTileData("Daily Life", if (taskPendingCount > 0) "$taskPendingCount pending" else "Tasks & Notes", Icons.Outlined.Checklist, Color(0xFF10B981), "hub_daily", onOpenDailyLife),
                    HubTileData("Phone Assistant", "Flash, Apps, Alarm", Icons.Outlined.PhoneAndroid, Color(0xFF0EA5E9), "hub_phone", onOpenPhoneAssistant),
                    HubTileData("Translator", "13 Languages + Voice", Icons.Outlined.Translate, Color(0xFFEC4899), "hub_translator", onOpenTranslator),
                    HubTileData("Learning Mode", "Lessons & Quizzes", Icons.Outlined.School, Color(0xFFF59E0B), "hub_learning", onOpenLearning),
                    HubTileData("Memory & Privacy", "$memoryCount saved", Icons.Outlined.Psychology, Color(0xFF6366F1), "hub_memory", onOpenMemory)
                )

                tiles.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { tile ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, tile.color.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onDismiss()
                                        tile.onClick()
                                    }
                                    .testTag(tile.testTag)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(tile.color.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = tile.icon,
                                            contentDescription = tile.title,
                                            tint = tile.color,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tile.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tile.subtitle,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = extended.subtleBorder)

                // 10 AI Experts Switcher
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Switch AI Expert (10 Specialists)",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiExpert.entries.forEach { expert ->
                            FilterChip(
                                selected = companionSettings.activeExpert == expert,
                                onClick = { onSelectExpert(expert) },
                                label = { Text(expert.label.removeSuffix(" AI")) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("expert_chip_${expert.key}")
                            )
                        }
                    }
                    Text(
                        text = companionSettings.activeExpert.shortHint,
                        style = MaterialTheme.typography.bodySmall.copy(color = extended.mutedText)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

private data class HubTileData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val testTag: String,
    val onClick: () -> Unit
)
