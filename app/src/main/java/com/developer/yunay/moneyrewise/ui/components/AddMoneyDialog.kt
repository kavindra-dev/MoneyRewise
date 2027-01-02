package com.developer.yunay.moneyrewise.ui.components

import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.SurfaceWhite
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.util.parseAmount
import com.developer.yunay.moneyrewise.util.toRupees

/** Used by a goal card (Goals) and a goal's detail screen. */
/** Asks how much to add to the goal; any amount, any time. */
@Composable
fun AddMoneyDialog(
    goalName: String,
    remaining: Long,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
    /** Filled in when the goal planner suggests an amount. */
    initialAmount: Long = 0,
) {
    var amount by rememberSaveable { mutableStateOf(if (initialAmount > 0) initialAmount.toString() else "") }
    val value = amount.parseAmount()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        title = { Text(stringResource(R.string.add_money_title, goalName), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            Column {
                LabeledTextField(
                    label = stringResource(R.string.field_amount),
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit).take(10) },
                    placeholder = stringResource(R.string.amount_placeholder),
                    keyboardType = KeyboardType.Number,
                    prefix = "₹",
                    groupDigits = true,
                    style = FieldStyle.Compact,
                )
                if (remaining > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.add_money_remaining, remaining.toRupees()), fontSize = 13.sp, color = TextSecondary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value) }, enabled = value > 0 && !isBusy) {
                Text(stringResource(if (isBusy) R.string.action_adding else R.string.action_add), fontWeight = FontWeight.Bold, color = if (value > 0 && !isBusy) PrimaryNavy else TextSecondary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text(stringResource(R.string.action_cancel), color = TextSecondary) }
        },
    )
}
