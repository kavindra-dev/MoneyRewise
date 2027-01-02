package com.developer.yunay.moneyrewise.ui.screens.money

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.money.MoneyData
import com.developer.yunay.moneyrewise.data.money.MoneyOverview
import com.developer.yunay.moneyrewise.data.money.NetWorth
import com.developer.yunay.moneyrewise.data.money.WealthKind
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.DonutSlice
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.LegendRow
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.components.StackedBar
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import com.developer.yunay.moneyrewise.ui.theme.BrandOrange
import com.developer.yunay.moneyrewise.ui.theme.ChartSaving
import com.developer.yunay.moneyrewise.ui.theme.DangerRed
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.SuccessGreen
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.util.asString
import com.developer.yunay.moneyrewise.util.toRupees

/** "My money": net worth, cash and accounts, income sources, investments and loans. */
@Composable
fun MyMoneyScreen(
    onBack: () -> Unit,
    onOpenAccounts: () -> Unit,
    onEdit: (WealthKind, Long) -> Unit,
    viewModel: MoneyViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error ?: state.message?.asString(), viewModel::errorShown)
    FormScreenLayout(spacing = 14.dp) {
        ScreenHeader(title = stringResource(R.string.mymoney_title), subtitle = stringResource(R.string.mymoney_subtitle), onBack = onBack)
        val o = state.overview
        val m = state.money
        if (o == null || m == null) {
            Text(stringResource(if (state.isLoading) R.string.loading else R.string.money_load_failed), fontSize = 14.sp, color = TextSecondary)
            return@FormScreenLayout
        }
        NetWorthCard(o.netWorth)
        CashSection(o, m, onOpenAccounts)
        IncomeSection(o, m, onEdit)
        InvestmentSection(o, m, onEdit)
        LoanSection(o, m, onEdit)
        Text(stringResource(R.string.mymoney_note), fontSize = 12.sp, lineHeight = 17.sp, color = TextSecondary)
    }
}

@Composable
fun NetWorthCard(w: NetWorth, onClick: (() -> Unit)? = null) {
    AppCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Text(stringResource(R.string.networth_title), fontSize = 14.sp, color = TextSecondary)
        Spacer(Modifier.height(4.dp))
        Text(w.total.toRupees(), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = if (w.total < 0) DangerRed else TextPrimary)
        Spacer(Modifier.height(14.dp))
        val parts = listOf(
            Triple(R.string.networth_cash, maxOf(0L, w.cash), PrimaryNavy),
            Triple(R.string.networth_goals, w.goals, BrandOrange),
            Triple(R.string.networth_investments, w.investments, ChartSaving),
            Triple(R.string.networth_other, w.otherSavings, SuccessGreen),
        )
        StackedBar(parts.map { DonutSlice(it.second.toFloat(), it.third) })
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            parts.filter { it.second > 0 || it.first == R.string.networth_cash }.forEach { (label, amount, color) ->
                LegendRow(stringResource(label), (if (label == R.string.networth_cash) w.cash else amount).toRupees(), color)
            }
            if (w.debts > 0) LegendRow(stringResource(R.string.networth_debts), "−" + w.debts.toRupees(), DangerRed)
        }
    }
}

@Composable
private fun SectionTitle(title: String, action: String?, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
        if (action != null) TextButton(onClick = onAction) { Text(action, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy) }
    }
}

/** One list row: name and detail on the left, amount (and a second line) on the right. */
@Composable
private fun ItemRow(title: String, detail: String, amount: String, amountColor: Color = AccentOrange, onClick: (() -> Unit)?) {
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 16.dp, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                if (detail.isNotBlank()) Text(detail, fontSize = 12.sp, lineHeight = 16.sp, color = TextSecondary)
            }
            Spacer(Modifier.width(10.dp))
            Text(amount, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = amountColor)
        }
    }
}

