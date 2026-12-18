package com.example.data.util

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import java.util.Calendar

data class DeviceStatusSnapshot(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val isOnline: Boolean,
    val networkLabel: String,
    val flashlightAvailable: Boolean,
    val flashlightOn: Boolean
)

/**
 * Real Android Phone Assistant built strictly on official Android APIs & Intents.
 * Never bypasses security or sends messages/calls without explicit user confirmation.
 */
class PhoneAssistantHelper(private val context: Context) {

    private var torchEnabled: Boolean = false

    fun getDeviceStatus(): DeviceStatusSnapshot {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNet = cm?.activeNetwork
        val caps = activeNet?.let { cm.getNetworkCapabilities(it) }
        val online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val netLabel = when {
            !online -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data Connected"
            else -> "Online"
        }

        val flashAvailable = findFlashCameraId() != null
        return DeviceStatusSnapshot(
            batteryPercent = pct,
            isCharging = charging,
            isOnline = online,
            networkLabel = netLabel,
            flashlightAvailable = flashAvailable,
            flashlightOn = torchEnabled
        )
    }

    fun toggleFlashlight(targetState: Boolean? = null): Result<Boolean> {
        return runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: error("Camera service available nahi hai.")
            val camId = findFlashCameraId() ?: error("Is device par flashlight available nahi hai.")
            val next = targetState ?: !torchEnabled
            cm.setTorchMode(camId, next)
            torchEnabled = next
            next
        }
    }

    private fun findFlashCameraId(): String? {
        return runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
            cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            }
        }.getOrNull()
    }

    fun openInstalledApp(packageName: String, appLabel: String): Result<String> {
        return runCatching {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: error("$appLabel is phone mein installed nahi mila.")
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            "$appLabel khol diya!"
        }
    }

    fun setAlarm(hour: Int, minute: Int, label: String): Result<String> {
        return runCatching {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "CHETI Reminder" })
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Alarm screen khol di ($hour:${minute.toString().padStart(2, '0')})"
        }
    }

    fun createCalendarEvent(title: String, description: String = "", hoursFromNow: Int = 1): Result<String> {
        return runCatching {
            val start = Calendar.getInstance().apply { add(Calendar.HOUR_OF_DAY, hoursFromNow) }
            val end = (start.clone() as Calendar).apply { add(Calendar.HOUR_OF_DAY, 1) }
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, title.ifBlank { "CHETI Task" })
                putExtra(CalendarContract.Events.DESCRIPTION, description)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start.timeInMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end.timeInMillis)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Calendar reminder confirm karne ke liye khol diya!"
        }
    }

    fun openSettingsPage(action: String, label: String): Result<String> {
        return runCatching {
            val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
            "$label khol diya!"
        }
    }

    fun shareText(text: String, title: String = "Share from CHETI AI"): Result<Unit> {
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun openHttpsLink(url: String): Result<Unit> {
        return runCatching {
            val clean = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    companion object {
        val QUICK_APPS = listOf(
            "YouTube" to "com.google.android.youtube",
            "Chrome" to "com.android.chrome",
            "WhatsApp" to "com.whatsapp",
            "Maps" to "com.google.android.apps.maps",
            "Spotify" to "com.spotify.music",
            "Gmail" to "com.google.android.gm"
        )

        val SETTINGS_SHORTCUTS = listOf(
            "Wi-Fi" to Settings.ACTION_WIFI_SETTINGS,
            "Bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS,
            "Sound" to Settings.ACTION_SOUND_SETTINGS,
            "TTS Voice" to "com.android.settings.TTS_SETTINGS",
            "Battery" to Intent.ACTION_POWER_USAGE_SUMMARY,
            "All Settings" to Settings.ACTION_SETTINGS
        )
    }
}
