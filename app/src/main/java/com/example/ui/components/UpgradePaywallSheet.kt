package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BillingCycle
import com.example.data.model.PaywallReason
import com.example.data.model.SubscriptionState
import com.example.data.model.UsageQuotaState
import com.example.ui.theme.ChetiTheme
import com.example.ui.theme.PlayfairDisplayFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ProGold = Color(0xFFF5B014)
private val ProSaffron = Color(0xFFFF7A18)

private data class ProPerkItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

private val ProPerks = listOf(
    ProPerkItem(
        title = "All 24 Voice Styles (12 Boy + 12 Girl)",
        subtitle = "Royal, Savage, Deep, Romantic, Attitude, Desi aur zyada",
        icon = Icons.Outlined.GraphicEq
    ),
    ProPerkItem(
        title = "Creator Studio .MD & .TXT Exports",
        subtitle = "YouTube scripts, image/video prompts aur lyrics seedha save karo",
        icon = Icons.Outlined.Description
    ),
    ProPerkItem(
        title = "Higher Daily Limits",
        subtitle = "300 AI messages, 50 Creator runs & 25 AI images/day",
        icon = Icons.Rounded.Bolt
    ),
    ProPerkItem(
        title = "Priority AI & Future Packs",
        subtitle = "Fast streaming responses aur aane wale naye Creator tools",
        icon = Icons.Rounded.AutoAwesome
    )
)

