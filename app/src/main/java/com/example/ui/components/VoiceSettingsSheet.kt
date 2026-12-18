package com.example.ui.components

import android.content.Intent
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActiveTtsEngine
import com.example.data.model.AndroidVoiceInfo
import com.example.data.model.GeminiVoice
import com.example.data.model.VoiceEngine
import com.example.data.model.VoiceGender
import com.example.data.model.VoicePlaybackState
import com.example.data.model.VoicePlaybackStatus
import com.example.data.model.VoiceSettings
import com.example.data.model.VoiceSpeed
import com.example.data.remote.GeminiTtsClient
import com.example.data.util.ChetiVoiceManager
import com.example.ui.theme.ChetiTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VoiceSettingsSheet(
    currentSettings: VoiceSettings,
    playbackState: VoicePlaybackState,
    androidVoiceInfo: AndroidVoiceInfo,
    onDismiss: () -> Unit,
    onSave: (VoiceSettings) -> Unit,
    onProbeGender: (VoiceGender) -> Unit,
    onTestVoice: (VoiceSettings) -> Unit,
    onStopVoice: () -> Unit,
    onLiveVolumeChange: (Int) -> Unit = {},
    onBoostPhoneVolume: () -> Unit = {}
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = ChetiTheme.extended

    var draft by remember(currentSettings) { mutableStateOf(currentSettings) }

    val isTestingThisSheet = playbackState.messageId == ChetiVoiceManager.TEST_VOICE_MESSAGE_ID &&
        (playbackState.status == VoicePlaybackStatus.PLAYING ||
            playbackState.status == VoicePlaybackStatus.LOADING)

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
                    .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(extended.accentGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RecordVoiceOver,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hindi Voice System",
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "${draft.gender.shortLabel} • ${draft.activeVoice.label} • hi-IN",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = extended.mutedText
                        )
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_voice_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Voice settings band karo",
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
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Voice Engine Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoiceSectionHeader(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Voice Engine"
                    )
                    VoiceEngine.entries.forEach { engine ->
                        val selected = draft.engine == engine
                        Surface(
                            onClick = { draft = draft.copy(engine = engine) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else extended.subtleBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("voice_engine_${engine.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else extended.subtleBorder
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = engine.label,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    Text(
                                        text = engine.subtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = extended.mutedText
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Voice Gender Selector (Female / Male)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoiceSectionHeader(
                        icon = Icons.Outlined.RecordVoiceOver,
                        title = "Voice Gender"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VoiceGender.entries.forEach { gender ->
                            val selected = draft.gender == gender
                            Surface(
                                onClick = {
                                    draft = draft.copy(gender = gender)
                                    onProbeGender(gender)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else extended.subtleBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("voice_gender_${gender.key}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = gender.label,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Gemini Voice Selector (4 voices per gender)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val genderVoices = remember(draft.gender) {
                        GeminiVoice.forGender(draft.gender)
                    }
                    VoiceSectionHeader(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        title = if (draft.gender == VoiceGender.MALE) {
                            "Male Voice Options (Gemini TTS)"
                        } else {
                            "Female Voice Options (Gemini TTS)"
                        }
                    )
                    val geminiActive = draft.engine != VoiceEngine.ANDROID_NATIVE
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        genderVoices.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { voice ->
                                    val selected = draft.activeVoice == voice
                                    Surface(
                                        onClick = {
                                            draft = if (draft.gender == VoiceGender.MALE) {
                                                draft.copy(maleVoice = voice)
                                            } else {
                                                draft.copy(femaleVoice = voice)
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected && geminiActive) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(
                                                alpha = if (geminiActive) 0.45f else 0.25f
                                            )
                                        },
                                        border = BorderStroke(
                                            width = if (selected && geminiActive) 1.5.dp else 1.dp,
                                            color = if (selected && geminiActive) MaterialTheme.colorScheme.primary
                                            else extended.subtleBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("gemini_voice_${voice.voiceName.lowercase()}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = voice.label,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    color = if (geminiActive) MaterialTheme.colorScheme.onSurface
                                                    else extended.mutedText,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = voice.description,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = extended.mutedText
                                                ),
                                                maxLines = 2
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = if (draft.gender == VoiceGender.MALE) {
                            "Model: ${GeminiTtsClient.TTS_MODEL_ID} • Charon default male voice hai (Kore official Gemini docs mein firm/neutral-female tag hota hai)."
                        } else {
                            "Model: ${GeminiTtsClient.TTS_MODEL_ID} (Free-tier compatible)"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
                    )
                }

                // Language Display
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, extended.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Voice Language",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = extended.mutedText
                                )
                            )
                            Text(
                                text = "Hindi (India) • hi-IN",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }

                // Speaking Speed Control
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoiceSectionHeader(
                        icon = Icons.Outlined.Speed,
                        title = "Speaking Speed"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VoiceSpeed.entries.forEach { speed ->
                            val selected = draft.speed == speed
                            FilterChip(
                                selected = selected,
                                onClick = { draft = draft.copy(speed = speed) },
                                label = {
                                    Text(
                                        text = when (speed) {
                                            VoiceSpeed.SLOW -> "Slow"
                                            VoiceSpeed.NORMAL -> "Normal (Default)"
                                            VoiceSpeed.FAST -> "Fast"
                                        }
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("voice_speed_${speed.key}")
                            )
                        }
                    }
                    Text(
                        text = "Android TTS (${draft.gender.shortLabel}): rate ${draft.speed.androidSpeechRate} • pitch ${String.format(java.util.Locale.US, "%.2f", draft.androidPitch)} • volume ${draft.volumePercent}%",
                        style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
                    )
                }

                // Universal Volume & Loudness Boost Control
                VolumeBoostCard(
                    volumePercent = draft.volumePercent,
                    onVolumeChange = { newVol ->
                        draft = draft.copy(volumePercent = newVol)
                        onLiveVolumeChange(newVol)
                    },
                    onBoostPhoneVolume = onBoostPhoneVolume
                )

                // Auto Speak & Backup Toggles
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, extended.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto Speak",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Text(
                                    text = "Naya jawab aane par apne aap bolke sunaye",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = extended.mutedText
                                    )
                                )
                            }
                            Switch(
                                checked = draft.autoSpeak,
                                onCheckedChange = { draft = draft.copy(autoSpeak = it) },
                                modifier = Modifier.testTag("auto_speak_switch")
                            )
                        }
                        HorizontalDivider(color = extended.subtleBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Android Backup TTS",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Text(
                                    text = "Internet/quota error par Android Hindi voice chalaye",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = extended.mutedText
                                    )
                                )
                            }
                            Switch(
                                checked = draft.backupTtsEnabled,
                                onCheckedChange = { draft = draft.copy(backupTtsEnabled = it) },
                                modifier = Modifier.testTag("backup_tts_switch")
                            )
                        }
                    }
                }

                // Android Native Hindi Voice Availability Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (androidVoiceInfo.hindiAvailable) {
                        extended.success.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (androidVoiceInfo.hindiAvailable) extended.success.copy(alpha = 0.4f)
                        else extended.subtleBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (androidVoiceInfo.preferredGenderAvailable) {
                                    Icons.Outlined.CheckCircle
                                } else if (androidVoiceInfo.hindiAvailable) {
                                    Icons.Outlined.Info
                                } else {
                                    Icons.Rounded.WarningAmber
                                },
                                contentDescription = null,
                                tint = if (androidVoiceInfo.hindiAvailable) extended.success
                                else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Android Backup Voice (${draft.gender.shortLabel})",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                        Text(
                            text = androidVoiceInfo.statusLabel,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        if (androidVoiceInfo.initialized && !androidVoiceInfo.preferredGenderAvailable) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hindi Voice Settings kholo")
                            }
                        }
                    }
                }

                // Voice Test Button
                OutlinedButton(
                    onClick = {
                        if (isTestingThisSheet) onStopVoice()
                        else onTestVoice(draft)
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isTestingThisSheet) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        } else Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("voice_test_button")
                ) {
                    if (isTestingThisSheet && playbackState.status == VoicePlaybackStatus.LOADING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Awaaz ban rahi hai... (Stop)")
                    } else if (isTestingThisSheet) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val engineTag = when (playbackState.activeEngine) {
                            ActiveTtsEngine.GEMINI -> "Gemini • ${playbackState.activeVoiceName}"
                            ActiveTtsEngine.ANDROID -> playbackState.activeVoiceName
                            ActiveTtsEngine.NONE -> "Voice"
                        }
                        Text("Test roko ($engineTag)")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Test Voice suno (नमस्ते)")
                    }
                }

                // Security / Free-tier Note
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Security,
                        contentDescription = null,
                        tint = extended.mutedText,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = "Gemini TTS Firebase AI Logic se securely chalta hai — koi API key daalne ya save karne ki zaroorat nahi hai. Free limit khatam hone par paid API automatically use nahi hogi, Android Hindi backup chalega.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = extended.mutedText
                        )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
            }

            HorizontalDivider(color = extended.subtleBorder)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(extended.accentGradient)
                        .clickable {
                            onSave(draft)
                            onDismiss()
                        }
                        .testTag("save_voice_settings_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Voice Settings save karo",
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
private fun VoiceSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}
