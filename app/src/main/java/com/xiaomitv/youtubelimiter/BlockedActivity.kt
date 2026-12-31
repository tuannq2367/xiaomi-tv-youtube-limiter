package com.xiaomitv.youtubelimiter

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.xiaomitv.youtubelimiter.databinding.ActivityBlockedBinding
import java.util.Locale

/**
 * Full-screen TV lock screen shown when YouTube's daily limit is reached.
 * Displays the Vietnamese police officer warning, speaks the Vietnamese reminder
 * aloud via TextToSpeech, and keeps Home / Parent PIN controls compact in the
 * bottom-right corner.
 */
class BlockedActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var binding: ActivityBlockedBinding
    private lateinit var prefs: PrefsManager
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBlockedBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = PrefsManager(this)
        tts = TextToSpeech(this, this)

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

        binding.btnBlockedHome.setOnClickListener {
            AppLauncherHelper.goHome(this)
            finish()
        }

        binding.btnBlockedParentUnlock.setOnClickListener {
            PinDialogHelper.showVerifyPinDialog(this) {
                showParentUnlockOptions()
            }
        }

        binding.btnBlockedHome.requestFocus()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        speakWarning()
    }

    override fun onResume() {
        super.onResume()
        if (!prefs.isTimeExceeded()) {
            finish()
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val viLocale = Locale("vi", "VN")
            val result = tts?.setLanguage(viLocale)
            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                tts?.language = Locale.getDefault()
            }
            tts?.setSpeechRate(0.95f)
            ttsReady = true
            speakWarning()
        }
    }

    private fun speakWarning() {
        if (!ttsReady) return
        val message = getString(R.string.blocked_tts_message)
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "youtube_limit_warning")
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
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
