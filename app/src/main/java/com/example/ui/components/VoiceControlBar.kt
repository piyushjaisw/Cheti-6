package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActiveTtsEngine
import com.example.data.model.VoicePlaybackState
import com.example.data.model.VoicePlaybackStatus
import com.example.data.model.VoiceSettings
import com.example.data.model.VoiceSpeed
import com.example.ui.theme.ChetiTheme

/**
 * Compact active Voice Player bar displayed in the Chat Screen whenever
 * CHETI AI is loading, speaking, paused, or reporting a voice error.
 * Provides Play/Pause/Resume, Stop, Speed cycle, Auto Speak toggle, and Settings access.
 */
@Composable
fun VoiceControlBar(
    playbackState: VoicePlaybackState,
    voiceSettings: VoiceSettings,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onCycleSpeed: () -> Unit,
    onOpenVoiceSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = ChetiTheme.extended
    val visible = playbackState.status != VoicePlaybackStatus.IDLE

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
                1.dp,
                if (playbackState.status == VoicePlaybackStatus.ERROR) {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
                }
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("voice_control_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Status indicator badge
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (playbackState.status == VoicePlaybackStatus.ERROR) {
                                extended.errorContainer
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (playbackState.status == VoicePlaybackStatus.LOADING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = if (playbackState.status == VoicePlaybackStatus.ERROR) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                // Engine + Voice + Status label
                Column(modifier = Modifier.weight(1f)) {
                    val engineText = when (playbackState.activeEngine) {
                        ActiveTtsEngine.GEMINI ->
                            "${playbackState.activeGender.shortLabel} • ${playbackState.activeVoiceName}"
                        ActiveTtsEngine.ANDROID -> {
                            if (playbackState.usedBackup) {
                                "Android Backup (${playbackState.activeGender.shortLabel})"
                            } else {
                                "Android Hindi (${playbackState.activeGender.shortLabel})"
                            }
                        }
                        ActiveTtsEngine.NONE ->
                            "${voiceSettings.gender.shortLabel} • ${voiceSettings.activeVoice.label}"
                    }
                    Text(
                        text = engineText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = when (playbackState.status) {
                        VoicePlaybackStatus.LOADING -> "Awaaz ban rahi hai..."
                        VoicePlaybackStatus.PLAYING -> {
                            if (playbackState.totalChunks > 1) {
                                "Bol rahi hai (${playbackState.currentChunkIndex}/${playbackState.totalChunks})"
                            } else "Bol rahi hai..."
                        }
                        VoicePlaybackStatus.PAUSED -> "Paused hai"
                        VoicePlaybackStatus.ERROR -> playbackState.statusMessage ?: "Voice error"
                        VoicePlaybackStatus.IDLE -> ""
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (playbackState.status == VoicePlaybackStatus.ERROR) {
                                MaterialTheme.colorScheme.error
                            } else extended.mutedText
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Speed quick pill (48dp touch height via Surface wrapping)
                Surface(
                    onClick = onCycleSpeed,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.testTag("voice_bar_speed_button")
                ) {
                    Text(
                        text = when (voiceSettings.speed) {
                            VoiceSpeed.SLOW -> "0.9x"
                            VoiceSpeed.NORMAL -> "1.0x"
                            VoiceSpeed.FAST -> "1.2x"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }

                // Pause / Resume
                IconButton(
                    onClick = {
                        when (playbackState.status) {
                            VoicePlaybackStatus.PLAYING, VoicePlaybackStatus.LOADING -> onPause()
                            VoicePlaybackStatus.PAUSED -> onResume()
                            VoicePlaybackStatus.ERROR, VoicePlaybackStatus.IDLE -> onStop()
                        }
                    },
                    modifier = Modifier.testTag("voice_bar_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (playbackState.status == VoicePlaybackStatus.PAUSED) {
                            Icons.Rounded.PlayArrow
                        } else {
                            Icons.Rounded.Pause
                        },
                        contentDescription = if (playbackState.status == VoicePlaybackStatus.PAUSED) {
                            "Voice resume karo"
                        } else {
                            "Voice pause karo"
                        },
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }

                // Stop
                IconButton(
                    onClick = onStop,
                    modifier = Modifier.testTag("voice_bar_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "Voice band karo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Quick Auto-Speak toggle
                IconButton(
                    onClick = onToggleAutoSpeak,
                    modifier = Modifier.testTag("voice_bar_autospeak_button")
                ) {
                    Icon(
                        imageVector = if (voiceSettings.autoSpeak) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = if (voiceSettings.autoSpeak) "Auto Speak OFF karo" else "Auto Speak ON karo",
                        tint = if (voiceSettings.autoSpeak) MaterialTheme.colorScheme.primary
                        else extended.mutedText,
                        modifier = Modifier.size(19.dp)
                    )
                }

                // Open Voice Settings
                IconButton(
                    onClick = onOpenVoiceSettings,
                    modifier = Modifier.testTag("voice_bar_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Voice settings kholo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