@Composable
private fun CashSection(o: MoneyOverview, m: MoneyData, onOpenAccounts: () -> Unit) {
    SectionTitle(stringResource(R.string.mymoney_cash), stringResource(R.string.forecast_update_balances), onOpenAccounts)
    ItemRow(
        stringResource(R.string.mymoney_cash_now),
        stringResource(
            if (m.balanceSource == "accounts") R.string.forecast_cash_from_accounts else R.string.forecast_cash_from_plan,
            m.balanceDay.dayMonth(),
        ),
        o.cashNow.toRupees(),
        amountColor = if (o.cashNow < 0) DangerRed else PrimaryNavy,
        onClick = onOpenAccounts,
    )
    m.accounts.forEach { a ->
        ItemRow(a.name, stringResource(kindLabel(accountKinds, a.kind)), a.balance.toRupees(), TextSecondary, onOpenAccounts)
    }
}

@Composable
private fun IncomeSection(o: MoneyOverview, m: MoneyData, onEdit: (WealthKind, Long) -> Unit) {
    SectionTitle(stringResource(R.string.mymoney_income), stringResource(R.string.action_add_item), { onEdit(WealthKind.Income, 0) })
    if (m.incomes.isEmpty()) {
        o.incomes.firstOrNull()?.let { s ->
            ItemRow(
                stringResource(R.string.income_salary),
                stringResource(R.string.mymoney_income_from_plan, s.dayOfMonth),
                stringResource(R.string.per_month, s.amount.toRupees()),
                onClick = { onEdit(WealthKind.Income, 0) },
            )
        } ?: Text(stringResource(R.string.mymoney_income_empty), fontSize = 14.sp, color = TextSecondary)
    }
    m.incomes.forEach { s ->
        val detail = stringResource(kindLabel(incomeKinds, s.kind)) + " · " + stringResource(R.string.day_of_month_short, s.dayOfMonth) +
            (if (!s.active) " · " + stringResource(R.string.recurring_paused) else "")
        ItemRow(s.name, detail, stringResource(R.string.per_month, s.amount.toRupees()), if (s.active) SuccessGreen else TextSecondary) { onEdit(WealthKind.Income, s.id) }
    }
}

@Composable
private fun InvestmentSection(o: MoneyOverview, m: MoneyData, onEdit: (WealthKind, Long) -> Unit) {
    SectionTitle(stringResource(R.string.mymoney_investments), stringResource(R.string.action_add_item), { onEdit(WealthKind.Investment, 0) })
    if (m.investments.isEmpty()) Text(stringResource(R.string.mymoney_investments_empty), fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary)
    m.investments.forEach { i ->
        val parts = buildList {
            add(stringResource(kindLabel(investmentKinds, i.kind)))
            if (i.monthlyAmount > 0 && i.debitDay != null) add(stringResource(R.string.inv_sip_line, i.monthlyAmount.toRupees(), i.debitDay))
            i.maturityDate?.let { add(stringResource(R.string.inv_matures, it.dayMonth() + " " + it.year)) }
        }
        ItemRow(i.name, parts.joinToString(" · "), (o.investmentsNow[i.id] ?: i.currentValue).toRupees()) { onEdit(WealthKind.Investment, i.id) }
    }
}

@Composable
private fun LoanSection(o: MoneyOverview, m: MoneyData, onEdit: (WealthKind, Long) -> Unit) {
    SectionTitle(stringResource(R.string.mymoney_loans), stringResource(R.string.action_add_item), { onEdit(WealthKind.Loan, 0) })
    if (m.loans.isEmpty()) Text(stringResource(R.string.mymoney_loans_empty), fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary)
    m.loans.forEach { l ->
        val now = o.loansNow[l.id]
        val parts = buildList {
            add(stringResource(R.string.loan_emi_line, l.emi.toRupees(), l.emiDay))
            now?.monthsLeft?.let { add(stringResource(R.string.loan_months_left, it)) }
                ?: add(stringResource(R.string.loan_never_ends))
        }
        ItemRow(l.name, parts.joinToString(" · "), "−" + (now?.outstanding ?: l.outstanding).toRupees(), DangerRed) { onEdit(WealthKind.Loan, l.id) }
    }
}
