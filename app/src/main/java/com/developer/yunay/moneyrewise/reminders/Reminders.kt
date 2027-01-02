package com.developer.yunay.moneyrewise.reminders

import com.developer.yunay.moneyrewise.data.money.MoneyEngine
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import kotlinx.coroutines.flow.first

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.developer.yunay.moneyrewise.MainActivity
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.remote.ApiClient
import com.developer.yunay.moneyrewise.data.remote.BillDto
import com.developer.yunay.moneyrewise.data.repository.rupees
import com.developer.yunay.moneyrewise.util.OtpNotifier
import com.developer.yunay.moneyrewise.util.toRupees
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Bill reminders and the "monthly report is ready" note. A background check runs about every
 * 12 hours (only with internet). Each reminder is shown once, tracked in [Prefs].
 */
object Reminders {
    const val CHANNEL_BILLS = "bill_reminders"
    const val CHANNEL_REPORT = "monthly_report"
    const val CHANNEL_CASH = "cash_alerts"
    /** Intent extra on MainActivity: the route to open (see AppNavHost). */
    const val EXTRA_OPEN = "open_route"
    private const val WORK_NAME = "daily_checks"
    private const val REPORT_NOTIFICATION_ID = 5000
    private const val CASH_NOTIFICATION_ID = 5001
    private const val INCOME_NOTIFICATION_ID = 5002
    /** Warn this many days before cash would dip under the cushion. */
    private const val CASH_DAYS_BEFORE = 5
    /** Remind this many days before the due date (and on the day, and once when overdue). */
    private const val DAYS_BEFORE = 2

