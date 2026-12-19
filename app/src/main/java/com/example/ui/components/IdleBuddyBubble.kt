package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChetiTheme

data class IdleBuddyMessage(
    val badge: String,
    val text: String
)

object IdleBuddyCatalog {
    val messages: List<IdleBuddyMessage> = listOf(
        IdleBuddyMessage("Tip", "Try typing /image ek mountain sunrise — seedha free AI image chat mein ban jayegi!"),
        IdleBuddyMessage("Reminder", "Ek glass paani pi lo dost — screen se 20 second nazar hata ke aankhon ko break do."),
        IdleBuddyMessage("Joke", "Programmer ne chai kyon chhodi? Kyunki usmein Java zyada tha!"),
        IdleBuddyMessage("Tip", "Lambe chat mein purana message dhoondhna ho? Top bar ka Search icon dabao aur List kholo."),
        IdleBuddyMessage("Tip", "Bolke likhna hai? Mic icon dabao — Hindi aur English dono samajhta hai."),
        IdleBuddyMessage("Reminder", "Back straight rakho aur shoulders relax karo — kaam aur achha hoga!"),
        IdleBuddyMessage("Joke", "AI kabhi thakta nahi, par tum insaan ho — chhota sa stretch banta hai!"),
        IdleBuddyMessage("Tip", "Prompt mein style likho jaise 'anime', '3D' ya 'cinematic' — image aur mast aayegi.")
    )
}

/**
 * Calm, unobtrusive friendly bubble shown after 25s of inactivity.
 * Respects system reduced-motion settings and dismisses on any user interaction.
 */
@Composable
fun IdleBuddyBubble(
    visible: Boolean,
    message: IdleBuddyMessage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extended = ChetiTheme.extended
    val reduceMotion = remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }

    val enterAnim = if (reduceMotion) EnterTransition.None else {
        fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 2 }
    }
    val exitAnim = if (reduceMotion) ExitTransition.None else {
        fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 2 }
    }

    AnimatedVisibility(
        visible = visible,
        enter = enterAnim,
        exit = exitAnim,
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            tonalElevation = 2.dp,
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clickable(onClick = onDismiss)
                .testTag("idle_buddy_bubble")
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "CHETI Buddy • ${message.badge}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("idle_buddy_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Buddy bubble band karo",
                        tint = extended.mutedText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
