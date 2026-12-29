package com.developer.yunay.moneyrewise.util

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.PersistableBundle

/**
 * Handles the notification's "Copy code" button: puts the code on the clipboard and leaves the
 * notification in place. Android shows its own "Copied" confirmation.
 */
class CopyOtpReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val code = intent.getStringExtra(EXTRA_CODE) ?: return
        val clip = ClipData.newPlainText("MoneyRewise code", code).apply {
            // Marks it as sensitive so the clipboard preview hides it.
            description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
        }
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
    }

    companion object {
        const val EXTRA_CODE = "code"
    }
}
