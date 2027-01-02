package com.developer.yunay.moneyrewise.ui.screens.money

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.money.EventKind
import com.developer.yunay.moneyrewise.data.money.Forecast
import com.developer.yunay.moneyrewise.data.money.SafeToSpend
import com.developer.yunay.moneyrewise.ui.components.AmountRow
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.ChartPoint
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import com.developer.yunay.moneyrewise.ui.components.ForecastChart
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.InlineAmountField
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.components.signedRupees
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import com.developer.yunay.moneyrewise.ui.theme.DangerContainer
import com.developer.yunay.moneyrewise.ui.theme.DangerRed
import com.developer.yunay.moneyrewise.ui.theme.InsightAction
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.SuccessGreen
import com.developer.yunay.moneyrewise.ui.theme.SurfaceWhite
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.ui.theme.WarningContainer
import com.developer.yunay.moneyrewise.util.asString
import com.developer.yunay.moneyrewise.util.parseAmount
import com.developer.yunay.moneyrewise.util.toRupees

/** "Cash forecast": safe to spend, the next 30 days as a chart, how it is worked out and what is coming up. */
@Composable
fun ForecastScreen(onBack: () -> Unit, onOpenAccounts: () -> Unit, viewModel: MoneyViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error ?: state.message?.asString(), viewModel::errorShown)
    var editCushion by remember { mutableStateOf(false) }
    val o = state.overview

    FormScreenLayout(spacing = 14.dp) {
        ScreenHeader(title = stringResource(R.string.forecast_title), subtitle = stringResource(R.string.forecast_subtitle), onBack = onBack)
        if (o == null) {
            Text(stringResource(if (state.isLoading) R.string.loading else R.string.money_load_failed), fontSize = 14.sp, color = TextSecondary)
            return@FormScreenLayout
        }
        SafeToSpendCard(o.safe)
        ForecastCard(o.forecast)
        if (o.safe.fixes.isNotEmpty()) FixesCard(o.safe)
        BreakdownCard(o.safe, onEditCushion = { editCushion = true })
        ComingUpCard(o.forecast)
        val money = state.money
        if (money != null) {
            Text(
                stringResource(
                    if (money.balanceSource == "accounts") R.string.forecast_cash_from_accounts else R.string.forecast_cash_from_plan,
                    money.balanceDay.dayMonth(),
                ),
                fontSize = 13.sp, lineHeight = 18.sp, color = TextSecondary,
            )
            TextButton(onClick = onOpenAccounts, contentPadding = PaddingValues(0.dp)) {
                Text(stringResource(R.string.forecast_update_balances), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
            }
        }
    }

    if (editCushion && o != null) {
        CushionDialog(
            current = o.safe.cushion,
            isCustom = state.money?.cushion != null,
            busy = state.isSaving,
            onDismiss = { editCushion = false },
            onSave = { viewModel.saveCushion(it) { editCushion = false } },
        )
    }
}

@Composable
fun SafeToSpendCard(safe: SafeToSpend, onClick: (() -> Unit)? = null) {
    AppCard(Modifier.fillMaxWidth(), containerColor = PrimaryNavy, borderColor = PrimaryNavy, onClick = onClick, contentPadding = PaddingValues(20.dp)) {
        Text(stringResource(R.string.safe_today), fontSize = 14.sp, color = Color(0xFFC7D2FE))
        Spacer(Modifier.height(4.dp))
        Text(safe.perDay.toRupees(), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Spacer(Modifier.height(4.dp))
        val until = safe.nextIncome?.dayMonth()
        Text(
            when {
                safe.freeToUse < 0 && until != null -> stringResource(R.string.safe_short_until, (-safe.freeToUse).toRupees(), until)
                safe.freeToUse < 0 -> stringResource(R.string.safe_short, (-safe.freeToUse).toRupees())
                until != null -> stringResource(R.string.safe_free_until, safe.freeToUse.toRupees(), until, safe.days)
                else -> stringResource(R.string.safe_free_month, safe.freeToUse.toRupees())
            },
            fontSize = 13.sp, lineHeight = 18.sp, color = if (safe.freeToUse < 0) Color(0xFFFECACA) else Color(0xFFC7D2FE),
        )
    }
}

@Composable
private fun ForecastCard(f: Forecast) {
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.forecast_next_30), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
            val low = f.lowest
            Text(
                stringResource(R.string.forecast_lowest, low.balance.toRupees(), low.date.dayMonth()),
                fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (low.balance < f.cushion) DangerRed else TextSecondary,
            )
        }
        Spacer(Modifier.height(10.dp))
        val points = f.days.map { d -> ChartPoint(d.date, d.balance, marked = d.events.any { it.kind == EventKind.INCOME }) }
        ForecastChart(
            points = points,
            cushion = f.cushion,
            cushionLabel = stringResource(R.string.forecast_cushion_label, f.cushion.toRupees()),
            description = stringResource(R.string.forecast_chart_description, f.lowest.balance.toRupees(), f.lowest.date.dayMonth()),
            selected = selected,
            onSelect = { selected = it },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(if (f.dailyFromPace) R.string.forecast_daily_pace else R.string.forecast_daily_plan, f.dailySpend.toRupees()),
            fontSize = 12.sp, lineHeight = 17.sp, color = TextSecondary,
        )
        Text(stringResource(R.string.forecast_touch_hint), fontSize = 12.sp, color = TextSecondary)
    }
}

