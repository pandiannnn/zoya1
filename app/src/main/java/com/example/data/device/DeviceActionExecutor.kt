package com.example.data.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import androidx.core.net.toUri
import com.example.domain.model.DeviceInfoSnapshot
import com.example.domain.model.InstalledAppItem
import java.util.Locale

/**
 * Executes permitted Android device actions strictly through public Intents and system services.
 */
class DeviceActionExecutor(private val context: Context) {

    fun openYouTube(): Result<String> = runIntent(
        intent = context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
            ?: Intent(Intent.ACTION_VIEW, "https://www.youtube.com".toUri()),
        successLabel = "Opening YouTube",
    )

    fun openBrowser(url: String = "https://www.google.com"): Result<String> = runIntent(
        intent = Intent(Intent.ACTION_VIEW, url.toUri()),
        successLabel = "Opening browser",
    )

    fun openAndroidSettings(): Result<String> = runIntent(
        intent = Intent(Settings.ACTION_SETTINGS),
        successLabel = "Opening Android Settings",
    )

    fun openWifiSettings(): Result<String> = runIntent(
        intent = Intent(Settings.ACTION_WIFI_SETTINGS),
        successLabel = "Opening Wi-Fi settings",
    )

    fun openBluetoothSettings(): Result<String> = runIntent(
        intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
        successLabel = "Opening Bluetooth settings",
    )

    fun openDisplaySettings(): Result<String> = runIntent(
        intent = Intent(Settings.ACTION_DISPLAY_SETTINGS),
        successLabel = "Opening Display settings",
    )

    fun openSoundSettings(): Result<String> = runIntent(
        intent = Intent(Settings.ACTION_SOUND_SETTINGS),
        successLabel = "Opening Sound settings",
    )

    fun setAlarm(hour: Int, minute: Int, label: String): Result<String> {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, safeHour)
            putExtra(AlarmClock.EXTRA_MINUTES, safeMinute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "ZOYA Alarm" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return runIntent(intent, String.format(Locale.US, "Setting alarm for %02d:%02d", safeHour, safeMinute))
    }

    fun launchInstalledApp(packageName: String): Result<String> {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return Result.failure(IllegalStateException("App is not available to launch."))
        return runIntent(intent, "Launching app")
    }

    fun executeActionTag(tag: String): Result<String> = when (tag) {
        "OPEN_YOUTUBE" -> openYouTube()
        "OPEN_BROWSER" -> openBrowser()
        "OPEN_SETTINGS" -> openAndroidSettings()
        "OPEN_WIFI" -> openWifiSettings()
        "OPEN_BLUETOOTH" -> openBluetoothSettings()
        "OPEN_DISPLAY" -> openDisplaySettings()
        "OPEN_SOUND" -> openSoundSettings()
        "CHECK_BATTERY" -> {
            val snap = readDeviceInfo()
            val chargingLabel = if (snap.isCharging) "charging" else "not charging"
            Result.success("Battery is at ${snap.batteryPercent}% ($chargingLabel).")
        }
        "DEVICE_INFO" -> {
            val snap = readDeviceInfo()
            Result.success("${snap.manufacturer} ${snap.model} • Android ${snap.androidVersion} (API ${snap.sdkInt})")
        }
        "SET_ALARM" -> setAlarm(7, 30, "ZOYA Alarm")
        else -> Result.failure(IllegalArgumentException("Unsupported action."))
    }

    fun readDeviceInfo(cachedAppCount: Int? = null): DeviceInfoSnapshot {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        return DeviceInfoSnapshot(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            batteryPercent = batteryPct,
            isCharging = isCharging,
            availableMemoryMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(0L),
            totalMemoryMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(0L),
            installedAppCount = cachedAppCount ?: listLaunchableApps().size,
        )
    }

    fun listLaunchableApps(): List<InstalledAppItem> {
        return try {
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val pm = context.packageManager
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }
            resolved
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
                    InstalledAppItem(appName = label, packageName = pkg)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.appName.lowercase() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun runIntent(intent: Intent, successLabel: String): Result<String> {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            Result.success(successLabel)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("No compatible app found on this device."))
        }
    }
}
