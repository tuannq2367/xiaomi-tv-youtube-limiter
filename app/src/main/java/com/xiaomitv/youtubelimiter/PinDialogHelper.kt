package com.xiaomitv.youtubelimiter

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.widget.Button
import android.widget.TextView
import android.widget.Toast

/**
 * D-pad friendly 4-digit PIN dialog for Xiaomi TV remote control.
 */
object PinDialogHelper {

    fun showVerifyPinDialog(
        context: Context,
        title: String = context.getString(R.string.pin_dialog_title),
        onSuccess: () -> Unit
    ) {
        val prefs = PrefsManager(context)
        showPinDialogInternal(context, title) { enteredPin ->
            if (prefs.verifyPin(enteredPin)) {
                onSuccess()
                true
            } else {
                Toast.makeText(context, R.string.pin_wrong, Toast.LENGTH_SHORT).show()
                false
            }
        }
    }

    fun showSetNewPinDialog(
        context: Context,
        onPinSaved: (String) -> Unit
    ) {
        showPinDialogInternal(context, context.getString(R.string.pin_new_title)) { enteredPin ->
            val prefs = PrefsManager(context)
            prefs.setParentPin(enteredPin)
            Toast.makeText(context, R.string.pin_saved, Toast.LENGTH_SHORT).show()
            onPinSaved(enteredPin)
            true
        }
    }

    private fun showPinDialogInternal(
        context: Context,
        title: String,
        onFourDigitsEntered: (String) -> Boolean
    ) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_pin, null)
        val tvTitle = view.findViewById<TextView>(R.id.tvPinTitle)
        val tvDots = view.findViewById<TextView>(R.id.tvPinDots)
        tvTitle.text = title

        val buffer = StringBuilder()

        val dialog = AlertDialog.Builder(context, R.style.Theme_XiaomiTV_Dialog)
            .setView(view)
            .setCancelable(true)
            .create()

        fun refreshDots() {
            val filled = "● ".repeat(buffer.length)
            val empty = "○ ".repeat(4 - buffer.length)
            tvDots.text = (filled + empty).trim()
        }

        val digitIds = listOf(
            R.id.btnPin0 to "0",
            R.id.btnPin1 to "1",
            R.id.btnPin2 to "2",
            R.id.btnPin3 to "3",
            R.id.btnPin4 to "4",
            R.id.btnPin5 to "5",
            R.id.btnPin6 to "6",
            R.id.btnPin7 to "7",
            R.id.btnPin8 to "8",
            R.id.btnPin9 to "9"
        )

        for ((id, digit) in digitIds) {
            view.findViewById<Button>(id).setOnClickListener {
                if (buffer.length < 4) {
                    buffer.append(digit)
                    refreshDots()
                    if (buffer.length == 4) {
                        val ok = onFourDigitsEntered(buffer.toString())
                        if (ok) {
                            dialog.dismiss()
                        } else {
                            buffer.clear()
                            refreshDots()
                        }
                    }
                }
            }
        }

        view.findViewById<Button>(R.id.btnPinBackspace).setOnClickListener {
            if (buffer.isNotEmpty()) {
                buffer.deleteCharAt(buffer.length - 1)
                refreshDots()
            }
        }

        view.findViewById<Button>(R.id.btnPinCancel).setOnClickListener {
            dialog.dismiss()
        }

        refreshDots()
        dialog.show()
        view.findViewById<Button>(R.id.btnPin1).requestFocus()
    }
}
