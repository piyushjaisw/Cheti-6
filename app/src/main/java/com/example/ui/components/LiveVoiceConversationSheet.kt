package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DetectedMood
import com.example.data.model.LiveVoicePhase
import com.example.data.model.PersonalityMode
import com.example.data.model.VoiceGender
import com.example.data.model.VoiceStylePreset
import com.example.ui.theme.ChetiTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Clean, high-contrast Live Voice Conversation sheet:
 * - Crystal-clear live status hint and real-time transcript
 * - Animated orb + real RMS microphone waveform
 * - Built-in universal Volume Boost slider (50%–200%) + 1-tap Phone Max button
 * - Barge-in interrupt & clearly labeled bottom controls
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LiveVoiceConversationSheet(
    phase: LiveVoicePhase,
    statusHint: String,
    activeStyle: VoiceStylePreset,
    personalityMode: PersonalityMode,
    detectedMood: DetectedMood,
    micRmsLevel: Float,
    volumePercent: Int,
    liveUserTranscript: String,
    liveAiReply: String,
    gender: VoiceGender = VoiceGender.FEMALE,
    avatarStyleIndex: Int = 0,
    handsFreeAutoListen: Boolean = true,
    onToggleHandsFree: () -> Unit = {},
    onVolumeChange: (Int) -> Unit,
    onBoostPhoneVolume: () -> Unit,
    onTapMicOrInterrupt: () -> Unit,
    onPauseResume: () -> Unit,
    onStopAudio: () -> Unit,
    onOpenStudio: () -> Unit,
    onEndConversation: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = ChetiTheme.extended
    val styleColor = Color(activeStyle.badgeColorHex)

    val phaseColor by animateColorAsState(
        targetValue = when (phase) {
            LiveVoicePhase.LISTENING -> MaterialTheme.colorScheme.primary
            LiveVoicePhase.THINKING -> extended.accentEnd
            LiveVoicePhase.SPEAKING -> styleColor
            LiveVoicePhase.PAUSED -> extended.mutedText
            LiveVoicePhase.IDLE -> styleColor
            LiveVoicePhase.ENDED -> MaterialTheme.colorScheme.error
        },
        animationSpec = tween(250),
        label = "live_phase_color"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "live_voice_anim")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val orbPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (phase == LiveVoicePhase.LISTENING || phase == LiveVoicePhase.SPEAKING) 1.15f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    ModalBottomSheet(
        onDismissRequest = onEndConversation,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Crisp Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = phaseColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, phaseColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "${activeStyle.name} • ${detectedMood.label}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenStudio,
                        modifier = Modifier.testTag("live_open_studio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Voice Studio kholo",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onEndConversation,
                        modifier = Modifier.testTag("live_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Live voice band karo",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // Clear Heading & Live Hint
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = phase.label,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = statusHint.ifBlank { "${personalityMode.label} mode active" },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = if (phase == LiveVoicePhase.IDLE && statusHint.contains("nahi", ignoreCase = true)) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = FontWeight.Medium
                        ),
                        textAlign = TextAlign.Center
                    )
                    FilterChip(
                        selected = handsFreeAutoListen,
                        onClick = onToggleHandsFree,
                        label = {
                            Text(
                                text = if (handsFreeAutoListen) "Hands-Free: ON" else "Hands-Free: OFF",
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = phaseColor.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.onBackground,
                            selectedLeadingIconColor = phaseColor
                        ),
                        modifier = Modifier.testTag("hands_free_toggle_chip")
                    )
                }

                // Animated Talking AI Avatar (tap to speak or interrupt)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(152.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTapMicOrInterrupt)
                        .testTag("live_voice_orb_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .scale(
                                if (phase == LiveVoicePhase.LISTENING) {
                                    1f + (micRmsLevel * 0.22f)
                                } else orbPulse
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        phaseColor.copy(alpha = 0.28f),
                                        phaseColor.copy(alpha = 0.08f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    ChetiTalkingAvatar(
                        gender = gender,
                        phase = phase,
                        accentColor = styleColor,
                        expression = moodToAvatarExpression(detectedMood),
                        avatarStyleIndex = avatarStyleIndex,
                        micRmsLevel = micRmsLevel,
                        size = 138.dp
                    )
                }

                // Real-time RMS Canvas Waveform
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(horizontal = 20.dp)
                ) {
                    val barCount = 22
                    val step = size.width / barCount
                    val barWidth = (step * 0.50f).coerceAtLeast(4f)
                    val centerY = size.height / 2f

                    for (i in 0 until barCount) {
                        val normalizedX = i.toFloat() / (barCount - 1)
                        val envelope = sin(normalizedX * PI).toFloat().coerceAtLeast(0.18f)
                        val amp = when (phase) {
                            LiveVoicePhase.LISTENING -> {
                                val base = (0.14f + micRmsLevel * 0.86f)
                                val ripple = abs(sin(wavePhase + i * 0.55f)).toFloat()
                                (base * (0.45f + 0.55f * ripple) * envelope)
                            }
                            LiveVoicePhase.SPEAKING -> {
                                val ripple = abs(sin(wavePhase * 1.4f + i * 0.6f)).toFloat()
                                (0.24f + 0.72f * ripple) * envelope
                            }
                            LiveVoicePhase.THINKING -> {
                                val ripple = abs(sin(wavePhase + i * 0.4f)).toFloat()
                                (0.18f + 0.34f * ripple) * envelope
                            }
                            else -> 0.14f * envelope
                        }
                        val barHeight = (amp * size.height).coerceIn(6f, size.height)
                        val x = i * step + (step - barWidth) / 2f
                        drawRoundRect(
                            color = phaseColor.copy(alpha = 0.4f + 0.6f * amp),
                            topLeft = Offset(x, centerY - barHeight / 2f),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }
                }

                // Crystal-clear Live Transcript Box (Aap)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, extended.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Aapki Awaaz",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = liveUserTranscript.ifBlank {
                                if (phase == LiveVoicePhase.LISTENING) "Bolo... shabd yahan dikhenge"
                                else "Abhi kuch nahi bola gaya"
                            },
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = if (liveUserTranscript.isBlank()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                lineHeight = 22.sp
                            )
                        )
                    }
                }

                // Crystal-clear CHETI Reply Box
                if (liveAiReply.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.2.dp, styleColor.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "CHETI • ${activeStyle.name}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = styleColor,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = liveAiReply,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 23.sp
                                )
                            )
                        }
                    }
                }

                // Universal Volume & Boost Card right inside Live Voice
                VolumeBoostCard(
                    volumePercent = volumePercent,
                    accentColor = phaseColor,
                    onVolumeChange = onVolumeChange,
                    onBoostPhoneVolume = onBoostPhoneVolume
                )

                // Quick Voice Commands hint chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Attitude Mode ON",
                        "Normal Mode",
                        "Male Voice",
                        "Female Voice",
                        "Repeat Answer",
                        "Stop Speaking"
                    ).forEach { cmd ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, extended.subtleBorder)
                        ) {
                            Text(
                                text = "\"$cmd\"",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Clearly Labeled Primary Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LabeledLiveControl(
                    icon = if (phase == LiveVoicePhase.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    label = if (phase == LiveVoicePhase.PAUSED) "Resume" else "Pause",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onPauseResume,
                    testTag = "live_pause_resume_button"
                )
                LabeledLiveControl(
                    icon = Icons.Rounded.Stop,
                    label = "Stop",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onStopAudio,
                    testTag = "live_stop_audio_button"
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(phaseColor)
                            .clickable(onClick = onTapMicOrInterrupt)
                            .testTag("live_mic_interrupt_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Bolo ya interrupt karo",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (phase == LiveVoicePhase.SPEAKING) "Interrupt" else "Bolo",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                LabeledLiveControl(
                    icon = Icons.Rounded.CallEnd,
                    label = "End",
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    iconTint = MaterialTheme.colorScheme.error,
                    onClick = onEndConversation,
                    testTag = "live_end_button"
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun LabeledLiveControl(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(containerColor)
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(23.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

/**
 * Reusable crystal-clear Volume & Loudness Boost control used across
 * Live Voice, Personality & Voice Studio, and Voice Settings.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VolumeBoostCard(
    volumePercent: Int,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onVolumeChange: (Int) -> Unit,
    onBoostPhoneVolume: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = ChetiTheme.extended
    val clamped = volumePercent.coerceIn(50, 200)
    val badgeText = when {
        clamped >= 180 -> "$clamped% (Max)"
        clamped >= 135 -> "$clamped% (Tez)"
        clamped > 100 -> "$clamped% (Boost)"
        else -> "$clamped% (Normal)"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Awaaz Volume & Boost",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Slider(
                value = clamped.toFloat(),
                onValueChange = { onVolumeChange(it.roundToInt().coerceIn(50, 200)) },
                valueRange = 50f..200f,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor
                ),
                modifier = Modifier.testTag("voice_volume_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    listOf(
                        100 to "100%",
                        140 to "140%",
                        180 to "180%",
                        200 to "Max"
                    ).forEach { (valPct, label) ->
                        FilterChip(
                            selected = clamped == valPct,
                            onClick = { onVolumeChange(valPct) },
                            label = { Text(label, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor.copy(alpha = 0.22f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("volume_preset_$valPct")
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onBoostPhoneVolume,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("phone_volume_max_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Phone Media Volume Full Karo",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = "100% se upar +12dB tak loudness boost sab Gemini voices par lagta hai.",
                style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
            )
        }
    }
}
