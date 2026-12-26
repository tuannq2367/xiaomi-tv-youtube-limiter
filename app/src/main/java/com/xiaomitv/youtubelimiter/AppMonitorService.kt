package com.xiaomitv.youtubelimiter

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.widget.Toast
import androidx.core.app.NotificationCompat

/**
 * Foreground service that monitors foreground app usage on Xiaomi TV.
 * - Counts time ONLY when a monitored YouTube app is in the foreground and screen is on.
 * - Never counts or blocks FPT Play or any other non-YouTube app.
 * - Launches BlockedActivity as soon as the daily limit is reached.
 */
class AppMonitorService : Service() {

    private lateinit var prefs: PrefsManager
    private val handler = Handler(Looper.getMainLooper())
    private var lastForegroundPackage: String? = null
    private var lastTickTimeMs: Long = 0L

    companion object {
        private const val CHANNEL_ID = "youtube_limiter_channel"
        private const val NOTIFICATION_ID = 1001
        private const val POLL_INTERVAL_MS = 2000L

        @Volatile
        var currentAccessibilityPackage: String? = null

        fun start(context: Context) {
            val intent = Intent(context, AppMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private val monitorRunnable = object : Runnable {
        override fun run() {
            try {
                checkForegroundUsage()
            } catch (_: Exception) {
                // Keep service resilient on all TV firmwares
            } finally {
                handler.postDelayed(this, POLL_INTERVAL_MS)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = PrefsManager(this)
        createNotificationChannel()
        startForegroundWithType()
        lastTickTimeMs = System.currentTimeMillis()
        handler.post(monitorRunnable)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(monitorRunnable)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundWithType() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remainingText = if (prefs.isUnlockedForToday()) {
            getString(R.string.status_unlocked_today)
        } else {
            getString(
                R.string.notification_remaining_format,
                AppLauncherHelper.formatDuration(prefs.getRemainingSecondsToday())
            )
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(remainingText)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun checkForegroundUsage() {
        val now = System.currentTimeMillis()
        val elapsedSeconds = ((now - lastTickTimeMs) / 1000L).toInt().coerceIn(0, 10)
        lastTickTimeMs = now

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!powerManager.isInteractive) {
            return
        }

        val foregroundPkg = detectForegroundPackage()
        if (prefs.isMonitoredPackage(foregroundPkg)) {
            if (prefs.isTimeExceeded()) {
                launchBlockedScreen()
                return
            }

            if (elapsedSeconds > 0) {
                prefs.addUsedSeconds(elapsedSeconds)
            }

            val remainingSeconds = prefs.getRemainingSecondsToday()
            if (prefs.isTimeExceeded()) {
                launchBlockedScreen()
            } else {
                maybeShowRemainingWarning(remainingSeconds)
            }
        }
    }

    private fun detectForegroundPackage(): String? {
        if (AppLauncherHelper.hasUsageStatsPermission(this)) {
            val usageStatsManager =
                getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val end = System.currentTimeMillis()
            val begin = end - 10_000L
            val events = usageStatsManager.queryEvents(begin, end)
            val event = UsageEvents.Event()
            var latestPkg: String? = null
            var latestTime = 0L

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED &&
                    event.timeStamp >= latestTime
                ) {
                    latestTime = event.timeStamp
                    latestPkg = event.packageName
                }
            }
            if (latestPkg != null) {
                lastForegroundPackage = latestPkg
            }
        } else if (currentAccessibilityPackage != null) {
            lastForegroundPackage = currentAccessibilityPackage
        }
        return lastForegroundPackage
    }

    private fun maybeShowRemainingWarning(remainingSeconds: Int) {
        if (prefs.isUnlockedForToday()) return
        val remainingMinutes = remainingSeconds / 60
        val lastWarned = prefs.getLastWarningMinute()

        if (remainingSeconds in 240..300 && lastWarned != 5) {
            prefs.setLastWarningMinute(5)
            Toast.makeText(
                this,
                getString(R.string.warning_5_minutes),
                Toast.LENGTH_LONG
            ).show()
        } else if (remainingSeconds in 1..60 && lastWarned != 1) {
            prefs.setLastWarningMinute(1)
            Toast.makeText(
                this,
                getString(R.string.warning_1_minute),
                Toast.LENGTH_LONG
            ).show()
        } else if (remainingMinutes > 5 && lastWarned != -1) {
            prefs.setLastWarningMinute(-1)
        }
    }

    private fun launchBlockedScreen() {
        val intent = Intent(this, BlockedActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        startActivity(intent)
    }
}
