package com.xiaomitv.youtubelimiter

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Automatically starts the monitoring service when Xiaomi TV boots up.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            AppMonitorService.start(context)
        }
    }
}
