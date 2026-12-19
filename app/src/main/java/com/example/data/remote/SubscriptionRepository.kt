package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.BillingCycle
import com.example.data.model.FirestoreSubscriptionDoc
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionState
import com.example.data.model.SubscriptionStatus
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI

sealed class CreateSubscriptionResult {
    data class Ready(val razorpayKeyId: String, val subscriptionId: String) : CreateSubscriptionResult()
    data class NotConfigured(val message: String) : CreateSubscriptionResult()
    data class Failed(val message: String) : CreateSubscriptionResult()
}

sealed class VerifySubscriptionResult {
    data class Verified(val message: String) : VerifySubscriptionResult()
    data class Failed(val message: String) : VerifySubscriptionResult()
}

/**
 * Handles reading verified subscription entitlements from Firestore (owner read-only)
 * and communicating with the trusted Razorpay subscription backend over HTTPS using
 * the signed-in user's Firebase ID token.
 *
 * Security invariants:
 * - Client never stores RAZORPAY_KEY_SECRET and never writes plan/status directly to Firestore.
 * - Backend creates Razorpay subscriptions and verifies HMAC signatures before updating Firestore.
 */
class SubscriptionRepository(
    private val db: FirebaseFirestore,
    private val uid: String,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val subscriptionDocRef
        get() = db.collection("users")
            .document(uid)
            .collection("subscription")
            .document("current")

    val isBillingConfigured: Boolean
        get() = getValidatedBaseUrl() != null && BuildConfig.RAZORPAY_KEY_ID.isNotBlank()

    fun getConfigMissingReason(): String {
        val hasKey = BuildConfig.RAZORPAY_KEY_ID.isNotBlank()
        val hasUrl = getValidatedBaseUrl() != null
        return when {
            !hasKey && !hasUrl ->
                "Razorpay setup pending hai. AI Studio Secrets panel mein RAZORPAY_KEY_ID aur SUBSCRIPTION_API_BASE_URL (https://...) add karo."
            !hasKey ->
                "AI Studio Secrets panel mein public RAZORPAY_KEY_ID add karo."
            else ->
                "AI Studio Secrets panel mein HTTPS SUBSCRIPTION_API_BASE_URL add karo (backend HMAC verification ke liye zaroori hai)."
        }
    }

    fun observeSubscription(): Flow<SubscriptionState> {
        require(uid.isNotBlank()) { "Authenticated user ID required to observe subscription." }
        return subscriptionDocRef.snapshots().map { snapshot ->
            snapshot.toSubscriptionState()
        }
    }

    suspend fun refreshSubscription(): Result<SubscriptionState> {
        if (uid.isBlank()) {
            return Result.failure(IllegalStateException("Sign in karke plan refresh karo."))
        }
        return try {
            val snapshot = subscriptionDocRef.get().await()
            Result.success(snapshot.toSubscriptionState())
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: FirebaseFirestoreException) {
            Log.e(TAG, "Firestore subscription read failed: ${e.code}", e)
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(TAG, "Subscription refresh failed", e)
            Result.failure(e)
        }
    }

    suspend fun createSubscription(billingCycle: BillingCycle): CreateSubscriptionResult {
        val keyId = BuildConfig.RAZORPAY_KEY_ID.trim()
        val baseUrl = getValidatedBaseUrl()
        if (keyId.isBlank() || baseUrl == null) {
            return CreateSubscriptionResult.NotConfigured(getConfigMissingReason())
        }

        val idToken = fetchFirebaseIdToken()
            ?: return CreateSubscriptionResult.Failed("Login session verify nahi hui. Dobara sign in karo.")

        return withContext(Dispatchers.IO) {
            try {
                val payload = JSONObject().apply {
                    put("billingCycle", billingCycle.key)
                    put("plan", SubscriptionPlan.PRO.key)
                }
                val response = postJson(
                    urlString = "$baseUrl/subscriptions/create",
                    idToken = idToken,
                    body = payload
                )
                if (!response.isOk) {
                    val serverMsg = parseErrorMessage(response.body)
                    return@withContext CreateSubscriptionResult.Failed(
                        serverMsg ?: "Subscription create nahi ho payi (HTTP ${response.code})."
                    )
                }
                val json = JSONObject(response.body)
                val subscriptionId = json.optString("subscriptionId").trim()
                if (subscriptionId.isBlank() || !subscriptionId.startsWith("sub_")) {
                    return@withContext CreateSubscriptionResult.Failed(
                        "Server ne valid Razorpay subscription ID nahi diya."
                    )
                }
                CreateSubscriptionResult.Ready(
                    razorpayKeyId = keyId,
                    subscriptionId = subscriptionId
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.e(TAG, "Create subscription request failed", e)
                CreateSubscriptionResult.Failed(
                    "Billing server se connect nahi ho paya. Internet check karke dobara try karo."
                )
            }
        }
    }

    suspend fun verifySubscription(
        paymentId: String,
        subscriptionId: String,
        signature: String
    ): VerifySubscriptionResult {
        val baseUrl = getValidatedBaseUrl()
            ?: return VerifySubscriptionResult.Failed(getConfigMissingReason())
        val idToken = fetchFirebaseIdToken()
            ?: return VerifySubscriptionResult.Failed("Login session expire ho gayi. Dobara sign in karo.")

        return withContext(Dispatchers.IO) {
            try {
                val payload = JSONObject().apply {
                    put("razorpay_payment_id", paymentId)
                    put("razorpay_subscription_id", subscriptionId)
                    put("razorpay_signature", signature)
                }
                val response = postJson(
                    urlString = "$baseUrl/subscriptions/verify",
                    idToken = idToken,
                    body = payload
                )
                if (!response.isOk) {
                    val serverMsg = parseErrorMessage(response.body)
                    return@withContext VerifySubscriptionResult.Failed(
                        serverMsg ?: "Payment verify nahi ho paya. Agar paisa kata ho to support ko email karo."
                    )
                }
                VerifySubscriptionResult.Verified("CHETI AI Pro successfully activate ho gaya!")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.e(TAG, "Verify subscription request failed", e)
                VerifySubscriptionResult.Failed(
                    "Verification mein network error aaya. Thodi der baad 'Refresh Plan' dabao."
                )
            }
        }
    }

    private suspend fun fetchFirebaseIdToken(): String? {
        return try {
            val user = auth.currentUser ?: return null
            user.getIdToken(false).await().token?.takeIf { it.isNotBlank() }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get Firebase ID token", e)
            null
        }
    }

    private fun getValidatedRazorpayKeyId(): String? {
        val raw = BuildConfig.RAZORPAY_KEY_ID.trim()
        if (raw.isBlank() || raw.contains("NOT_SET", ignoreCase = true)) return null
        if (!raw.startsWith("rzp_")) return null
        return raw
    }

    private fun getValidatedBaseUrl(): String? {
        val raw = BuildConfig.SUBSCRIPTION_API_BASE_URL.trim().trimEnd('/')
        if (raw.isBlank() || raw.contains("NOT_SET", ignoreCase = true)) return null
        return try {
            val uri = URI(raw)
            if (uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) {
                raw
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private data class HttpResponse(val code: Int, val body: String) {
        val isOk: Boolean get() = code in 200..299
    }

    private fun postJson(urlString: String, idToken: String, body: JSONObject): HttpResponse {
        val connection = (URI(urlString).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $idToken")
        }
        return try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
                writer.flush()
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }.orEmpty()
            HttpResponse(code, text)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseErrorMessage(raw: String): String? {
        if (raw.isBlank()) return null
        return try {
            JSONObject(raw).optString("message").takeIf { it.isNotBlank() }
                ?: JSONObject(raw).optString("error").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun DocumentSnapshot.toSubscriptionState(): SubscriptionState {
        if (!exists()) return SubscriptionState()
        val doc = toObject(
            FirestoreSubscriptionDoc::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ) ?: return SubscriptionState()
        val plan = SubscriptionPlan.fromKey(doc.plan)
        val status = SubscriptionStatus.fromKey(doc.status)
        val cycle = doc.billingCycle.takeIf { it.isNotBlank() }?.let { BillingCycle.fromKey(it) }
        return SubscriptionState(
            plan = plan,
            billingCycle = cycle,
            status = status,
            razorpaySubscriptionId = doc.razorpaySubscriptionId,
            currentPeriodEndMillis = doc.currentPeriodEndMillis,
            isSyncing = false
        )
    }

    companion object {
        private const val TAG = "SubscriptionRepo"
    }
}
