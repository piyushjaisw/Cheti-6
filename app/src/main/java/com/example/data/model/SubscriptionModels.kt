package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties

enum class SubscriptionPlan(val key: String, val displayName: String) {
    FREE("free", "Free"),
    PRO("pro", "CHETI AI Pro");

    companion object {
        fun fromKey(key: String?): SubscriptionPlan =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FREE
    }
}

enum class BillingCycle(
    val key: String,
    val label: String,
    val shortPeriod: String,
    val priceInr: Int,
    val perMonthNote: String,
    val savingsBadge: String?
) {
    MONTHLY(
        key = "monthly",
        label = "Pro Monthly",
        shortPeriod = "/month",
        priceInr = 99,
        perMonthNote = "Cancel kabhi bhi • UPI / Card / NetBanking",
        savingsBadge = null
    ),
    YEARLY(
        key = "yearly",
        label = "Pro Yearly",
        shortPeriod = "/year",
        priceInr = 799,
        perMonthNote = "Sirf ₹67/month • Annual billing",
        savingsBadge = "SAVE 33%"
    );

    companion object {
        fun fromKey(key: String?): BillingCycle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: YEARLY
    }
}

enum class SubscriptionStatus(val key: String) {
    NONE("none"),
    CREATED("created"),
    ACTIVE("active"),
    PAST_DUE("past_due"),
    CANCELLED("cancelled"),
    EXPIRED("expired");

    companion object {
        fun fromKey(key: String?): SubscriptionStatus =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: NONE
    }
}

/**
 * Explains why the contextual Upgrade to Pro sheet was opened so copy feels relevant and helpful.
 */
enum class PaywallReason(
    val headline: String,
    val detail: String,
    val badgeLabel: String
) {
    MESSAGE_LIMIT(
        headline = "Aaj ke Free Messages poore!",
        detail = "Roz ke 25 free messages use ho gaye. Pro se 300 messages/day aur fast AI reply pao.",
        badgeLabel = "Daily Limit"
    ),
    CREATOR_LIMIT(
        headline = "Creator Daily Limit Reach!",
        detail = "Aaj ke 3 free Creator Studio generations use ho gaye. Pro ke saath 50/day banao.",
        badgeLabel = "Creator Studio"
    ),
    CREATOR_EXPORT(
        headline = ".MD / .TXT Export is Pro",
        detail = "Scripts aur prompts seedha file (.md / .txt) mein save karne ke liye CHETI AI Pro lo.",
        badgeLabel = "Pro Export"
    ),
    PRO_VOICE(
        headline = "Ye Pro Voice Style Hai",
        detail = "Starter 6 voices bilkul free hain. Baaki 18 Royal, Savage, Deep, Romantic voices Pro mein khultin hain.",
        badgeLabel = "Pro Voices"
    ),
    IMAGE_LIMIT(
        headline = "Aaj ki Free Images poori!",
        detail = "Aaj ki 3 free AI images use ho gayi hain. Kal phir 3 free milengi, ya Pro se 25 images/day banao.",
        badgeLabel = "AI Images"
    ),
    MANUAL_MANAGE(
        headline = "CHETI AI Pro Membership",
        detail = "UPI AutoPay, Card ya NetBanking se subscribe karo — kabhi bhi manage kar sakte ho.",
        badgeLabel = "Subscription"
    )
}

/**
 * Read-only Firestore entitlement document stored at:
 *   /users/{uid}/subscription/current
 *
 * Security rule invariant: ONLY the trusted subscription backend (Admin SDK)
 * can create or modify this document after verifying Razorpay HMAC signatures
 * or webhooks. Clients can strictly read their own document.
 */
@Keep
@IgnoreExtraProperties
data class FirestoreSubscriptionDoc(
    val plan: String = "free",
    val billingCycle: String = "",
    val status: String = "none",
    val razorpaySubscriptionId: String = "",
    val currentPeriodEndMillis: Long = 0L,
    val updatedAt: Timestamp? = null
)

@Immutable
data class SubscriptionState(
    val plan: SubscriptionPlan = SubscriptionPlan.FREE,
    val billingCycle: BillingCycle? = null,
    val status: SubscriptionStatus = SubscriptionStatus.NONE,
    val razorpaySubscriptionId: String = "",
    val currentPeriodEndMillis: Long = 0L,
    val isSyncing: Boolean = false
) {
    val isProActive: Boolean
        get() {
            if (plan != SubscriptionPlan.PRO) return false
            if (status != SubscriptionStatus.ACTIVE) return false
            if (currentPeriodEndMillis > 0L && currentPeriodEndMillis <= System.currentTimeMillis()) {
                return false
            }
            return true
        }

    val dailyMessageLimit: Int
        get() = if (isProActive) PRO_DAILY_MESSAGES else FREE_DAILY_MESSAGES

    val dailyCreatorLimit: Int
        get() = if (isProActive) PRO_DAILY_CREATOR_RUNS else FREE_DAILY_CREATOR_RUNS

    val dailyImageLimit: Int
        get() = if (isProActive) PRO_DAILY_IMAGES else FREE_DAILY_IMAGES

    val statusLabel: String
        get() = when {
            isProActive && billingCycle == BillingCycle.YEARLY -> "Pro Yearly Active"
            isProActive -> "Pro Monthly Active"
            status == SubscriptionStatus.PAST_DUE -> "Payment Pending"
            status == SubscriptionStatus.CANCELLED -> "Cancelled"
            status == SubscriptionStatus.EXPIRED -> "Expired"
            else -> "Free Plan"
        }

    companion object {
        const val FREE_DAILY_MESSAGES = 25
        const val PRO_DAILY_MESSAGES = 300
        const val FREE_DAILY_CREATOR_RUNS = 3
        const val PRO_DAILY_CREATOR_RUNS = 50
        const val FREE_DAILY_IMAGES = 3
        const val PRO_DAILY_IMAGES = 25
    }
}

@Immutable
data class UsageQuotaState(
    val dateKey: String = "",
    val messagesUsedToday: Int = 0,
    val creatorGenerationsToday: Int = 0,
    val imagesGeneratedToday: Int = 0
)

/**
 * Defines which Voice Style presets are free starters (3 Male + 3 Female).
 * The remaining 18 expressive presets unlock with CHETI AI Pro.
 */
object SubscriptionCatalog {
    val FreeStarterVoiceIds: Set<String> = setOf(
        // Free Male starter voices (3)
        "male_best_friend",
        "male_intelligent",
        "male_funny",
        // Free Female starter voices (3)
        "female_best_friend",
        "female_caring",
        "female_funny"
    )

    fun isVoiceLocked(styleId: String, isProActive: Boolean): Boolean {
        if (isProActive) return false
        return styleId !in FreeStarterVoiceIds
    }
}
