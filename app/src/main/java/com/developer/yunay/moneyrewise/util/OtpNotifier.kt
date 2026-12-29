package com.developer.yunay.moneyrewise.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.developer.yunay.moneyrewise.R

/**
 * Shows the sign-in code as a notification from the app, so the user reads it there and types it
 * into the OTP screen. Set up once in MoneyRewiseApp with [init].
 */
object OtpNotifier {
    private const val CHANNEL_ID = "sign_in_codes"
    private const val NOTIFICATION_ID = 4001
    private var appContext: Context? = null

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val channel = NotificationChannel(CHANNEL_ID, ctx.getString(R.string.otp_channel_name), NotificationManager.IMPORTANCE_HIGH).apply {
            description = ctx.getString(R.string.otp_channel_description)
        }
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** True when the app may post notifications (Android 13+ asks the user once). */
    fun canNotify(context: Context? = appContext): Boolean {
        val ctx = context ?: return false
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED &&
            NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    /**
     * Posts the sign-in code with a Copy button; it stays until the user dismisses it. Returns false when it couldn't be shown
     * (permission denied or notifications turned off), so the screen can show the code itself.
     */
    @SuppressLint("MissingPermission") // checked by canNotify()
    fun show(code: String, validMinutes: Int): Boolean {
        val ctx = appContext ?: return false
        if (!canNotify(ctx)) return false
        // Tapping it brings the app (still on the OTP screen) back to the front.
        val open = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        val detail = ctx.resources.getQuantityString(R.plurals.otp_notification_text, validMinutes, validMinutes) +
            "\n" + ctx.getString(R.string.otp_notification_security)
        // The code on its own line, large and bold, with the two detail lines under it.
        val expanded = SpannableStringBuilder(code).apply {
            setSpan(StyleSpan(Typeface.BOLD), 0, code.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(RelativeSizeSpan(1.4f), 0, code.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            append("\n").append(detail)
        }
        val copy = PendingIntent.getBroadcast(
            ctx, 0,
            Intent(ctx, CopyOtpReceiver::class.java).putExtra(CopyOtpReceiver.EXTRA_CODE, code),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_otp)
            .setContentTitle(ctx.getString(R.string.otp_notification_title))
            .setContentText(code)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expanded))
            .addAction(0, ctx.getString(R.string.otp_copy), copy)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            // Stays in the shade until the user swipes it away; tapping or copying doesn't remove it.
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .apply {
                if (open != null) setContentIntent(
                    PendingIntent.getActivity(ctx, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                )
            }
            .build()
        NotificationManagerCompat.from(ctx).notify(NOTIFICATION_ID, notification)
        return true
    }

}
