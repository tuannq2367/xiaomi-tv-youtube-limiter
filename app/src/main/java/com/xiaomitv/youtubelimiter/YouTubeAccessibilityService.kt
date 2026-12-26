package com.xiaomitv.youtubelimiter

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Optional AccessibilityService for instant YouTube detection on Xiaomi TV.
 * Helps bypass Android 10+ background activity launch restrictions and blocks
 * YouTube immediately when the daily limit is exceeded, while leaving FPT Play
 * and all other TV apps completely unaffected.
 */
class YouTubeAccessibilityService : AccessibilityService() {

    private lateinit var prefs: PrefsManager

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = PrefsManager(this)
        AppMonitorService.start(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        AppMonitorService.currentAccessibilityPackage = pkg

        if (prefs.isMonitoredPackage(pkg) && prefs.isTimeExceeded()) {
            val blockIntent = Intent(this, BlockedActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            startActivity(blockIntent)
        }
    }

    override fun onInterrupt() {
        // No-op
    }
}