    fun init(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL_BILLS, context.getString(R.string.reminder_channel_bills), NotificationManager.IMPORTANCE_HIGH).apply {
            description = context.getString(R.string.reminder_channel_bills_description)
        })
        nm.createNotificationChannel(NotificationChannel(CHANNEL_REPORT, context.getString(R.string.reminder_channel_report), NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(CHANNEL_CASH, context.getString(R.string.reminder_channel_cash), NotificationManager.IMPORTANCE_HIGH).apply {
            description = context.getString(R.string.reminder_channel_cash_description)
        })
        val request = PeriodicWorkRequestBuilder<DailyCheckWorker>(12, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun billNotificationId(billId: Long): Int = 6000 + (billId % 100_000).toInt()

    /** Opens the app on [route] (Upcoming bills, the report …). */
    private fun openApp(context: Context, route: String, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context, requestCode,
            Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN, route)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /** Shows the reminders due today. Called by [DailyCheckWorker]. */
    @SuppressLint("MissingPermission") // checked by OtpNotifier.canNotify
    suspend fun check(context: Context, today: LocalDate = LocalDate.now()) {
        if (!ApiClient.isSignedIn || !OtpNotifier.canNotify(context)) return
        val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
        val nm = NotificationManagerCompat.from(context)

        val bills = runCatching { ApiClient.call { bills() }.items }.getOrDefault(emptyList())
        for (bill in bills) {
            val due = runCatching { LocalDate.parse(bill.dueDate) }.getOrNull() ?: continue
            val days = ChronoUnit.DAYS.between(today, due)
            val stage = when {
                days < 0 -> "overdue"
                days == 0L -> "today"
                days <= DAYS_BEFORE -> "soon"
                else -> continue
            }
            val key = "bill_${bill.id}_${bill.dueDate}_$stage"
            if (prefs.getBoolean(key, false)) continue
            nm.notify(billNotificationId(bill.id), billNotification(context, bill, due, days))
            prefs.edit().putBoolean(key, true).apply()
        }

        cashChecks(context, prefs, nm, today)

        // In the first days of a month: last month's report is ready (once per month).
        if (today.dayOfMonth <= 3) {
            val last = YearMonth.from(today).minusMonths(1)
            val key = "report_$last"
            if (!prefs.getBoolean(key, false)) {
                val monthName = last.atDay(1).format(DateTimeFormatter.ofPattern("LLLL", Locale.getDefault()))
                val n = NotificationCompat.Builder(context, CHANNEL_REPORT)
                    .setSmallIcon(R.drawable.ic_stat_otp)
                    .setContentTitle(context.getString(R.string.report_ready_title, monthName))
                    .setContentText(context.getString(R.string.report_ready_text))
                    .setContentIntent(openApp(context, "report?month=$last", REPORT_NOTIFICATION_ID))
                    .setAutoCancel(true)
                    .build()
                nm.notify(REPORT_NOTIFICATION_ID, n)
                prefs.edit().putBoolean(key, true).apply()
            }
        }
    }

    /** "Cash runs low on 28 Jan" (once per dip) and "Salary arrived: plan it" (once per payday). */
    @SuppressLint("MissingPermission")
    private suspend fun cashChecks(context: Context, prefs: android.content.SharedPreferences, nm: NotificationManagerCompat, today: LocalDate) {
        runCatching { FinanceRepository.refreshOverview() }.onFailure { return }
        val o = FinanceRepository.overview.first() ?: return
        val dip = o.forecast.firstBelowCushion
        if (dip != null && ChronoUnit.DAYS.between(today, dip) in 0..CASH_DAYS_BEFORE.toLong()) {
            val key = "cash_$dip"
            if (!prefs.getBoolean(key, false)) {
                val date = dip.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
                val low = o.forecast.lowest
                val text = context.getString(R.string.reminder_cash_text, low.balance.toRupees(), low.date.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())))
                val n = NotificationCompat.Builder(context, CHANNEL_CASH)
                    .setSmallIcon(R.drawable.ic_stat_otp)
                    .setContentTitle(context.getString(R.string.reminder_cash_title, date))
                    .setContentText(text)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(openApp(context, "forecast", CASH_NOTIFICATION_ID))
                    .setAutoCancel(true)
                    .build()
                nm.notify(CASH_NOTIFICATION_ID, n)
                prefs.edit().putBoolean(key, true).apply()
            }
        }
        val paid = o.incomes.filter { MoneyEngine.dayIn(YearMonth.from(today), it.dayOfMonth) == today }
        if (paid.isNotEmpty()) {
            val key = "income_$today"
            if (!prefs.getBoolean(key, false)) {
                val amount = paid.sumOf { it.amount }.toRupees()
                val free = o.circle.unassigned
                val text = if (free > 0) context.getString(R.string.reminder_income_text, free.toRupees())
                           else context.getString(R.string.reminder_income_text_tight)
                val n = NotificationCompat.Builder(context, CHANNEL_CASH)
                    .setSmallIcon(R.drawable.ic_stat_otp)
                    .setContentTitle(context.getString(R.string.reminder_income_title, amount))
                    .setContentText(text)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                    .setContentIntent(openApp(context, "goals", INCOME_NOTIFICATION_ID))
                    .setAutoCancel(true)
                    .build()
                nm.notify(INCOME_NOTIFICATION_ID, n)
                prefs.edit().putBoolean(key, true).apply()
            }
        }
    }

    private fun billNotification(context: Context, bill: BillDto, due: LocalDate, days: Long): android.app.Notification {
        val amount = bill.amount.rupees().toRupees()
        val date = due.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()))
        val title = when {
            days < 0 -> context.getString(R.string.reminder_bill_overdue_title, bill.name)
            days == 0L -> context.getString(R.string.reminder_bill_today_title, bill.name)
            else -> context.resources.getQuantityString(R.plurals.reminder_bill_soon_title, days.toInt(), bill.name, days.toInt())
        }
        val text = context.getString(R.string.reminder_bill_text, amount, date)
        val pay = PendingIntent.getBroadcast(
            context, bill.id.toInt(),
            Intent(context, BillPaidReceiver::class.java).putExtra(BillPaidReceiver.EXTRA_BILL_ID, bill.id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(context, CHANNEL_BILLS)
            .setSmallIcon(R.drawable.ic_stat_otp)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openApp(context, "upcoming_bills", bill.id.toInt()))
            .addAction(0, context.getString(R.string.bill_mark_paid), pay)
            .setAutoCancel(true)
            .build()
    }
}

/** The background check behind [Reminders]. */
class DailyCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        Reminders.check(applicationContext)
        return Result.success()
    }
}