/**
 * Polished contextual Upgrade to Pro & Subscription Management sheet powered by Razorpay
 * (UPI AutoPay, Cards, and NetBanking).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UpgradePaywallSheet(
    reason: PaywallReason,
    subscription: SubscriptionState,
    usageQuota: UsageQuotaState,
    isBillingConfigured: Boolean,
    isProcessing: Boolean,
    statusMessage: String?,
    isErrorMessage: Boolean,
    onDismiss: () -> Unit,
    onStartCheckout: (BillingCycle) -> Unit,
    onRefreshPlan: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = ChetiTheme.extended
    val supportEmail = stringResource(R.string.support_email)

    var selectedCycle by remember { mutableStateOf(BillingCycle.YEARLY) }

    val openSupportEmail: (String) -> Unit = { subjectSuffix ->
        val subject = "CHETI AI Subscription - $subjectSuffix"
        val body = buildString {
            appendLine("Plan Status: ${subscription.statusLabel}")
            if (subscription.razorpaySubscriptionId.isNotBlank()) {
                appendLine("Subscription ID: ${subscription.razorpaySubscriptionId}")
            }
            appendLine()
            appendLine("Apni problem ya request yahan likhein:")
        }
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$supportEmail")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        } else {
            Toast.makeText(context, "Email: $supportEmail", Toast.LENGTH_LONG).show()
        }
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
            // Top bar with subtle Pro badge & close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ProGold.copy(alpha = if (extended.isDark) 0.16f else 0.18f),
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = if (extended.isDark) ProGold else Color(0xFFB45309),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (subscription.isProActive) "PRO ACTIVE" else reason.badgeLabel.uppercase(Locale.ROOT),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (extended.isDark) ProGold else Color(0xFF92400E),
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            )
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_paywall_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Subscription sheet band karo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero header
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(ProGold, ProSaffron))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = "CHETI AI Pro",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Text(
                        text = if (subscription.isProActive) "Aap CHETI AI Pro par ho!" else "CHETI AI Pro",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (subscription.isProActive) {
                            "Saari 24 voices, unlimited exports aur high daily limits unlocked hain."
                        } else {
                            reason.headline
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = if (extended.isDark) ProGold else Color(0xFFB45309),
                            fontWeight = FontWeight.SemiBold
                        ),
                        textAlign = TextAlign.Center
                    )
                    if (!subscription.isProActive) {
                        Text(
                            text = reason.detail,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 18.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Today's Usage Quota Card
                UsageQuotaCard(
                    usageQuota = usageQuota,
                    subscription = subscription
                )

                if (subscription.isProActive) {
                    ActivePlanDetailsCard(
                        subscription = subscription,
                        isProcessing = isProcessing,
                        onRefresh = onRefreshPlan,
                        onManageOrCancel = { openSupportEmail("Manage / Cancel") }
                    )
                } else {
                    // Side-by-side Plan Selector Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlanOptionCard(
                            cycle = BillingCycle.MONTHLY,
                            isSelected = selectedCycle == BillingCycle.MONTHLY,
                            onSelect = { selectedCycle = BillingCycle.MONTHLY },
                            modifier = Modifier.weight(1f)
                        )
                        PlanOptionCard(
                            cycle = BillingCycle.YEARLY,
                            isSelected = selectedCycle == BillingCycle.YEARLY,
                            onSelect = { selectedCycle = BillingCycle.YEARLY },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Perks Breakdown
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, extended.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Text(
                                text = "Pro mein kya milega",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            ProPerks.forEach { perk ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(ProGold.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = perk.icon,
                                            contentDescription = null,
                                            tint = if (extended.isDark) ProGold else Color(0xFFB45309),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = perk.title,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                        Text(
                                            text = perk.subtitle,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Payment Methods Row (Razorpay UPI / Cards / NetBanking)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaymentMethodPill(Icons.Rounded.QrCode2, "UPI AutoPay")
                        PaymentMethodPill(Icons.Outlined.CreditCard, "Cards")
                        PaymentMethodPill(Icons.Outlined.AccountBalance, "NetBanking")
                    }

                    // Setup notice when Razorpay backend isn't configured yet
                    AnimatedVisibility(visible = !isBillingConfigured) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = if (extended.isDark) ProGold else Color(0xFFB45309),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Razorpay live payments ke liye AI Studio Secrets panel mein public RAZORPAY_KEY_ID aur HTTPS SUBSCRIPTION_API_BASE_URL set karein (private secret server par hi rahega).",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.sp
                                    )
                                )
                            }
                        }
                    }
                }

                // Inline status / error / cancellation feedback
                AnimatedVisibility(visible = !statusMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isErrorMessage) {
                            extended.errorContainer
                        } else {
                            extended.successContainer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = if (isErrorMessage) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    extended.success
                                },
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (!subscription.isProActive) {
                    // Primary Razorpay Checkout CTA
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                if (isProcessing) {
                                    Brush.horizontalGradient(
                                        listOf(ProGold.copy(alpha = 0.6f), ProSaffron.copy(alpha = 0.6f))
                                    )
                                } else {
                                    Brush.horizontalGradient(listOf(ProGold, ProSaffron))
                                }
                            )
                            .clickable(enabled = !isProcessing) {
                                onStartCheckout(selectedCycle)
                            }
                            .testTag("paywall_continue_razorpay_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isProcessing) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Text(
                                    text = "Connecting Razorpay...",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        } else {
                            Text(
                                text = "Continue with Razorpay  •  ₹${selectedCycle.priceInr}${selectedCycle.shortPeriod}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = extended.mutedText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Secured by Razorpay • Server-verified activation",
                            style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        TextButton(
                            onClick = onRefreshPlan,
                            enabled = !isProcessing,
                            modifier = Modifier.testTag("paywall_refresh_plan_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Already paid? Refresh Plan")
                        }
                        TextButton(
                            onClick = { openSupportEmail("Payment Help") },
                            modifier = Modifier.testTag("paywall_support_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Email,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Help")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun UsageQuotaCard(
    usageQuota: UsageQuotaState,
    subscription: SubscriptionState
) {
    val extended = ChetiTheme.extended
    val msgLimit = subscription.dailyMessageLimit
    val creatorLimit = subscription.dailyCreatorLimit
    val imageLimit = subscription.dailyImageLimit
    val msgProgress = (usageQuota.messagesUsedToday.toFloat() / msgLimit.coerceAtLeast(1)).coerceIn(0f, 1f)
    val creatorProgress = (usageQuota.creatorGenerationsToday.toFloat() / creatorLimit.coerceAtLeast(1)).coerceIn(0f, 1f)
    val imageProgress = (usageQuota.imagesGeneratedToday.toFloat() / imageLimit.coerceAtLeast(1)).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, extended.subtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aaj ka Usage",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = subscription.statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (subscription.isProActive) extended.success else extended.mutedText,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
            QuotaBarRow(
                label = "AI Messages",
                used = usageQuota.messagesUsedToday,
                limit = msgLimit,
                progress = msgProgress
            )
            QuotaBarRow(
                label = "AI Images",
                used = usageQuota.imagesGeneratedToday,
                limit = imageLimit,
                progress = imageProgress
            )
            QuotaBarRow(
                label = "Creator Studio",
                used = usageQuota.creatorGenerationsToday,
                limit = creatorLimit,
                progress = creatorProgress
            )
        }
    }
}

@Composable
private fun QuotaBarRow(
    label: String,
    used: Int,
    limit: Int,
    progress: Float
) {
    val barColor = if (progress >= 1f) MaterialTheme.colorScheme.error else ProSaffron
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            Text(
                text = "$used / $limit",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (progress >= 1f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}

@Composable
private fun PlanOptionCard(
    cycle: BillingCycle,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = ChetiTheme.extended
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.02f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "plan_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) ProSaffron else extended.subtleBorder,
        label = "plan_border"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) {
            ProGold.copy(alpha = if (extended.isDark) 0.14f else 0.15f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSelect)
            .testTag("plan_card_${cycle.key}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (cycle.savingsBadge != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ProSaffron
                    ) {
                        Text(
                            text = cycle.savingsBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Flexible",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = extended.mutedText,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = ProSaffron,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = cycle.label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "₹${cycle.priceInr}",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Text(
                    text = cycle.shortPeriod,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.padding(bottom = 3.dp, start = 2.dp)
                )
            }

            Text(
                text = cycle.perMonthNote,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 14.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActivePlanDetailsCard(
    subscription: SubscriptionState,
    isProcessing: Boolean,
    onRefresh: () -> Unit,
    onManageOrCancel: () -> Unit
) {
    val extended = ChetiTheme.extended
    val expiryText = remember(subscription.currentPeriodEndMillis) {
        if (subscription.currentPeriodEndMillis > 0L) {
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                .format(Date(subscription.currentPeriodEndMillis))
        } else {
            "Auto-renewing"
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = extended.successContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, extended.success.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = extended.success,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = subscription.statusLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Text(
                text = "Valid until: $expiryText",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            if (subscription.razorpaySubscriptionId.isNotBlank()) {
                Text(
                    text = "ID: ${subscription.razorpaySubscriptionId}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = extended.mutedText
                    )
                )
            }
            HorizontalDivider(color = extended.subtleBorder, modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !isProcessing,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("active_plan_refresh_button")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Refresh", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onManageOrCancel,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("active_plan_manage_button")
                ) {
                    Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Manage", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PaymentMethodPill(icon: ImageVector, label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, ChetiTheme.extended.subtleBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}
