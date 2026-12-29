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
import androidx.compose.foundation.layout.Arrangement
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
    viewModel: SpendingViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    SpendingContent(state, onTabSelected, onAddSpend, onOpenCategory, onOpenSpend)
}

/** What the Spending screen draws for a given [state]; used by the screen and its previews. */
@Composable
fun SpendingContent(
    state: SpendingUiState,
    onTabSelected: (BottomTab) -> Unit,
    onAddSpend: () -> Unit,
    onOpenCategory: (Long) -> Unit = {},
    onOpenSpend: (Long) -> Unit = {},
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
        Spacer(Modifier.height(4.dp))
        if (state.categories.isEmpty() && !state.isLoading) {
            Text(stringResource(R.string.spending_empty), fontSize = 14.sp, color = TextSecondary)
        }
        // One spend in the category: straight to its detail; several: the category's list first
        state.categories.forEach { c ->
            SpendingRow(c, onClick = {
                c.spends.singleOrNull()?.let { onOpenSpend(it.id) } ?: onOpenCategory(c.categoryId)
            })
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
