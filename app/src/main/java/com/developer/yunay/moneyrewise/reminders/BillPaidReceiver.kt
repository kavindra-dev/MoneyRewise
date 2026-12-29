package com.developer.yunay.moneyrewise.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** "Mark as paid" on a bill reminder: tells the server, then removes the reminder. */
class BillPaidReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_BILL_ID, 0L).takeIf { it > 0 } ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val ok = runCatching { FinanceRepository.payBill(id) }.isSuccess
            withContext(Dispatchers.Main) {
                if (ok) NotificationManagerCompat.from(context).cancel(Reminders.billNotificationId(id))
                Toast.makeText(context, context.getString(if (ok) R.string.bill_paid_done else R.string.error_generic), Toast.LENGTH_SHORT).show()
            }
            pending.finish()
        }
    }

    companion object {
        const val EXTRA_BILL_ID = "bill_id"
    }
}
