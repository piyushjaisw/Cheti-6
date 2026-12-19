package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.SettingsStore
import com.example.data.model.AppSettings
import com.example.data.remote.configureAppCheck
import com.example.ui.ChetiChatScreen
import com.example.ui.ChetiViewModel
import com.example.ui.components.AuthScreen
import com.example.ui.theme.ChetiAiTheme
import com.example.data.util.RazorpayPaymentBridge
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE setContent, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val appContext = context.applicationContext
            val localThemeStore = remember(appContext) { SettingsStore(appContext) }
            val cachedSettings by localThemeStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )

            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            if (currentUser == null) {
                ChetiAiTheme(
                    darkTheme = cachedSettings.darkTheme,
                    accentTheme = cachedSettings.accentTheme,
                    messageFontSizeSp = cachedSettings.messageFontSizeSp
                ) {
                    AuthScreen(
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                        }
                    )
                }
            } else {
                val user = currentUser!!
                val uid = user.uid
                val firestoreDb = remember(appContext) {
                    FirebaseFirestore.getInstance(
                        appContext.getString(R.string.firestore_database_id)
                    )
                }
                key(uid) {
                    val chatViewModel: ChetiViewModel = viewModel(
                        key = uid,
                        factory = viewModelFactory {
                            addInitializer(ChetiViewModel::class) {
                                ChetiViewModel(
                                    appContext = appContext,
                                    uid = uid,
                                    db = firestoreDb,
                                    initialDisplayName = user.displayName ?: "Dost",
                                    userEmail = user.email,
                                    userPhotoUrl = user.photoUrl?.toString()
                                )
                            }
                        }
                    )
                    val settings by chatViewModel.settings.collectAsStateWithLifecycle()
                    ChetiAiTheme(
                        darkTheme = settings.darkTheme,
                        accentTheme = settings.accentTheme,
                        messageFontSizeSp = settings.messageFontSizeSp
                    ) {
                        ChetiChatScreen(viewModel = chatViewModel)
                    }
                }
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        RazorpayPaymentBridge.dispatchSuccess(razorpayPaymentId, paymentData)
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        RazorpayPaymentBridge.dispatchError(code, response)
    }
}
