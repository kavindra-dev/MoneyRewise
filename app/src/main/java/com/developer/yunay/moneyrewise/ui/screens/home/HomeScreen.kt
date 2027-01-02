package com.developer.yunay.moneyrewise.ui.screens.home

import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.util.asString
import com.developer.yunay.moneyrewise.ui.preview.PreviewData
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.BottomTab
import com.developer.yunay.moneyrewise.ui.components.BrandMark
import com.developer.yunay.moneyrewise.ui.components.DonutChart
import com.developer.yunay.moneyrewise.ui.components.DonutSlice
import com.developer.yunay.moneyrewise.ui.components.MainTabScaffold
import androidx.compose.foundation.border
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import com.developer.yunay.moneyrewise.ui.theme.InsightAction
import com.developer.yunay.moneyrewise.ui.theme.InsightImpact
import com.developer.yunay.moneyrewise.ui.theme.SubtleSurface
import com.developer.yunay.moneyrewise.ui.theme.ChartEssentials
import com.developer.yunay.moneyrewise.ui.theme.ChartGoals
import com.developer.yunay.moneyrewise.ui.theme.ChartSaving
import com.developer.yunay.moneyrewise.ui.theme.ChartSpending
import com.developer.yunay.moneyrewise.ui.theme.InfoContainer
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.SuccessGreen
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.ui.theme.WarningContainer
import com.developer.yunay.moneyrewise.util.toRupees
import com.developer.yunay.moneyrewise.ui.screens.money.MoneyViewModel

/** Figma "08 Home Dashboard". */
@Composable
fun HomeScreen(
    onTabSelected: (BottomTab) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSpending: () -> Unit,
    onOpenForecast: () -> Unit = {},
    onOpenScore: () -> Unit = {},
    onOpenMyMoney: () -> Unit = {},
    viewModel: HomeViewModel = viewModel(),
    moneyViewModel: MoneyViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val money by moneyViewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error ?: state.message?.asString(), viewModel::errorShown)
    // Coming back to Home (after a spend, a goal saving …) works the figures out again
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        moneyViewModel.refresh()
        onPauseOrDispose { }
    }
    HomeContent(
        state, onTabSelected, onOpenNotifications, onOpenSpending, onApplyLimit = viewModel::applySuggestedLimit,
        moneyCards = money.overview?.let { o ->
            {
                HomeMoneyCards(
                    o, onOpenForecast = onOpenForecast, onOpenScore = onOpenScore, onOpenMyMoney = onOpenMyMoney,
                    onOpenGoals = { onTabSelected(BottomTab.Goals) },
                )
            }
        },
    )
}

/** What the Home screen draws for a given [state]; used by the screen and its previews. */
@Composable
fun HomeContent(
    state: HomeUiState,
    onTabSelected: (BottomTab) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSpending: () -> Unit,
    onApplyLimit: () -> Unit,
    /** Safe to spend, heads-up, money circle, score and net worth; null until GET /money has loaded. */
    moneyCards: (@Composable () -> Unit)? = null,
) {
    MainTabScaffold(selectedTab = BottomTab.Home, onTabSelected = onTabSelected, spacing = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(state.greeting), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(state.name.ifBlank { stringResource(R.string.home_name_fallback) }, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
            BrandMark(size = 40.dp, fontSize = 15.sp, modifier = Modifier.clickable(onClickLabel = stringResource(R.string.home_open_notifications), onClick = onOpenNotifications))
        }
        if (state.status.isNotBlank()) {
            Text(stringResource(if (state.onTrack) R.string.home_status_on_track else R.string.home_status_off_track), fontSize = 15.sp, color = if (state.onTrack) TextSecondary else AccentOrange)
        }
        moneyCards?.invoke()
        if (moneyCards != null) Text(stringResource(R.string.home_this_month), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

        // Summary card: donut + legend + available amount
        AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DonutChart(
                    slices = listOf(
                        DonutSlice(state.spending.toFloat(), ChartSpending),
                        DonutSlice(state.saveGrowSpending.toFloat(), ChartSaving),
                        DonutSlice(state.goalsSaved.toFloat(), ChartGoals),
                        DonutSlice(state.essentials.toFloat(), ChartEssentials),
                    )
                )
                Spacer(Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LegendItem(stringResource(R.string.legend_spending), ChartSpending)
                    LegendItem(stringResource(R.string.legend_saving), ChartSaving)
                    LegendItem(stringResource(R.string.legend_goals), ChartGoals)
                    LegendItem(stringResource(R.string.legend_essentials), ChartEssentials)
                    if (state.spending + state.saveGrowSpending + state.goalsSaved + state.essentials == 0L && !state.isLoading) {
                        Text(stringResource(R.string.home_no_spending), fontSize = 12.sp, color = TextSecondary)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(SubtleSurface, RoundedCornerShape(16.dp))
                    .border(1.dp, BorderLight, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(stringResource(R.string.home_available), fontSize = 13.sp, color = TextSecondary)
                Text(state.availableThisMonth.toRupees(), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
                Text(stringResource(R.string.home_after_planned), fontSize = 13.sp, color = TextPrimary)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(stringResource(R.string.metric_income), state.income, Modifier.weight(1f))
            MetricCard(stringResource(R.string.metric_essentials), state.essentials, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(stringResource(R.string.metric_spending), state.spending, Modifier.weight(1f))
            MetricCard(stringResource(R.string.metric_savings), state.savings, Modifier.weight(1f))
        }

        // Insight from the API: the category most above its usual amount (hidden when there is none).
        state.insight?.let { insight ->
            AppCard(Modifier.fillMaxWidth(), onClick = onOpenSpending) {
                // Written here from this month's figures; the server's English text is the fallback.
                val c = state.insightCategory
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(c?.let { stringResource(R.string.insight_title, it.name) } ?: insight.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
                Text(c?.let { stringResource(R.string.insight_message, it.amount.toRupees(), it.delta.toRupees()) } ?: insight.message, fontSize = 13.sp, color = TextPrimary)
                Text(c?.let { stringResource(R.string.insight_impact, (it.delta * 12).toRupees()) } ?: insight.impact, fontSize = 13.sp, color = InsightImpact)
                Text(
                    if (c != null) stringResource(R.string.insight_action, insight.suggestedLimit.toRupees()) else insight.action,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = InsightAction,
                    modifier = Modifier.clickable(onClick = onApplyLimit),
                )
                }
            }
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
    }
}

@Composable
private fun MetricCard(label: String, amount: Long, modifier: Modifier = Modifier) {
    AppCard(modifier, cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
        Text(label, fontSize = 13.sp, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Text(amount.toRupees(), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
    }
}

private val previewHome = HomeUiState(
    name = "Kavir",
    status = "on_track",
    availableThisMonth = 18_450,
    income = 65_000,
    essentials = 24_000,
    spending = 14_550,
    savings = 8_000,
    saveGrowSpending = 5_000,
    goalsSaved = 3_000,
    insight = PreviewData.insight,
)

@PhonePreview
@Composable
private fun HomePreview() = PreviewTheme { HomeContent(previewHome, {}, {}, {}, {}) }

@PhonePreview
@Composable
private fun HomeNewUserPreview() = PreviewTheme {
    HomeContent(HomeUiState(name = "Kavir", status = "on_track", availableThisMonth = 20_000, income = 20_000), {}, {}, {}, {})
}
