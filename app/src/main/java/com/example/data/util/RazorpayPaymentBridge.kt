package com.example.data.util

import android.app.Activity
import android.util.Log
import com.example.data.model.BillingCycle
import com.razorpay.Checkout
import com.razorpay.PaymentData
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONObject

sealed class RazorpayPaymentEvent {
    data class Success(
        val paymentId: String,
        val subscriptionId: String,
        val signature: String
    ) : RazorpayPaymentEvent()

    data class Error(
        val code: Int,
        val message: String,
        val cancelled: Boolean
    ) : RazorpayPaymentEvent()
}

/**
 * Bridges Activity-scoped Razorpay Checkout callbacks into Compose/ViewModel flows.
 *
 * Intentionally avoids eager Checkout.preload() during cold start so Chromium WebView
 * is only initialized lazily when a user actually starts a payment checkout.
 */
object RazorpayPaymentBridge {
    private const val TAG = "RazorpayBridge"

    private val _events = MutableSharedFlow<RazorpayPaymentEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<RazorpayPaymentEvent> = _events.asSharedFlow()

    @Volatile
    private var activeSubscriptionId: String = ""

    fun openSubscriptionCheckout(
        activity: Activity,
        keyId: String,
        subscriptionId: String,
        billingCycle: BillingCycle,
        userEmail: String?,
        userName: String?
    ): Result<Unit> {
        return try {
            activeSubscriptionId = subscriptionId
            val checkout = Checkout()
            checkout.setKeyID(keyId)

            val options = JSONObject().apply {
                put("name", "CHETI AI")
                put("description", "${billingCycle.label} • ₹${billingCycle.priceInr}${billingCycle.shortPeriod}")
                put("currency", "INR")
                put("subscription_id", subscriptionId)
                put("theme.color", "#FF7A18")
                put("retry", JSONObject().apply {
                    put("enabled", true)
                    put("max_count", 2)
                })
                val prefill = JSONObject().apply {
                    if (!userEmail.isNullOrBlank()) put("email", userEmail.trim())
                    if (!userName.isNullOrBlank()) put("name", userName.trim())
                }
                if (prefill.length() > 0) {
                    put("prefill", prefill)
                }
            }
            checkout.open(activity, options)
            Result.success(Unit)
        } catch (e: Exception) {
            activeSubscriptionId = ""
            Log.e(TAG, "Failed to open Razorpay Checkout", e)
            Result.failure(e)
        }
    }

    fun dispatchSuccess(paymentId: String?, paymentData: PaymentData?) {
        val resolvedPaymentId = paymentData?.paymentId?.ifBlank { paymentId.orEmpty() }
            ?: paymentId.orEmpty()
        val resolvedSubId = activeSubscriptionId
        val resolvedSignature = paymentData?.signature.orEmpty()
        activeSubscriptionId = ""

        if (resolvedPaymentId.isBlank() || resolvedSubId.isBlank() || resolvedSignature.isBlank()) {
            _events.tryEmit(
                RazorpayPaymentEvent.Error(
                    code = -1,
                    message = "Incomplete payment verification data mila. Support ko email karo.",
                    cancelled = false
                )
            )
            return
        }
        _events.tryEmit(
            RazorpayPaymentEvent.Success(
                paymentId = resolvedPaymentId,
                subscriptionId = resolvedSubId,
                signature = resolvedSignature
            )
        )
    }

    fun dispatchError(code: Int, response: String?) {
        activeSubscriptionId = ""
        val cancelled = code == Checkout.PAYMENT_CANCELED
        val friendlyMessage = if (cancelled) {
            "Payment cancel ho gaya — koi paisa nahi kata."
        } else {
            parseErrorDescription(response)
                ?: "Payment poora nahi ho paya (code $code). Dobara try karo."
        }
        _events.tryEmit(
            RazorpayPaymentEvent.Error(
                code = code,
                message = friendlyMessage,
                cancelled = cancelled
            )
        )
    }

    private fun parseErrorDescription(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return try {
            val root = JSONObject(raw)
            val errObj = root.optJSONObject("error")
            errObj?.optString("description")?.takeIf { it.isNotBlank() }
                ?: root.optString("description").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }
}
