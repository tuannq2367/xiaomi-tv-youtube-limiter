package com.xiaomitv.youtubelimiter

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.text.TextUtils

/**
 * Utility methods for permission checks, formatting time, and launching FPT Play or TV Home.
 */
object AppLauncherHelper {

    private val FPT_PLAY_PACKAGES = listOf(
        "vn.fpt.play",
        "com.fptplay.tv",
        "com.fpt.fptplay",
        "vn.com.fpt.play",
        "com.fptplay.activity"
    )

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasOverlayPermission(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expectedComponent = "${context.packageName}/${YouTubeAccessibilityService::class.java.name}"
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expectedComponent, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    fun formatDuration(totalSeconds: Int): String {
        val clamped = totalSeconds.coerceAtLeast(0)
        val hours = clamped / 3600
        val minutes = (clamped % 3600) / 60
        val seconds = clamped % 60
        return String.format("%02d:%02d:%02d", hours, minutes, seconds)
    }

    /**
     * Finds and launches FPT Play on Xiaomi TV (checks both Leanback TV and standard launchers).
     * Returns true if FPT Play was found and launched.
     */
    fun launchFptPlay(context: Context): Boolean {
        val pm = context.packageManager
        for (pkg in FPT_PLAY_PACKAGES) {
            val leanbackIntent = pm.getLeanbackLaunchIntentForPackage(pkg)
            if (leanbackIntent != null) {
                leanbackIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(leanbackIntent)
                return true
            }
            val normalIntent = pm.getLaunchIntentForPackage(pkg)
            if (normalIntent != null) {
                normalIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(normalIntent)
                return true
            }
        }

        // Fallback: search installed packages containing "fpt"
        val installed = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        for (appInfo in installed) {
            if (appInfo.packageName.contains("fpt", ignoreCase = true) &&
                appInfo.packageName.contains("play", ignoreCase = true)
            ) {
                val intent = pm.getLeanbackLaunchIntentForPackage(appInfo.packageName)
                    ?: pm.getLaunchIntentForPackage(appInfo.packageName)
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    return true
                }
            }
        }
        return false
    }

    fun goHome(context: Context) {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(homeIntent)
    }
}
