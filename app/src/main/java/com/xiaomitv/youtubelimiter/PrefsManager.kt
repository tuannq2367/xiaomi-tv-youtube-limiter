package com.xiaomitv.youtubelimiter

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate

/**
 * Manages daily YouTube usage tracking, parent PIN, and limit configuration.
 * All usage counters automatically roll over when the calendar date changes.
 */
class PrefsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "youtube_limiter_prefs"

        private const val KEY_DAILY_LIMIT_MINUTES = "daily_limit_minutes"
        private const val KEY_PARENT_PIN = "parent_pin"
        private const val KEY_USAGE_DATE = "usage_date"
        private const val KEY_USED_SECONDS = "used_seconds"
        private const val KEY_BONUS_MINUTES = "bonus_minutes"
        private const val KEY_UNLOCKED_DATE = "unlocked_date"
        private const val KEY_MONITOR_SMARTTUBE = "monitor_smarttube"
        private const val KEY_LAST_WARNING_MINUTE = "last_warning_minute"

        const val DEFAULT_DAILY_LIMIT_MINUTES = 120 // 2 hours per day
        const val DEFAULT_PIN = "0000"

        val YOUTUBE_PACKAGES = setOf(
            "com.google.android.youtube.tv",
            "com.google.android.youtube.tvkids",
            "com.google.android.youtube"
        )

        val SMARTTUBE_PACKAGES = setOf(
            "com.liskovsoft.smarttubetv.beta",
            "com.liskovsoft.smarttubetv",
            "org.smarttube.beta"
        )
    }

    private fun todayString(): String = LocalDate.now().toString()

    private fun ensureCurrentDate() {
        val today = todayString()
        val savedDate = prefs.getString(KEY_USAGE_DATE, null)
        if (savedDate != today) {
            prefs.edit()
                .putString(KEY_USAGE_DATE, today)
                .putInt(KEY_USED_SECONDS, 0)
                .putInt(KEY_BONUS_MINUTES, 0)
                .putInt(KEY_LAST_WARNING_MINUTE, -1)
                .apply()
        }
    }

    fun getDailyLimitMinutes(): Int {
        return prefs.getInt(KEY_DAILY_LIMIT_MINUTES, DEFAULT_DAILY_LIMIT_MINUTES)
    }

    fun setDailyLimitMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(15, 600)
        prefs.edit().putInt(KEY_DAILY_LIMIT_MINUTES, clamped).apply()
    }

    fun getParentPin(): String {
        return prefs.getString(KEY_PARENT_PIN, DEFAULT_PIN) ?: DEFAULT_PIN
    }

    fun setParentPin(pin: String) {
        if (pin.length == 4 && pin.all { it.isDigit() }) {
            prefs.edit().putString(KEY_PARENT_PIN, pin).apply()
        }
    }

    fun verifyPin(input: String): Boolean = input == getParentPin()

    fun getUsedSecondsToday(): Int {
        ensureCurrentDate()
        return prefs.getInt(KEY_USED_SECONDS, 0)
    }

    fun addUsedSeconds(seconds: Int) {
        if (seconds <= 0) return
        ensureCurrentDate()
        val current = prefs.getInt(KEY_USED_SECONDS, 0)
        prefs.edit().putInt(KEY_USED_SECONDS, current + seconds).apply()
    }

    fun resetTodayUsage() {
        val today = todayString()
        prefs.edit()
            .putString(KEY_USAGE_DATE, today)
            .putInt(KEY_USED_SECONDS, 0)
            .putInt(KEY_BONUS_MINUTES, 0)
            .putInt(KEY_LAST_WARNING_MINUTE, -1)
            .remove(KEY_UNLOCKED_DATE)
            .apply()
    }

    fun getBonusMinutesToday(): Int {
        ensureCurrentDate()
        return prefs.getInt(KEY_BONUS_MINUTES, 0)
    }

    fun addBonusMinutesToday(minutes: Int) {
        ensureCurrentDate()
        val current = prefs.getInt(KEY_BONUS_MINUTES, 0)
        prefs.edit()
            .putInt(KEY_BONUS_MINUTES, current + minutes)
            .putInt(KEY_LAST_WARNING_MINUTE, -1)
            .apply()
    }

    fun getTotalAllowedSecondsToday(): Int {
        return (getDailyLimitMinutes() + getBonusMinutesToday()) * 60
    }

    fun getRemainingSecondsToday(): Int {
        val remaining = getTotalAllowedSecondsToday() - getUsedSecondsToday()
        return remaining.coerceAtLeast(0)
    }

    fun isUnlockedForToday(): Boolean {
        return prefs.getString(KEY_UNLOCKED_DATE, null) == todayString()
    }

    fun setUnlockedForToday(unlocked: Boolean) {
        prefs.edit().apply {
            if (unlocked) {
                putString(KEY_UNLOCKED_DATE, todayString())
            } else {
                remove(KEY_UNLOCKED_DATE)
            }
        }.apply()
    }

    fun isTimeExceeded(): Boolean {
        if (isUnlockedForToday()) return false
        return getUsedSecondsToday() >= getTotalAllowedSecondsToday()
    }

    fun isMonitorSmartTube(): Boolean {
        return prefs.getBoolean(KEY_MONITOR_SMARTTUBE, true)
    }

    fun setMonitorSmartTube(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MONITOR_SMARTTUBE, enabled).apply()
    }

    fun isMonitoredPackage(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        if (packageName in YOUTUBE_PACKAGES) return true
        if (isMonitorSmartTube() && packageName in SMARTTUBE_PACKAGES) return true
        return false
    }

    fun getLastWarningMinute(): Int {
        ensureCurrentDate()
        return prefs.getInt(KEY_LAST_WARNING_MINUTE, -1)
    }

    fun setLastWarningMinute(minute: Int) {
        ensureCurrentDate()
        prefs.edit().putInt(KEY_LAST_WARNING_MINUTE, minute).apply()
    }
}
