package com.developer.yunay.moneyrewise.ui.screens.spending

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.data.model.Spend
import com.developer.yunay.moneyrewise.data.model.SpendCategory
import com.developer.yunay.moneyrewise.data.model.SpendTrend
import com.developer.yunay.moneyrewise.ui.components.AddFab
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import com.developer.yunay.moneyrewise.ui.preview.PreviewData
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.ui.theme.TrendDown
import com.developer.yunay.moneyrewise.ui.theme.TrendNormal
import com.developer.yunay.moneyrewise.ui.theme.TrendUp
import com.developer.yunay.moneyrewise.util.toRupees

/** Opened by tapping a category on the Spending tab: every spend in that category this month. */
@Composable
fun SpendingDetailScreen(
    categoryId: Long,
    onBack: () -> Unit,
    onAddSpend: () -> Unit,
    onOpenSpend: (Long) -> Unit = {},
    viewModel: SpendingViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    SpendingDetailContent(state.categories.firstOrNull { it.categoryId == categoryId }, state.isLoading, onBack, onAddSpend, onOpenSpend)
}

/** What the detail screen draws for one [category] (null while loading or once it has no spends left). */
@Composable
fun SpendingDetailContent(
    category: SpendCategory?,
    isLoading: Boolean,
    onBack: () -> Unit,
    onAddSpend: () -> Unit,
    onOpenSpend: (Long) -> Unit = {},
) {
    Box(Modifier.fillMaxSize()) {
        FormScreenLayout(spacing = 12.dp) {
            ScreenHeader(
                title = category?.name ?: "Spending",
                subtitle = "Everything you spent on this in the current month.",
                onBack = onBack,
            )
            Spacer(Modifier.height(8.dp))
            if (category == null) {
                if (!isLoading) Text("No spending here this month.", fontSize = 14.sp, color = TextSecondary)
                return@FormScreenLayout
            }
            AppCard(Modifier.fillMaxWidth()) {
                Text("Spent this month", fontSize = 14.sp, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Text(category.amount.toRupees(), fontSize = 27.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
                Spacer(Modifier.height(8.dp))
                val (label, color) = trendText(category)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
                    Text("· ${itemCount(category.spends.size)}", fontSize = 14.sp, color = TextSecondary)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Items", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            category.spends.forEach { s -> SpendItemRow(s, onClick = { onOpenSpend(s.id) }) }
            Spacer(Modifier.height(80.dp))
        }
        AddFab(
            onClick = onAddSpend,
            contentDescription = "Add new spending",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 28.dp, bottom = 75.dp)
        )
    }
}

@Composable
private fun SpendItemRow(spend: Spend, onClick: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(spend.spendFor, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(spend.date, fontSize = 13.sp, color = TextSecondary)
                if (spend.note.isNotBlank()) Text(spend.note, fontSize = 13.sp, color = TextSecondary)
            }
            Text(spend.amount.toRupees(), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
        }
    }
}

/** "↑ ₹500 more than usual" etc., in the Spending tab's trend colours. */
internal fun trendText(c: SpendCategory): Pair<String, Color> = when {
    c.trendLabel.equals("New", ignoreCase = true) -> "New this month" to TrendNormal
    c.trend == SpendTrend.UP -> "↑ ${c.delta.toRupees()} more than usual" to TrendUp
    c.trend == SpendTrend.DOWN -> "↓ ${c.delta.toRupees()} less than usual" to TrendDown
    else -> "→ Normal" to TrendNormal
}

internal fun itemCount(n: Int) = if (n == 1) "1 item" else "$n items"

@PhonePreview
@Composable
private fun SpendingDetailPreview() = PreviewTheme {
    SpendingDetailContent(PreviewData.categories.first(), false, {}, {})
}

@PhonePreview
@Composable
private fun SpendingDetailEmptyPreview() = PreviewTheme { SpendingDetailContent(null, false, {}, {}) }
