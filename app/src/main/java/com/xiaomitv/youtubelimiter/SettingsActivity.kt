package com.xiaomitv.youtubelimiter

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.xiaomitv.youtubelimiter.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var prefs: PrefsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = PrefsManager(this)
        setupListeners()
        refreshUi()
        binding.btnMinus15.requestFocus()
    }

    private fun setupListeners() {
        binding.btnMinus15.setOnClickListener {
            prefs.setDailyLimitMinutes(prefs.getDailyLimitMinutes() - 15)
            refreshUi()
        }

        binding.btnPlus15.setOnClickListener {
            prefs.setDailyLimitMinutes(prefs.getDailyLimitMinutes() + 15)
            refreshUi()
        }

        binding.btnPreset120.setOnClickListener {
            prefs.setDailyLimitMinutes(120)
            refreshUi()
        }

        binding.btnBonus30.setOnClickListener {
            prefs.addBonusMinutesToday(30)
            Toast.makeText(this, R.string.bonus_30_added, Toast.LENGTH_SHORT).show()
            refreshUi()
        }

        binding.btnResetToday.setOnClickListener {
            prefs.resetTodayUsage()
            Toast.makeText(this, R.string.reset_today_done, Toast.LENGTH_SHORT).show()
            refreshUi()
        }

        binding.switchUnlockToday.setOnCheckedChangeListener { _, isChecked ->
            prefs.setUnlockedForToday(isChecked)
            refreshUi()
        }

        binding.switchSmartTube.setOnCheckedChangeListener { _, isChecked ->
            prefs.setMonitorSmartTube(isChecked)
        }

        binding.btnChangePin.setOnClickListener {
            PinDialogHelper.showSetNewPinDialog(this) {
                refreshUi()
            }
        }

        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun refreshUi() {
        val limitMinutes = prefs.getDailyLimitMinutes()
        val hours = limitMinutes / 60
        val mins = limitMinutes % 60
        binding.tvDailyLimitValue.text = if (mins == 0) {
            getString(R.string.limit_hours_only, hours)
        } else {
            getString(R.string.limit_hours_mins, hours, mins)
        }

        binding.tvTodayStats.text = getString(
            R.string.settings_today_stats,
            AppLauncherHelper.formatDuration(prefs.getUsedSecondsToday()),
            prefs.getBonusMinutesToday()
        )

        binding.switchUnlockToday.isChecked = prefs.isUnlockedForToday()
        binding.switchSmartTube.isChecked = prefs.isMonitorSmartTube()
    }
}
