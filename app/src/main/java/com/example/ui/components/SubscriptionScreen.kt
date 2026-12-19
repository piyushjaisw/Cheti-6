package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

private val SubGold = Color(0xFFF5B014)
private val SubSaffron = Color(0xFFFF7A18)

private data class PlanComparisonRow(
    val feature: String,
    val freeValue: String,
    val proValue: String
)

private val PlanComparisonRows = listOf(
    PlanComparisonRow("AI Messages / day", "${SubscriptionState.FREE_DAILY_MESSAGES}", "${SubscriptionState.PRO_DAILY_MESSAGES}"),
    PlanComparisonRow("AI Images / day", "${SubscriptionState.FREE_DAILY_IMAGES}", "${SubscriptionState.PRO_DAILY_IMAGES}"),
    PlanComparisonRow("Creator Studio / day", "${SubscriptionState.FREE_DAILY_CREATOR_RUNS}", "${SubscriptionState.PRO_DAILY_CREATOR_RUNS}"),
    PlanComparisonRow("Expressive Voices", "6 Free", "All 24"),
    PlanComparisonRow(".MD / .TXT Exports", "—", "Included"),
    PlanComparisonRow("Response Priority", "Standard", "Priority")
)

/**
 * Dedicated full-screen Subscription & Razorpay Checkout screen allowing users to
 * compare Free vs Pro Monthly/Yearly plans, track daily usage, manage active plans,
 * and initiate real Razorpay Subscriptions checkout (UPI, Cards, NetBanking).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubscriptionScreen(
    reason: PaywallReason,
    subscription: SubscriptionState,
    usageQuota: UsageQuotaState,
    isBillingConfigured: Boolean,
    isProcessing: Boolean,
    statusMessage: String?,
    isErrorMessage: Boolean,
    onBack: () -> Unit,
    onStartCheckout: (BillingCycle) -> Unit,
    onRefreshPlan: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val extended = ChetiTheme.extended
    val supportEmail = stringResource(R.string.support_email)
    var selectedCycle by remember { mutableStateOf(subscription.billingCycle ?: BillingCycle.YEARLY) }

    val openSupportEmail: (String) -> Unit = { subjectSuffix ->
        val subject = "CHETI AI Subscription - $subjectSuffix"
        val body = buildString {
            appendLine("Plan Status: ${subscription.statusLabel}")
            if (subscription.razorpaySubscriptionId.isNotBlank()) {
                appendLine("Subscription ID: ${subscription.razorpaySubscriptionId}")
            }
            appendLine()
            appendLine("Apni request yahan likhein:")
        }
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$supportEmail")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        } else {
            Toast.makeText(context, "Support email: $supportEmail", Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("subscription_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Wapas jao"
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Subscription Plans",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = subscription.statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (subscription.isProActive) extended.success else extended.mutedText
                                )
                            )
                        }
                        IconButton(
                            onClick = onRefreshPlan,
                            enabled = !isProcessing && !subscription.isSyncing,
                            modifier = Modifier.testTag("subscription_refresh_button")
                        ) {
                            if (subscription.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Plan status refresh karo"
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = extended.subtleBorder)
                }
            }
        },
        bottomBar = {
            if (!subscription.isProActive) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subscription_checkout_bar")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { onStartCheckout(selectedCycle) },
                            enabled = !isProcessing && isBillingConfigured,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SubSaffron,
                                contentColor = Color.White,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                disabledContentColor = extended.mutedText
                            ),
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("subscription_pay_razorpay_button")
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Checkout ready ho raha hai...")
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Upgrade with Razorpay • ₹${selectedCycle.priceInr}${selectedCycle.shortPeriod}",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = extended.mutedText,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Secured by Razorpay • UPI, Cards & NetBanking",
                                style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Card
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(SubGold, SubSaffron))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = "CHETI AI Pro",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        text = if (subscription.isProActive) "You're on CHETI AI Pro" else "Upgrade to CHETI AI Pro",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (subscription.isProActive) {
                            "Aapko Pro voices, Creator exports aur higher daily limits active hain."
                        } else {
                            reason.detail
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(color = extended.mutedText),
                        textAlign = TextAlign.Center
                    )
                }

                // Live status banner (success / error / payment verifying)
                AnimatedVisibility(visible = !statusMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isErrorMessage) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isErrorMessage) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subscription_status_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isErrorMessage) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (isErrorMessage) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = statusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (isErrorMessage) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Honest setup notice when Razorpay backend isn't configured yet
                if (!subscription.isProActive && !isBillingConfigured) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, SubGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subscription_config_notice")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = SubSaffron,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Razorpay backend setup pending",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Live payment chalu karne ke liye AI Studio Secrets mein public RAZORPAY_KEY_ID aur HTTPS SUBSCRIPTION_API_BASE_URL configure karein. Secret key sirf server par rakhein.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = extended.mutedText)
                                )
                            }
                        }
                    }
                }

                // Active Pro Plan Card OR Monthly/Yearly Plan Selection
                if (subscription.isProActive) {
                    ActivePlanManagementCard(
                        subscription = subscription,
                        onRefresh = onRefreshPlan,
                        onSupportClick = { openSupportEmail("Manage / Cancel") }
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Choose Your Plan",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        SubscriptionPlanOptionCard(
                            cycle = BillingCycle.YEARLY,
                            selected = selectedCycle == BillingCycle.YEARLY,
                            onClick = { selectedCycle = BillingCycle.YEARLY }
                        )
                        SubscriptionPlanOptionCard(
                            cycle = BillingCycle.MONTHLY,
                            selected = selectedCycle == BillingCycle.MONTHLY,
                            onClick = { selectedCycle = BillingCycle.MONTHLY }
                        )
                    }

                    // Supported Payment Methods Strip
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaymentMethodPill(Icons.Outlined.PhoneAndroid, "UPI / AutoPay")
                        PaymentMethodPill(Icons.Outlined.CreditCard, "Cards")
                        PaymentMethodPill(Icons.Outlined.AccountBalance, "NetBanking")
                    }
                }

                // Today's Usage Card
                SubscriptionUsageCard(
                    usageQuota = usageQuota,
                    subscription = subscription
                )

                // Free vs Pro Comparison Table (truthful, matches enforced limits)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, extended.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Feature",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = extended.mutedText,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.weight(1.4f)
                            )
                            Text(
                                text = "Free",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = extended.mutedText,
                                    fontWeight = FontWeight.Bold
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(0.8f)
                            )
                            Text(
                                text = "Pro",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = SubSaffron,
                                    fontWeight = FontWeight.Bold
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                        HorizontalDivider(color = extended.subtleBorder)
                        PlanComparisonRows.forEachIndexed { index, row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = row.feature,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    modifier = Modifier.weight(1.4f)
                                )
                                Text(
                                    text = row.freeValue,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = extended.mutedText
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.8f)
                                )
                                Text(
                                    text = row.proValue,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                            if (index < PlanComparisonRows.lastIndex) {
                                HorizontalDivider(color = extended.subtleBorder.copy(alpha = 0.5f))
                            }
                        }
                    }
                }

                // Support / Billing Help Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { openSupportEmail("Billing Help") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("subscription_support_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Email,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Billing Help & Support")
                    }
                }

                Text(
                    text = "Plan limits reset daily. Payments are verified securely via Razorpay server webhooks — never billed twice.",
                    style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun SubscriptionPlanOptionCard(
    cycle: BillingCycle,
    selected: Boolean,
    onClick: () -> Unit
) {
    val extended = ChetiTheme.extended
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            SubSaffron.copy(alpha = if (extended.isDark) 0.14f else 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) SubSaffron else extended.subtleBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("subscription_plan_${cycle.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) SubSaffron else Color.Transparent)
                    .let { mod ->
                        if (!selected) {
                            mod.background(MaterialTheme.colorScheme.surfaceVariant)
                        } else mod
                    },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = cycle.label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    if (cycle.savingsBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SubGold.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = cycle.savingsBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (extended.isDark) SubGold else Color(0xFF92400E),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = cycle.perMonthNote,
                    style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "₹${cycle.priceInr}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selected) SubSaffron else MaterialTheme.colorScheme.onSurface
                    )
                )
                Text(
                    text = cycle.shortPeriod,
                    style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
                )
            }
        }
    }
}

@Composable
private fun ActivePlanManagementCard(
    subscription: SubscriptionState,
    onRefresh: () -> Unit,
    onSupportClick: () -> Unit
) {
    val extended = ChetiTheme.extended
    val expiryLabel = remember(subscription.currentPeriodEndMillis) {
        if (subscription.currentPeriodEndMillis > 0L) {
            SimpleDateFormat("d MMM yyyy", Locale.US).format(Date(subscription.currentPeriodEndMillis))
        } else null
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.5.dp, extended.success.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = extended.success,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = subscription.statusLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            if (expiryLabel != null) {
                Text(
                    text = "Active until: $expiryLabel",
                    style = MaterialTheme.typography.bodySmall.copy(color = extended.mutedText)
                )
            }
            if (subscription.razorpaySubscriptionId.isNotBlank()) {
                Text(
                    text = "Subscription ID: ${subscription.razorpaySubscriptionId}",
                    style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRefresh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync Status")
                }
                OutlinedButton(
                    onClick = onSupportClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Manage / Cancel")
                }
            }
        }
    }
}

@Composable
private fun PaymentMethodPill(
    icon: ImageVector,
    label: String
) {
    val extended = ChetiTheme.extended
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, extended.subtleBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
            )
        }
    }
}

@Composable
private fun SubscriptionUsageCard(
    usageQuota: UsageQuotaState,
    subscription: SubscriptionState
) {
    val extended = ChetiTheme.extended
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, extended.subtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Aaj ka Usage",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            SubQuotaBar("AI Messages", usageQuota.messagesUsedToday, subscription.dailyMessageLimit)
            SubQuotaBar("AI Images", usageQuota.imagesGeneratedToday, subscription.dailyImageLimit)
            SubQuotaBar("Creator Studio", usageQuota.creatorGenerationsToday, subscription.dailyCreatorLimit)
        }
    }
}

@Composable
private fun SubQuotaBar(
    label: String,
    used: Int,
    limit: Int
) {
    val safeLimit = limit.coerceAtLeast(1)
    val progress = (used.toFloat() / safeLimit).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall)
            Text(
                text = "$used / $limit",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (progress >= 1f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            strokeCap = StrokeCap.Round,
            color = if (progress >= 1f) MaterialTheme.colorScheme.error else SubSaffron,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )
    }
}
