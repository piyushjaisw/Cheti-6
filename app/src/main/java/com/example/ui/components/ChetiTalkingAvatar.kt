package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AvatarExpression
import com.example.data.model.DetectedMood
import com.example.data.model.LiveVoicePhase
import com.example.data.model.VoiceGender
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Battery-conscious, smooth Jetpack Compose Canvas Talking AI Avatar for CHETI AI.
 * Supports:
 * - Male & Female hairstyles
 * - 4 customizable appearance palettes
 * - Live speaking mouth lip-sync animation
 * - Blinking eyes, listening ripple, thinking dots
 * - 7 expressions synced with detected mood
 */
@Composable
fun ChetiTalkingAvatar(
    gender: VoiceGender,
    phase: LiveVoicePhase,
    accentColor: Color,
    expression: AvatarExpression = AvatarExpression.NEUTRAL,
    avatarStyleIndex: Int = 0,
    micRmsLevel: Float = 0f,
    size: Dp = 128.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "cheti_avatar")

    val lipPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lip_phase"
    )
    val bobOffset by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob_offset"
    )
    val blinkCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blink_cycle"
    )
    val ringScale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )

    val palettes = listOf(
        Pair(Color(0xFFFFDDC4), Color(0xFF1F1D36)), // Warm peach + deep indigo hair
        Pair(Color(0xFFF3C69F), Color(0xFF2E1E19)), // Honey tan + espresso hair
        Pair(Color(0xFFE0AC82), Color(0xFF161822)), // Golden brown + jet hair
        Pair(Color(0xFFC88D63), Color(0xFF241A33))  // Rich bronze + midnight plum hair
    )
    val (skinColor, hairColor) = palettes[avatarStyleIndex.coerceIn(0, palettes.lastIndex)]
    val isBlinking = blinkCycle > 0.94f && phase != LiveVoicePhase.SPEAKING

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f + bobOffset
        val faceR = w * 0.30f

        // Outer glowing aura ring
        val auraScale = when (phase) {
            LiveVoicePhase.LISTENING -> 1.0f + micRmsLevel * 0.24f
            LiveVoicePhase.SPEAKING -> ringScale
            LiveVoicePhase.THINKING -> ringScale
            else -> 1.0f
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = if (phase == LiveVoicePhase.SPEAKING || phase == LiveVoicePhase.LISTENING) 0.48f else 0.24f),
                    accentColor.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = w * 0.50f * auraScale
            ),
            radius = w * 0.50f * auraScale,
            center = Offset(cx, cy)
        )

        // Crisp ring border
        drawCircle(
            color = accentColor.copy(alpha = 0.65f),
            radius = w * 0.40f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.022f)
        )

        // Dark backdrop inside portrait circle
        drawCircle(
            brush = Brush.verticalGradient(
                listOf(
                    accentColor.copy(alpha = 0.30f),
                    Color(0xFF141322)
                )
            ),
            radius = w * 0.388f,
            center = Offset(cx, cy)
        )

        // Shoulders / jacket
        drawRoundRect(
            color = accentColor.copy(alpha = 0.85f),
            topLeft = Offset(cx - faceR * 0.98f, cy + faceR * 0.72f),
            size = Size(faceR * 1.96f, faceR * 0.75f),
            cornerRadius = CornerRadius(faceR * 0.48f, faceR * 0.48f)
        )

        // Neck
        drawRoundRect(
            color = skinColor.copy(alpha = 0.92f),
            topLeft = Offset(cx - faceR * 0.22f, cy + faceR * 0.52f),
            size = Size(faceR * 0.44f, faceR * 0.32f),
            cornerRadius = CornerRadius(faceR * 0.14f, faceR * 0.14f)
        )

        // Back hair for Female style
        if (gender == VoiceGender.FEMALE) {
            drawCircle(
                color = hairColor,
                radius = faceR * 1.12f,
                center = Offset(cx, cy - faceR * 0.04f)
            )
            drawRoundRect(
                color = hairColor,
                topLeft = Offset(cx - faceR * 1.06f, cy - faceR * 0.02f),
                size = Size(faceR * 2.12f, faceR * 1.05f),
                cornerRadius = CornerRadius(faceR * 0.45f, faceR * 0.45f)
            )
        }

        // Face oval
        drawOval(
            color = skinColor,
            topLeft = Offset(cx - faceR * 0.86f, cy - faceR * 0.92f),
            size = Size(faceR * 1.72f, faceR * 1.78f)
        )

        // Soft cheek blush
        drawCircle(
            color = Color(0xFFFF7B9C).copy(alpha = if (expression == AvatarExpression.HAPPY) 0.32f else 0.16f),
            radius = faceR * 0.18f,
            center = Offset(cx - faceR * 0.46f, cy + faceR * 0.14f)
        )
        drawCircle(
            color = Color(0xFFFF7B9C).copy(alpha = if (expression == AvatarExpression.HAPPY) 0.32f else 0.16f),
            radius = faceR * 0.18f,
            center = Offset(cx + faceR * 0.46f, cy + faceR * 0.14f)
        )

        // Front hair styling (distinct Male vs Female)
        val hairPath = Path().apply {
            if (gender == VoiceGender.MALE) {
                moveTo(cx - faceR * 0.90f, cy - faceR * 0.25f)
                quadraticTo(cx - faceR * 0.88f, cy - faceR * 1.18f, cx, cy - faceR * 1.12f)
                quadraticTo(cx + faceR * 0.90f, cy - faceR * 1.14f, cx + faceR * 0.90f, cy - faceR * 0.25f)
                quadraticTo(cx + faceR * 0.55f, cy - faceR * 0.72f, cx + faceR * 0.10f, cy - faceR * 0.56f)
                quadraticTo(cx - faceR * 0.45f, cy - faceR * 0.74f, cx - faceR * 0.90f, cy - faceR * 0.25f)
                close()
            } else {
                moveTo(cx - faceR * 0.92f, cy - faceR * 0.10f)
                quadraticTo(cx - faceR * 0.92f, cy - faceR * 1.14f, cx, cy - faceR * 1.08f)
                quadraticTo(cx + faceR * 0.92f, cy - faceR * 1.14f, cx + faceR * 0.92f, cy - faceR * 0.10f)
                quadraticTo(cx + faceR * 0.45f, cy - faceR * 0.70f, cx, cy - faceR * 0.58f)
                quadraticTo(cx - faceR * 0.45f, cy - faceR * 0.70f, cx - faceR * 0.92f, cy - faceR * 0.10f)
                close()
            }
        }
        drawPath(hairPath, color = hairColor)

        // Small glowing bindi for female ethnic touch or subtle headset accent for male
        if (gender == VoiceGender.FEMALE) {
            drawCircle(
                color = accentColor,
                radius = faceR * 0.055f,
                center = Offset(cx, cy - faceR * 0.34f)
            )
        } else {
            // Sleek side mic/ear-glow indicator
            drawCircle(
                color = accentColor,
                radius = faceR * 0.10f,
                center = Offset(cx + faceR * 0.88f, cy + faceR * 0.04f)
            )
        }

        // Eyebrows based on expression
        val browY = cy - faceR * 0.20f
        val leftBrowTilt = when (expression) {
            AvatarExpression.ANGRY -> faceR * 0.08f
            AvatarExpression.SAD, AvatarExpression.CONFUSED -> -faceR * 0.07f
            AvatarExpression.SURPRISED -> -faceR * 0.10f
            else -> 0f
        }
        val rightBrowTilt = when (expression) {
            AvatarExpression.ANGRY -> faceR * 0.08f
            AvatarExpression.SAD -> -faceR * 0.07f
            AvatarExpression.CONFUSED -> faceR * 0.06f
            AvatarExpression.SURPRISED -> -faceR * 0.10f
            else -> 0f
        }
        val browColor = hairColor.copy(alpha = 0.92f)
        drawLine(
            color = browColor,
            start = Offset(cx - faceR * 0.48f, browY + leftBrowTilt),
            end = Offset(cx - faceR * 0.18f, browY - leftBrowTilt * 0.5f),
            strokeWidth = faceR * 0.07f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = browColor,
            start = Offset(cx + faceR * 0.18f, browY - rightBrowTilt * 0.5f),
            end = Offset(cx + faceR * 0.48f, browY + rightBrowTilt),
            strokeWidth = faceR * 0.07f,
            cap = StrokeCap.Round
        )

        // Eyes (blink smoothly)
        val eyeY = cy - faceR * 0.02f
        val eyeXOffset = faceR * 0.33f
        val eyeColor = Color(0xFF191529)
        if (isBlinking) {
            drawLine(
                color = eyeColor,
                start = Offset(cx - eyeXOffset - faceR * 0.10f, eyeY),
                end = Offset(cx - eyeXOffset + faceR * 0.10f, eyeY),
                strokeWidth = faceR * 0.06f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = eyeColor,
                start = Offset(cx + eyeXOffset - faceR * 0.10f, eyeY),
                end = Offset(cx + eyeXOffset + faceR * 0.10f, eyeY),
                strokeWidth = faceR * 0.06f,
                cap = StrokeCap.Round
            )
        } else {
            val eyeR = if (expression == AvatarExpression.SURPRISED) faceR * 0.13f else faceR * 0.105f
            drawCircle(color = eyeColor, radius = eyeR, center = Offset(cx - eyeXOffset, eyeY))
            drawCircle(color = eyeColor, radius = eyeR, center = Offset(cx + eyeXOffset, eyeY))
            // Crisp specular catchlights
            drawCircle(
                color = Color.White,
                radius = eyeR * 0.34f,
                center = Offset(cx - eyeXOffset + eyeR * 0.28f, eyeY - eyeR * 0.28f)
            )
            drawCircle(
                color = Color.White,
                radius = eyeR * 0.34f,
                center = Offset(cx + eyeXOffset + eyeR * 0.28f, eyeY - eyeR * 0.28f)
            )
        }

        // Animated Mouth (lip-sync driven while speaking!)
        val mouthY = cy + faceR * 0.36f
        when (phase) {
            LiveVoicePhase.SPEAKING -> {
                val openAmount = (0.35f + 0.65f * abs(sin(lipPhase))).coerceIn(0.2f, 1.0f)
                val mouthW = faceR * (0.44f + 0.08f * openAmount)
                val mouthH = faceR * (0.12f + 0.24f * openAmount)
                drawOval(
                    color = Color(0xFF7B2B3F),
                    topLeft = Offset(cx - mouthW / 2f, mouthY - mouthH / 2f),
                    size = Size(mouthW, mouthH)
                )
                if (openAmount > 0.55f) {
                    drawRoundRect(
                        color = Color(0xFFFF8EA4),
                        topLeft = Offset(cx - mouthW * 0.25f, mouthY + mouthH * 0.08f),
                        size = Size(mouthW * 0.5f, mouthH * 0.34f),
                        cornerRadius = CornerRadius(faceR * 0.08f, faceR * 0.08f)
                    )
                }
            }
            LiveVoicePhase.THINKING -> {
                // Subtle focused oval + floating thinking dots
                drawRoundRect(
                    color = Color(0xFF7B2B3F),
                    topLeft = Offset(cx - faceR * 0.14f, mouthY - faceR * 0.04f),
                    size = Size(faceR * 0.28f, faceR * 0.08f),
                    cornerRadius = CornerRadius(faceR * 0.05f, faceR * 0.05f)
                )
                for (i in 0..2) {
                    val bounce = sin(lipPhase + i * 1.1f).toFloat() * faceR * 0.08f
                    drawCircle(
                        color = accentColor,
                        radius = faceR * 0.065f,
                        center = Offset(cx + faceR * (0.85f + i * 0.18f), cy - faceR * 0.90f + bounce)
                    )
                }
            }
            else -> {
                val smilePath = Path().apply {
                    when (expression) {
                        AvatarExpression.SAD, AvatarExpression.ANGRY -> {
                            moveTo(cx - faceR * 0.22f, mouthY + faceR * 0.06f)
                            quadraticTo(cx, mouthY - faceR * 0.10f, cx + faceR * 0.22f, mouthY + faceR * 0.06f)
                        }
                        AvatarExpression.SURPRISED -> {
                            addOval(
                                androidx.compose.ui.geometry.Rect(
                                    cx - faceR * 0.13f,
                                    mouthY - faceR * 0.12f,
                                    cx + faceR * 0.13f,
                                    mouthY + faceR * 0.14f
                                )
                            )
                        }
                        AvatarExpression.CONFUSED -> {
                            moveTo(cx - faceR * 0.20f, mouthY + faceR * 0.02f)
                            quadraticTo(cx, mouthY - faceR * 0.02f, cx + faceR * 0.20f, mouthY - faceR * 0.08f)
                        }
                        AvatarExpression.SERIOUS -> {
                            moveTo(cx - faceR * 0.20f, mouthY)
                            lineTo(cx + faceR * 0.20f, mouthY)
                        }
                        else -> {
                            moveTo(cx - faceR * 0.26f, mouthY - faceR * 0.02f)
                            quadraticTo(cx, mouthY + faceR * 0.22f, cx + faceR * 0.26f, mouthY - faceR * 0.02f)
                        }
                    }
                }
                drawPath(
                    path = smilePath,
                    color = Color(0xFF7B2B3F),
                    style = Stroke(width = faceR * 0.075f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

fun moodToAvatarExpression(mood: DetectedMood): AvatarExpression = when (mood) {
    DetectedMood.HAPPY, DetectedMood.PLAYFUL -> AvatarExpression.HAPPY
    DetectedMood.SAD, DetectedMood.DISTRESS_SAFETY -> AvatarExpression.SAD
    DetectedMood.ANGRY -> AvatarExpression.ANGRY
    DetectedMood.SERIOUS -> AvatarExpression.SERIOUS
    DetectedMood.NEUTRAL -> AvatarExpression.NEUTRAL
}
