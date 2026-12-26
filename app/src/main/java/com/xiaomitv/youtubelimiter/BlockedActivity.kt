package com.xiaomitv.youtubelimiter

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.xiaomitv.youtubelimiter.databinding.ActivityBlockedBinding

/**
 * Full-screen TV lock screen shown when YouTube's daily limit is reached.
 * Adults can still launch FPT Play directly, return to TV Home, or enter the
 * Parent PIN to grant extra time.
 */
class BlockedActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBlockedBinding
    private lateinit var prefs: PrefsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBlockedBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = PrefsManager(this)

        // Prevent children from pressing Back on the TV remote to return to YouTube
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                AppLauncherHelper.goHome(this@BlockedActivity)
            }
        })

        binding.tvBlockedDetail.text = getString(
            R.string.blocked_detail_format,
            prefs.getDailyLimitMinutes()
        )

        binding.btnBlockedFptPlay.setOnClickListener {
            if (AppLauncherHelper.launchFptPlay(this)) {
                finish()
            } else {
                Toast.makeText(this, R.string.fpt_play_not_found, Toast.LENGTH_LONG).show()
            }
        }

        binding.btnBlockedHome.setOnClickListener {
            AppLauncherHelper.goHome(this)
            finish()
        }

        binding.btnBlockedParentUnlock.setOnClickListener {
            PinDialogHelper.showVerifyPinDialog(this) {
                showParentUnlockOptions()
            }
        }

        binding.btnBlockedFptPlay.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        if (!prefs.isTimeExceeded()) {
            finish()
        }
    }

    private fun showParentUnlockOptions() {
        val options = arrayOf(
            getString(R.string.unlock_option_plus_30),
            getString(R.string.unlock_option_plus_60),
            getString(R.string.unlock_option_today),
            getString(R.string.unlock_option_settings)
        )

        AlertDialog.Builder(this, R.style.Theme_XiaomiTV_Dialog)
            .setTitle(R.string.unlock_options_title)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        prefs.addBonusMinutesToday(30)
                        Toast.makeText(this, R.string.bonus_30_added, Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    1 -> {
                        prefs.addBonusMinutesToday(60)
                        Toast.makeText(this, R.string.bonus_60_added, Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    2 -> {
                        prefs.setUnlockedForToday(true)
                        Toast.makeText(this, R.string.unlocked_today_toast, Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    3 -> {
                        startActivity(Intent(this, SettingsActivity::class.java))
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
