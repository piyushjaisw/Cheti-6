package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Female
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Male
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AndroidVoiceInfo
import com.example.data.model.ChetiVoiceCatalog
import com.example.data.model.CompanionSettings
import com.example.data.model.PersonalityMode
import com.example.data.model.SubscriptionCatalog
import com.example.data.model.VoiceEngine
import com.example.data.model.VoiceGender
import com.example.data.model.VoicePlaybackState
import com.example.data.model.VoicePlaybackStatus
import com.example.data.model.VoiceSettings
import com.example.data.model.VoiceSpeed
import com.example.data.model.VoiceStylePreset
import com.example.ui.theme.ChetiTheme
import kotlin.math.roundToInt

/**
 * CHETI AI Personality & Voice Studio:
 * - Animated Voice Avatar with active style glow ring
 * - Male / Female tabs showcasing 24 Voice Style Cards (12 Male + 12 Female)
 *   with honest real Gemini TTS prebuilt voice badges & Preview playback
 * - 12 Attitude Personality Modes
 * - Separate Attitude Level (0/25/50/75/100%) and Roast Level (0–100%) sliders
 * - Voice Engine, Speed, Language, Auto Speak, and Android Backup controls
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PersonalityVoiceStudioSheet(
    companionSettings: CompanionSettings,
    voiceSettings: VoiceSettings,
    playbackState: VoicePlaybackState,
    androidVoiceInfo: AndroidVoiceInfo,
    onDismiss: () -> Unit,
    onProbeGender: (VoiceGender) -> Unit,
    onPreviewStyle: (VoiceStylePreset, VoiceSettings) -> Unit,
    onStopVoice: () -> Unit,
    onBoostPhoneVolume: () -> Unit = {},
    onLiveVolumeChange: (Int) -> Unit = {},
    onSave: (CompanionSettings, VoiceSettings) -> Unit,
    onReset: () -> Unit,
    isProActive: Boolean = false,
    onRequireProVoice: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = ChetiTheme.extended

    var draftGender by remember(voiceSettings) { mutableStateOf(voiceSettings.gender) }
    var draftMaleStyleId by remember(companionSettings) { mutableStateOf(companionSettings.selectedMaleStyleId) }
    var draftFemaleStyleId by remember(companionSettings) { mutableStateOf(companionSettings.selectedFemaleStyleId) }
    var draftMode by remember(companionSettings) { mutableStateOf(companionSettings.personalityMode) }
    var draftAttitude by remember(companionSettings) { mutableIntStateOf(companionSettings.attitudeLevel) }
    var draftRoast by remember(companionSettings) { mutableIntStateOf(companionSettings.roastLevel) }
    var draftLanguage by remember(companionSettings) { mutableStateOf(companionSettings.voiceLanguage) }
    var draftEngine by remember(voiceSettings) { mutableStateOf(voiceSettings.engine) }
    var draftSpeed by remember(voiceSettings) { mutableStateOf(voiceSettings.speed) }
    var draftVolumePercent by remember(voiceSettings) { mutableIntStateOf(voiceSettings.volumePercent) }
    var draftAutoSpeak by remember(voiceSettings) { mutableStateOf(voiceSettings.autoSpeak) }
    var draftBackupEnabled by remember(voiceSettings) { mutableStateOf(voiceSettings.backupTtsEnabled) }

    val activeStyle = remember(draftGender, draftMaleStyleId, draftFemaleStyleId) {
        if (draftGender == VoiceGender.MALE) {
            ChetiVoiceCatalog.findById(draftMaleStyleId, VoiceGender.MALE)
        } else {
            ChetiVoiceCatalog.findById(draftFemaleStyleId, VoiceGender.FEMALE)
        }
    }

    val styleList = remember(draftGender) {
        ChetiVoiceCatalog.stylesFor(draftGender)
    }

    val isAnyPlaying = playbackState.status == VoicePlaybackStatus.PLAYING ||
        playbackState.status == VoicePlaybackStatus.LOADING

    val avatarColor by animateColorAsState(
        targetValue = Color(activeStyle.badgeColorHex),
        animationSpec = tween(350),
        label = "studio_avatar_color"
    )

    val buildDraftVoiceSettings = {
        val langCode = when (draftLanguage) {
            "english" -> "en-IN"
            else -> "hi-IN"
        }
        voiceSettings.copy(
            gender = draftGender,
            engine = draftEngine,
            speed = draftSpeed,
            volumePercent = draftVolumePercent,
            languageCode = langCode,
            autoSpeak = draftAutoSpeak,
            backupTtsEnabled = draftBackupEnabled
        )
    }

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
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Personality & Voice Studio",
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "24 real Gemini voice styles • 12 attitude modes",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = extended.mutedText
                        )
                    )
                }
                IconButton(
                    onClick = {
                        onStopVoice()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("close_studio_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Studio band karo",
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Animated Voice Avatar Hero Card
                StudioAvatarBanner(
                    activeStyle = activeStyle,
                    personalityMode = draftMode,
                    attitudeLevel = draftAttitude,
                    roastLevel = draftRoast,
                    avatarColor = avatarColor,
                    isPlaying = isAnyPlaying,
                    onPreview = {
                        onPreviewStyle(activeStyle, buildDraftVoiceSettings())
                    }
                )

                // Universal Volume & Loudness Boost Control (50% - 200%)
                VolumeBoostCard(
                    volumePercent = draftVolumePercent,
                    accentColor = avatarColor,
                    onVolumeChange = { newVol ->
                        draftVolumePercent = newVol
                        onLiveVolumeChange(newVol)
                    },
                    onBoostPhoneVolume = onBoostPhoneVolume
                )

                // Male / Female Category Tabs
                val selectedTab = if (draftGender == VoiceGender.FEMALE) 0 else 1
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("studio_gender_tabs")
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = {
                            draftGender = VoiceGender.FEMALE
                            onProbeGender(VoiceGender.FEMALE)
                        },
                        text = { Text("Female (12)", fontWeight = FontWeight.SemiBold) },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Female,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("studio_tab_female")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = {
                            draftGender = VoiceGender.MALE
                            onProbeGender(VoiceGender.MALE)
                        },
                        text = { Text("Male (12)", fontWeight = FontWeight.SemiBold) },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Male,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("studio_tab_male")
                    )
                }

                // Honesty Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Har style apni alag real Gemini TTS prebuilt voice + delivery tone, pitch aur speed use karta hai.",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                // 2-column grid of 12 style cards for selected gender
                val rows = styleList.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { preset ->
                                val isSelected = if (draftGender == VoiceGender.MALE) {
                                    draftMaleStyleId == preset.id
                                } else {
                                    draftFemaleStyleId == preset.id
                                }
                                val previewId = "preview_${preset.id}"
                                val isThisLoading = playbackState.messageId == previewId &&
                                    playbackState.status == VoicePlaybackStatus.LOADING
                                val isThisPlaying = playbackState.messageId == previewId &&
                                    playbackState.status == VoicePlaybackStatus.PLAYING

                                val isLocked = SubscriptionCatalog.isVoiceLocked(preset.id, isProActive)
                                VoiceStyleCard(
                                    preset = preset,
                                    isSelected = isSelected,
                                    isLocked = isLocked,
                                    isLoading = isThisLoading,
                                    isPlaying = isThisPlaying,
                                    onSelect = {
                                        if (isLocked) {
                                            onRequireProVoice()
                                        } else if (draftGender == VoiceGender.MALE) {
                                            draftMaleStyleId = preset.id
                                        } else {
                                            draftFemaleStyleId = preset.id
                                        }
                                    },
                                    onPreview = {
                                        if (isLocked) {
                                            onRequireProVoice()
                                        } else {
                                            onPreviewStyle(preset, buildDraftVoiceSettings())
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                HorizontalDivider(color = extended.subtleBorder)

                // 12 Personality Modes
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
                            text = "Personality Mode (12 Modes)",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PersonalityMode.entries.forEach { mode ->
                            FilterChip(
                                selected = draftMode == mode,
                                onClick = { draftMode = mode },
                                label = { Text(mode.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("personality_chip_${mode.key}")
                            )
                        }
                    }
                    Text(
                        text = draftMode.shortHint,
                        style = MaterialTheme.typography.bodySmall.copy(color = extended.mutedText)
                    )
                }

                // Attitude Level Slider (snapped 0, 25, 50, 75, 100)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Attitude Level",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = "$draftAttitude% • ${attitudeLevelLabel(draftAttitude)}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Slider(
                        value = draftAttitude.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 25f).roundToInt() * 25).coerceIn(0, 100)
                            draftAttitude = snapped
                        },
                        valueRange = 0f..100f,
                        steps = 3,
                        colors = SliderDefaults.colors(
                            thumbColor = avatarColor,
                            activeTrackColor = avatarColor
                        ),
                        modifier = Modifier.testTag("attitude_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("0%", style = MaterialTheme.typography.labelSmall, color = extended.mutedText)
                        Text("25%", style = MaterialTheme.typography.labelSmall, color = extended.mutedText)
                        Text("50%", style = MaterialTheme.typography.labelSmall, color = extended.mutedText)
                        Text("75%", style = MaterialTheme.typography.labelSmall, color = extended.mutedText)
                        Text("100%", style = MaterialTheme.typography.labelSmall, color = extended.mutedText)
                    }
                }

                // Roast Level Slider (0-100)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Roast Level",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = "$draftRoast%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Slider(
                        value = draftRoast.toFloat(),
                        onValueChange = { draftRoast = it.roundToInt().coerceIn(0, 100) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("roast_slider")
                    )
                    Text(
                        text = "Safety: Sad, angry, serious ya distress messages par Attitude & Roast apne aap band ho jate hain.",
                        style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
                    )
                }

                HorizontalDivider(color = extended.subtleBorder)

                // Voice Engine
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Voice Engine",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VoiceEngine.entries.forEach { eng ->
                            FilterChip(
                                selected = draftEngine == eng,
                                onClick = { draftEngine = eng },
                                label = { Text(eng.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                // Speed & Language
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Speed",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VoiceSpeed.entries.forEach { spd ->
                                FilterChip(
                                    selected = draftSpeed == spd,
                                    onClick = { draftSpeed = spd },
                                    label = { Text(spd.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Voice Language",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "hindi" to "Hindi",
                            "hinglish" to "Hinglish",
                            "english" to "English"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = draftLanguage == key,
                                onClick = { draftLanguage = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                // Auto Speak & Backup TTS toggles
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, extended.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto Speak replies",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Text(
                                    text = "Har naye AI jawab ko turant sunao",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = extended.mutedText
                                    )
                                )
                            }
                            Switch(
                                checked = draftAutoSpeak,
                                onCheckedChange = { draftAutoSpeak = it },
                                modifier = Modifier.testTag("studio_auto_speak_switch")
                            )
                        }
                        HorizontalDivider(color = extended.subtleBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Android TTS Backup",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Text(
                                    text = "Gemini TTS fail hone par offline backup",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = extended.mutedText
                                    )
                                )
                            }
                            Switch(
                                checked = draftBackupEnabled,
                                onCheckedChange = { draftBackupEnabled = it },
                                modifier = Modifier.testTag("studio_backup_switch")
                            )
                        }
                    }
                }

                // Android Native Backup Voice Availability Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, extended.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhoneAndroid,
                            contentDescription = null,
                            tint = if (androidVoiceInfo.hindiAvailable) extended.success
                            else extended.mutedText,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Android Backup (${androidVoiceInfo.gender.shortLabel})",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = androidVoiceInfo.statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = extended.mutedText
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // Bottom Action Bar: Reset + Save Default Personality
            HorizontalDivider(color = extended.subtleBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        onReset()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("studio_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset")
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(avatarColor, extended.accentEnd)
                            )
                        )
                        .clickable {
                            val updatedCompanion = companionSettings.copy(
                                personalityMode = draftMode,
                                attitudeLevel = draftAttitude,
                                roastLevel = draftRoast,
                                selectedMaleStyleId = draftMaleStyleId,
                                selectedFemaleStyleId = draftFemaleStyleId,
                                voiceLanguage = draftLanguage
                            )
                            onSave(updatedCompanion, buildDraftVoiceSettings())
                        }
                        .testTag("studio_save_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Save Default Personality",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioAvatarBanner(
    activeStyle: VoiceStylePreset,
    personalityMode: PersonalityMode,
    attitudeLevel: Int,
    roastLevel: Int,
    avatarColor: Color,
    isPlaying: Boolean,
    onPreview: () -> Unit
) {
    val extended = ChetiTheme.extended
    val transition = rememberInfiniteTransition(label = "avatar_glow")
    val ringScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (isPlaying) 1.18f else 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isPlaying) 650 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, avatarColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            avatarColor.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Animated Voice Avatar Orb
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(60.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .scale(ringScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    avatarColor.copy(alpha = if (isPlaying) 0.55f else 0.30f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(avatarColor, extended.accentEnd))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeStyle.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${personalityMode.label} • Att $attitudeLevel% • Roast $roastLevel%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = avatarColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Gemini: ${activeStyle.geminiVoiceName} + Style",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = extended.mutedText
                    )
                )
            }

            IconButton(
                onClick = onPreview,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(avatarColor.copy(alpha = 0.2f))
                    .testTag("studio_hero_preview_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Preview roko" else "Active voice preview karo",
                    tint = avatarColor
                )
            }
        }
    }
}

@Composable
private fun VoiceStyleCard(
    preset: VoiceStylePreset,
    isSelected: Boolean,
    isLocked: Boolean = false,
    isLoading: Boolean,
    isPlaying: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = ChetiTheme.extended
    val accent = Color(preset.badgeColorHex)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) accent.copy(alpha = 0.14f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) accent else extended.subtleBorder
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .semantics { contentDescription = "${preset.name} voice style" }
            .testTag("voice_style_card_${preset.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                if (isLocked) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFF5B014).copy(alpha = 0.2f),
                        border = BorderStroke(0.8.dp, Color(0xFFF5B014).copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Pro Voice",
                                tint = if (extended.isDark) Color(0xFFF5B014) else Color(0xFFB45309),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "PRO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (extended.isDark) Color(0xFFF5B014) else Color(0xFF92400E),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                } else if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = preset.name,
                style = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.tagline,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Honest real Gemini backing voice badge
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "Voice: ${preset.geminiVoiceName}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${(preset.speedMultiplier * 100).roundToInt() / 100f}x • P${preset.androidPitch}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = extended.mutedText
                    )
                )
                IconButton(
                    onClick = onPreview,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("preview_style_${preset.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f))
                            .border(1.dp, accent.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isLoading -> CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = accent
                            )
                            isPlaying -> Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Preview roko",
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "${preset.name} preview suno",
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun attitudeLevelLabel(level: Int): String = when {
    level <= 0 -> "Sweet"
    level <= 25 -> "Halka"
    level <= 50 -> "Cool"
    level <= 75 -> "Bold"
    else -> "Full Swag"
}
