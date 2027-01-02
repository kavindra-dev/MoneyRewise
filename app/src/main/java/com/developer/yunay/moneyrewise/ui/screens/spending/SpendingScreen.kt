package com.developer.yunay.moneyrewise.ui.screens.spending

import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import androidx.compose.ui.text.style.TextOverflow
import com.developer.yunay.moneyrewise.ui.preview.PreviewData
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import com.developer.yunay.moneyrewise.ui.theme.TrendNormal
import com.developer.yunay.moneyrewise.ui.theme.TrendDown
import com.developer.yunay.moneyrewise.ui.theme.TrendUp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.developer.yunay.moneyrewise.data.model.RecurringSpend
import com.developer.yunay.moneyrewise.ui.theme.InsightAction
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.data.model.SpendCategory
import com.developer.yunay.moneyrewise.data.model.SpendTrend
import com.developer.yunay.moneyrewise.ui.components.AddFab
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.BottomTab
import com.developer.yunay.moneyrewise.ui.components.MainTabScaffold
import com.developer.yunay.moneyrewise.ui.theme.DangerRed
import com.developer.yunay.moneyrewise.ui.theme.SuccessGreen
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.util.toRupees

/** Figma "09 Spending". */
@Composable
fun SpendingScreen(
    onTabSelected: (BottomTab) -> Unit,
    onAddSpend: () -> Unit,
    onOpenCategory: (Long) -> Unit,
    onOpenSpend: (Long) -> Unit = {},
    onOpenForecast: () -> Unit = {},
    onOpenRecurring: () -> Unit = {},
    viewModel: SpendingViewModel = viewModel(),
    moneyViewModel: com.developer.yunay.moneyrewise.ui.screens.money.MoneyViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val money by moneyViewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    // Before spending more: how much is safe today, worked out from cash, bills and goals
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        moneyViewModel.refresh()
        onPauseOrDispose { }
    }
    SpendingContent(
        state, onTabSelected, onAddSpend, onOpenCategory, onOpenSpend,
        // Safe to spend is about today, so only with this month's list
        safeCard = money.overview?.takeIf { state.isThisMonth }?.let { o ->
            { com.developer.yunay.moneyrewise.ui.screens.money.SafeToSpendCard(o.safe, onClick = onOpenForecast) }
        },
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onThisMonth = viewModel::thisMonth,
        onOpenRecurring = onOpenRecurring,
    )
}

internal fun monthLabel(month: YearMonth): String =
    month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault())).replaceFirstChar { it.titlecase(Locale.getDefault()) }

/** "‹ January 2027 ›": picks the month the list shows; "This month" jumps back when another month is shown. */
@Composable
private fun MonthFilter(state: SpendingUiState, onPrevious: () -> Unit, onNext: () -> Unit, onThisMonth: () -> Unit) =
    MonthFilter(state.month, state.canGoBack, state.isThisMonth, onPrevious, onNext, onThisMonth)

/** "‹ January 2027 ›" for any screen that shows one month at a time (Spending, Goals). */
@Composable
internal fun MonthFilter(month: YearMonth, canGoBack: Boolean, isThisMonth: Boolean, onPrevious: () -> Unit, onNext: () -> Unit, onThisMonth: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 16.dp, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonthArrow("‹", stringResource(R.string.spending_month_previous), enabled = canGoBack, onClick = onPrevious)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(monthLabel(month), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                if (!isThisMonth) {
                    Text(
                        stringResource(R.string.spending_back_to_this_month), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        color = InsightAction,
                        modifier = Modifier.clickable(role = Role.Button, onClick = onThisMonth).padding(vertical = 2.dp),
                    )
                }
            }
            MonthArrow("›", stringResource(R.string.spending_month_next), enabled = !isThisMonth, onClick = onNext)
        }
    }
}

@Composable
private fun MonthArrow(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = if (enabled) TextPrimary else TextSecondary.copy(alpha = 0.35f))
    }
}

