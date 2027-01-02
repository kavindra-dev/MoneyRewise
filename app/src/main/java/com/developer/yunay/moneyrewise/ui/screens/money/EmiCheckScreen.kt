package com.developer.yunay.moneyrewise.ui.screens.money

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.money.MoneyEngine
import com.developer.yunay.moneyrewise.ui.components.AmountRow
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.DonutSlice
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.LabeledTextField
import com.developer.yunay.moneyrewise.ui.components.LegendRow
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.components.StackedBar
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import com.developer.yunay.moneyrewise.ui.theme.DangerRed
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.SuccessGreen
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.ui.theme.WarningAmber
import com.developer.yunay.moneyrewise.util.parseAmount
import com.developer.yunay.moneyrewise.util.toRupees

/** What-if ▸ "Can I take a loan?": the EMI, the interest, and what the EMI leaves of each month's income. */
@Composable
fun EmiCheckScreen(onBack: () -> Unit, viewModel: MoneyViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    var amount by rememberSaveable { mutableStateOf("") }
    var rate by rememberSaveable { mutableStateOf("") }
    var years by rememberSaveable { mutableStateOf("") }

    FormScreenLayout(spacing = 14.dp) {
        ScreenHeader(title = stringResource(R.string.emi_title), subtitle = stringResource(R.string.emi_subtitle), onBack = onBack)
        LabeledTextField(label = stringResource(R.string.emi_amount), value = amount, keyboardType = KeyboardType.Number, prefix = "₹", groupDigits = true,
            placeholder = "0", onValueChange = { amount = it.filter(Char::isDigit).take(10) })
        LabeledTextField(label = stringResource(R.string.loan_rate), value = rate, keyboardType = KeyboardType.Decimal, placeholder = "10.5",
            onValueChange = { v -> rate = v.filter { it.isDigit() || it == '.' }.take(5) })
        LabeledTextField(label = stringResource(R.string.emi_years), value = years, keyboardType = KeyboardType.Number, placeholder = "5",
            onValueChange = { years = it.filter(Char::isDigit).take(2) })

        val principal = amount.parseAmount()
        val r = rate.toDoubleOrNull()?.takeIf { it in 0.0..60.0 }
        val months = (years.toIntOrNull() ?: 0) * 12
        if (principal <= 0 || r == null || months <= 0) {
            Text(stringResource(R.string.emi_fill), fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary)
            return@FormScreenLayout
        }
        val result = MoneyEngine.emi(principal, r, months)
        AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
            Text(stringResource(R.string.emi_monthly), fontSize = 14.sp, color = TextSecondary)
            Text(result.emi.toRupees(), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = AccentOrange)
            Spacer(Modifier.height(12.dp))
            StackedBar(listOf(DonutSlice(principal.toFloat(), PrimaryNavy), DonutSlice(result.totalInterest.toFloat(), WarningAmber)))
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LegendRow(stringResource(R.string.emi_principal), principal.toRupees(), PrimaryNavy)
                LegendRow(stringResource(R.string.emi_interest), result.totalInterest.toRupees(), WarningAmber)
                LegendRow(stringResource(R.string.emi_total), result.totalPaid.toRupees(), TextPrimary, bold = true)
            }
        }
        val o = state.overview ?: return@FormScreenLayout
        val income = o.circle.income
        val left = o.circle.unassigned - result.emi
        val existingEmi = state.money?.loans?.sumOf { it.emi } ?: 0
        val emiShare = if (income > 0) ((existingEmi + result.emi) * 100 / income) else 100
        AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
            Text(stringResource(R.string.emi_effect_title), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AmountRow(stringResource(R.string.emi_unassigned_now), o.circle.unassigned.toRupees())
                AmountRow(stringResource(R.string.emi_new_emi), "−" + result.emi.toRupees())
                AmountRow(stringResource(R.string.emi_left), left.toRupees(), bold = true, color = if (left < 0) DangerRed else SuccessGreen)
                AmountRow(stringResource(R.string.emi_share), "$emiShare%", color = if (emiShare > 40) DangerRed else if (emiShare > 30) WarningAmber else SuccessGreen)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(
                    when {
                        left < 0 -> R.string.emi_verdict_no
                        emiShare > 40 -> R.string.emi_verdict_heavy
                        emiShare > 30 || left < result.emi -> R.string.emi_verdict_tight
                        else -> R.string.emi_verdict_ok
                    }
                ),
                fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold,
                color = if (left < 0 || emiShare > 40) DangerRed else TextPrimary,
            )
        }
        Text(stringResource(R.string.emi_note), fontSize = 12.sp, lineHeight = 17.sp, color = TextSecondary)
    }
}
