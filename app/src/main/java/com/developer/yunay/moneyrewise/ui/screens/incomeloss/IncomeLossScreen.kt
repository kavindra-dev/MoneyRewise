package com.developer.yunay.moneyrewise.ui.screens.incomeloss

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import androidx.compose.ui.text.style.TextAlign
import com.developer.yunay.moneyrewise.ui.components.InlineAmountField
import com.developer.yunay.moneyrewise.ui.theme.InsightImpact
import com.developer.yunay.moneyrewise.ui.theme.SubtleSurface
import com.developer.yunay.moneyrewise.ui.theme.SafeGreen
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.LabeledTextField
import com.developer.yunay.moneyrewise.ui.components.PrimaryButton
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.theme.DangerContainer
import com.developer.yunay.moneyrewise.ui.theme.DangerRed
import com.developer.yunay.moneyrewise.ui.theme.SuccessContainer
import com.developer.yunay.moneyrewise.ui.theme.SuccessGreen
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.util.toRupees

/** Figma "15 Income Loss" (input) and "15 Income Loss2" (result). */
@Composable
fun IncomeLossScreen(onBack: () -> Unit, viewModel: IncomeLossViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    IncomeLossContent(state, viewModel::onMonths, viewModel::calculate, onBack)
}

/** What the Income Loss screen draws for a given [state]; used by the screen and its previews. */
@Composable
fun IncomeLossContent(state: IncomeLossUiState, onMonths: (String) -> Unit, onCalculate: () -> Unit, onBack: () -> Unit) {
    FormScreenLayout(
        horizontalPadding = 20.dp,
        bottomAction = { PrimaryButton(text = stringResource(R.string.action_calculate), enabled = state.canCalculate, onClick = onCalculate, fontSize = 16.sp) }
    ) {
        ScreenHeader(
            title = stringResource(R.string.incomeloss_title),
            titleSize = 20.sp,
            titleColor = AccentOrange,
            titleAlign = TextAlign.End,
            subtitle = stringResource(R.string.incomeloss_subtitle),
            subtitleAlign = TextAlign.End,
            onBack = onBack,
        )
        InlineAmountField(label = stringResource(R.string.field_months), value = state.months, onValueChange = onMonths, prefix = null, placeholder = "3", minHeight = 60.dp)
        Spacer(Modifier.height(4.dp))

        AnimatedVisibility(visible = state.result != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            state.result?.let { r ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BreakdownCard(
                        title = stringResource(R.string.incomeloss_monthly_costs),
                        rows = listOf(
                            stringResource(R.string.metric_essentials) to r.essentialMonthly,
                            stringResource(R.string.spend_type_spending) to r.spendingMonthly,
                        ),
                        totalLabel = stringResource(R.string.incomeloss_total_month),
                        total = r.monthlyCost,
                    )
                    BreakdownCard(
                        title = stringResource(R.string.incomeloss_your_money),
                        rows = listOf(
                            stringResource(R.string.metric_savings) to r.savings,
                            stringResource(R.string.incomeloss_goal_savings) to r.goalSavings,
                        ),
                        totalLabel = stringResource(R.string.incomeloss_total_available),
                        total = r.available,
                    )
                    AmountCard(pluralStringResource(R.plurals.needed_for_months, r.months, r.months), r.requirement.toRupees())
                    AppCard(Modifier.fillMaxWidth(), containerColor = SubtleSurface) {
                        if (r.shortfall > 0) {
                            Text(stringResource(R.string.shortfall, r.shortfall.toRupees()), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = InsightImpact)
                        } else {
                            Text(stringResource(R.string.youre_covered), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SafeGreen)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (r.monthsCovered == 0) stringResource(R.string.incomeloss_lasts_less)
                            else pluralStringResource(R.plurals.incomeloss_lasts, r.monthsCovered, r.monthsCovered),
                            fontSize = 13.sp, lineHeight = 18.sp, color = TextPrimary,
                        )
                        if (r.spendingMonthly > 0 && r.monthsEssentialsOnly > r.monthsCovered) {
                            Spacer(Modifier.height(6.dp))
                            Text(pluralStringResource(R.plurals.incomeloss_essentials_only, r.monthsEssentialsOnly, r.monthsEssentialsOnly), fontSize = 13.sp, lineHeight = 18.sp, color = TextPrimary)
                        }
                        if (r.shortfall > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(R.string.build_another, r.shortfall.toRupees()), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.incomeloss_pause_tip), fontSize = 12.sp, lineHeight = 16.sp, color = TextSecondary)
                    }
                }
            }
        }
    }
}

/** A card with a title, label/amount rows and a bold total. */
@Composable
private fun BreakdownCard(title: String, rows: List<Pair<String, Long>>, totalLabel: String, total: Long) {
    AppCard(Modifier.fillMaxWidth()) {
        Text(title, fontSize = 13.sp, color = TextSecondary)
        Spacer(Modifier.height(8.dp))
        rows.forEach { (label, amount) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Text(label, fontSize = 14.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                Text(amount.toRupees(), fontSize = 14.sp, color = TextPrimary)
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 6.dp), color = BorderLight)
        Row(Modifier.fillMaxWidth()) {
            Text(totalLabel, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
            Text(total.toRupees(), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
        }
    }
}

@Composable
private fun AmountCard(label: String, value: String) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 13.sp, color = TextSecondary, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            Text(value, fontSize = 27.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
        }
    }
}

@PhonePreview
@Composable
private fun IncomeLossInputPreview() = PreviewTheme { IncomeLossContent(IncomeLossUiState(), {}, {}, {}) }

@PhonePreview
@Composable
private fun IncomeLossResultPreview() = PreviewTheme {
    IncomeLossContent(
        IncomeLossUiState(result = IncomeLossResult(months = 3, essentialMonthly = 38_000, spendingMonthly = 12_000, savings = 75_000, goalSavings = 20_000)),
        {}, {}, {},
    )
}