/** Repeating spends still to come this month: they are added to the list on their day. */
@Composable
private fun RepeatsLaterCard(repeats: List<RecurringSpend>, onOpen: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp), onClick = onOpen) {
        Text(stringResource(R.string.spending_repeats_title), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        repeats.forEach { r ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(r.spendFor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(r.nextDate, fontSize = 12.sp, color = TextSecondary)
                }
                Text(r.amount.toRupees(), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.spending_repeats_hint), fontSize = 12.sp, lineHeight = 16.sp, color = TextSecondary)
    }
}

/** What the Spending screen draws for a given [state]; used by the screen and its previews. */
@Composable
fun SpendingContent(
    state: SpendingUiState,
    onTabSelected: (BottomTab) -> Unit,
    onAddSpend: () -> Unit,
    onOpenCategory: (Long) -> Unit = {},
    onOpenSpend: (Long) -> Unit = {},
    /** "Safe to spend today"; null until the money overview has loaded. */
    safeCard: (@Composable () -> Unit)? = null,
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onThisMonth: () -> Unit = {},
    onOpenRecurring: () -> Unit = {},
) {
    MainTabScaffold(
        selectedTab = BottomTab.Spending,
        onTabSelected = onTabSelected,
        spacing = 12.dp,
        floatingAction = { AddFab(onClick = onAddSpend, contentDescription = stringResource(R.string.spending_add)) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.spending_title), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(stringResource(R.string.spending_subtitle), fontSize = 15.sp, color = TextSecondary)
        }
        MonthFilter(state, onPreviousMonth, onNextMonth, onThisMonth)
        safeCard?.invoke()
        if (state.categories.isEmpty() && !state.isLoading) {
            Text(
                if (state.isThisMonth) stringResource(R.string.spending_empty)
                else stringResource(R.string.spending_empty_month, monthLabel(state.month)),
                fontSize = 14.sp, color = TextSecondary,
            )
        }
        // One spend in the category: straight to its detail; several: the category's list first
        state.categories.forEach { c ->
            SpendingRow(c, onClick = {
                c.spends.singleOrNull()?.let { onOpenSpend(it.id) } ?: onOpenCategory(c.categoryId)
            })
        }
        if (state.repeatsLater.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            RepeatsLaterCard(state.repeatsLater, onOpenRecurring)
        }
    }
}

@Composable
private fun SpendingRow(item: SpendCategory, onClick: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(item.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(item.amount.toRupees(), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                val (label, color) = when {
                    item.trendLabel.equals("New", ignoreCase = true) -> stringResource(R.string.trend_new) to TrendNormal
                    item.trend == SpendTrend.UP -> "↑ ${item.delta.toRupees()}" to TrendUp
                    item.trend == SpendTrend.DOWN -> "↓ ${item.delta.toRupees()}" to TrendDown
                    else -> stringResource(R.string.trend_normal) to TrendNormal
                }
                Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
            }
        }
        // The names typed in "Spend for", so the row matches the detail screen ("Rent" filed under House Rent)
        if (item.spends.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(spendNames(item), fontSize = 13.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@PhonePreview
@Composable
private fun SpendingPreview() = PreviewTheme { SpendingContent(SpendingUiState(PreviewData.categories), {}, {}) }

@PhonePreview
@Composable
private fun SpendingEmptyPreview() = PreviewTheme { SpendingContent(SpendingUiState(), {}, {}) }

/** "Rent  ›", "Swiggy dinner, Lunch  ›" or "Rent, Maintenance +2 more  ›". */
@Composable
internal fun spendNames(c: SpendCategory): String {
    val names = c.spends.map { it.spendFor }
    val shown = names.take(2).joinToString(", ")
    val more = if (names.size > 2) " " + stringResource(R.string.spend_names_more, names.size - 2) else ""
    return "$shown$more  ›"
}