@Composable
private fun FixesCard(safe: SafeToSpend) {
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, containerColor = WarningContainer, borderColor = Color(0xFFFED7AA)) {
        Text(stringResource(R.string.fix_title), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            safe.fixes.forEachIndexed { i, f -> Text("${i + 1}. ${fixText(f)}", fontSize = 14.sp, lineHeight = 20.sp, color = TextPrimary) }
        }
    }
}

@Composable
private fun BreakdownCard(safe: SafeToSpend, onEditCushion: () -> Unit) {
    val until = safe.nextIncome?.dayMonth()
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
        Text(stringResource(R.string.breakdown_title), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AmountRow(stringResource(R.string.breakdown_cash), safe.cashNow.toRupees(), bold = true)
            AmountRow(
                if (until != null) stringResource(R.string.breakdown_committed_until, until) else stringResource(R.string.breakdown_committed_month),
                (-safe.committed).signedRupees(),
            )
            AmountRow(stringResource(R.string.breakdown_goals), (-safe.goalReserve).signedRupees())
            Row(verticalAlignment = Alignment.CenterVertically) {
                AmountRow(stringResource(R.string.breakdown_cushion), (-safe.cushion).signedRupees(), Modifier.weight(1f))
            }
            TextButton(onClick = onEditCushion, contentPadding = PaddingValues(0.dp)) {
                Text(stringResource(R.string.cushion_change), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InsightAction)
            }
            HorizontalDivider(color = BorderLight)
            AmountRow(stringResource(R.string.breakdown_free), safe.freeToUse.toRupees(), bold = true, color = if (safe.freeToUse < 0) DangerRed else SuccessGreen)
            AmountRow(stringResource(R.string.breakdown_per_day, safe.days), safe.perDay.toRupees(), bold = true)
        }
    }
}

@Composable
private fun ComingUpCard(f: Forecast) {
    val days = f.days.filter { it.events.isNotEmpty() }
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
        Text(stringResource(R.string.coming_up_title), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(Modifier.height(10.dp))
        if (days.isEmpty()) {
            Text(stringResource(R.string.coming_up_empty), fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            days.forEach { d ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row {
                        Text(d.date.weekdayDayMonth(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary, modifier = Modifier.weight(1f))
                        Text(stringResource(R.string.coming_up_balance, d.balance.toRupees()), fontSize = 12.sp, color = if (d.balance < f.cushion) DangerRed else TextSecondary)
                    }
                    d.events.forEach { e ->
                        AmountRow(eventLabel(e), e.amount.signedRupees(), color = if (e.amount >= 0) SuccessGreen else TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CushionDialog(current: Long, isCustom: Boolean, busy: Boolean, onDismiss: () -> Unit, onSave: (Long?) -> Unit) {
    var value by rememberSaveable { mutableStateOf(current.toString()) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        title = { Text(stringResource(R.string.cushion_title), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.cushion_message), fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary)
                InlineAmountField(label = stringResource(R.string.cushion_field), value = value, onValueChange = { value = it.filter(Char::isDigit).take(9) }, shadow = false)
                if (isCustom) {
                    TextButton(onClick = { onSave(null) }, enabled = !busy, contentPadding = PaddingValues(0.dp)) {
                        Text(stringResource(R.string.cushion_default), fontSize = 13.sp, color = InsightAction)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(value.parseAmount()) }, enabled = !busy) {
                Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold, color = if (busy) TextSecondary else PrimaryNavy)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.action_cancel), color = TextSecondary) } },
    )
}

/** The warning card on Home when cash will dip under the cushion. */
@Composable
fun HeadsUpCard(f: Forecast, safe: SafeToSpend, onOpen: () -> Unit) {
    val date = f.firstBelowCushion ?: return
    val zero = f.firstBelowZero
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, containerColor = if (zero != null) DangerContainer else WarningContainer,
        borderColor = if (zero != null) Color(0xFFFECACA) else Color(0xFFFED7AA), onClick = onOpen) {
        Text(
            stringResource(if (zero != null) R.string.headsup_zero_title else R.string.headsup_title, (zero ?: date).dayMonth()),
            fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (zero != null) DangerRed else Color(0xFFB45309),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.headsup_text, f.lowest.balance.toRupees(), f.lowest.date.dayMonth(), f.cushion.toRupees()),
            fontSize = 13.sp, lineHeight = 18.sp, color = TextPrimary,
        )
        safe.fixes.firstOrNull()?.let {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.headsup_try, fixText(it)), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.headsup_open), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InsightAction)
    }
}
