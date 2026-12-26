package com.xiaomitv.youtubelimiter

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.xiaomitv.youtubelimiter.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: PrefsManager
    private val uiHandler = Handler(Looper.getMainLooper())

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Best-effort */ }

    private val refreshRunnable = object : Runnable {
        override fun run() {
            updateDashboard()
            uiHandler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = PrefsManager(this)
        AppMonitorService.start(this)
        requestNotificationPermissionIfNeeded()

        setupButtons()
        binding.btnParentSettings.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        updateDashboard()
        uiHandler.post(refreshRunnable)
    }

    override fun onPause() {
        uiHandler.removeCallbacks(refreshRunnable)
        super.onPause()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun setupButtons() {
        binding.btnParentSettings.setOnClickListener {
            PinDialogHelper.showVerifyPinDialog(this) {
                startActivity(Intent(this, SettingsActivity::class.java))
            }
        }

        binding.btnOpenFptPlay.setOnClickListener {
            if (!AppLauncherHelper.launchFptPlay(this)) {
                Toast.makeText(this, R.string.fpt_play_not_found, Toast.LENGTH_LONG).show()
            }
        }

        binding.btnGrantUsage.setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            } catch (_: Exception) {
                Toast.makeText(this, R.string.permission_adb_hint, Toast.LENGTH_LONG).show()
            }
        }

        binding.btnGrantOverlay.setOnClickListener {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(this, R.string.permission_adb_hint, Toast.LENGTH_LONG).show()
            }
        }

        binding.btnGrantAccessibility.setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            } catch (_: Exception) {
                Toast.makeText(this, R.string.permission_adb_hint, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun updateDashboard() {
        val used = prefs.getUsedSecondsToday()
        val total = prefs.getTotalAllowedSecondsToday()
        val remaining = prefs.getRemainingSecondsToday()

        binding.tvUsageSummary.text = getString(
            R.string.usage_summary_format,
            AppLauncherHelper.formatDuration(used),
            AppLauncherHelper.formatDuration(total)
        )

        binding.tvRemainingTime.text = if (prefs.isUnlockedForToday()) {
            getString(R.string.status_unlocked_today)
        } else if (prefs.isTimeExceeded()) {
            getString(R.string.status_time_exceeded)
        } else {
            getString(
                R.string.remaining_format,
                AppLauncherHelper.formatDuration(remaining)
            )
        }

        val progress = if (total > 0) ((used * 100L) / total).toInt().coerceIn(0, 100) else 100
        binding.progressUsage.progress = progress

        val hasUsage = AppLauncherHelper.hasUsageStatsPermission(this)
        val hasOverlay = AppLauncherHelper.hasOverlayPermission(this)
        val hasAccess = AppLauncherHelper.isAccessibilityServiceEnabled(this)

        binding.tvUsageStatus.text = if (hasUsage) {
            getString(R.string.perm_granted)
        } else {
            getString(R.string.perm_missing)
        }
        binding.tvOverlayStatus.text = if (hasOverlay) {
            getString(R.string.perm_granted)
        } else {
            getString(R.string.perm_missing)
        }
        binding.tvAccessibilityStatus.text = if (hasAccess) {
            getString(R.string.perm_granted_optional)
        } else {
            getString(R.string.perm_missing_optional)
        }
    }
}
