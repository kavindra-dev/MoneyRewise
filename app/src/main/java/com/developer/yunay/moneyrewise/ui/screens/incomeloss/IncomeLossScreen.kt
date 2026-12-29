package com.developer.yunay.moneyrewise.ui.screens.incomeloss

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
                    AmountCard(stringResource(R.string.essential_monthly), r.essentialMonthly.toRupees())
                    AmountCard(pluralStringResource(R.plurals.needed_for_months, r.months, r.months), r.requirement.toRupees())
                    if (r.shortfall > 0) {
                        AppCard(Modifier.fillMaxWidth(), containerColor = SubtleSurface) {
                            Text(stringResource(R.string.shortfall, r.shortfall.toRupees()), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = InsightImpact)
                            Spacer(Modifier.height(8.dp))
                            Text(pluralStringResource(R.plurals.fund_covers, r.monthsCovered, r.monthsCovered), fontSize = 13.sp, color = TextPrimary)
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(R.string.build_another, r.shortfall.toRupees()), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                    } else {
                        AppCard(Modifier.fillMaxWidth(), containerColor = SubtleSurface) {
                            Text(stringResource(R.string.youre_covered), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SafeGreen)
                            Spacer(Modifier.height(8.dp))
                            Text(pluralStringResource(R.plurals.fund_covers, r.monthsCovered, r.monthsCovered), fontSize = 13.sp, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AmountCard(label: String, value: String) {
    AppCard(Modifier.fillMaxWidth()) {
        Text(label, fontSize = 13.sp, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Text(value, fontSize = 27.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
    }
}

@PhonePreview
@Composable
private fun IncomeLossInputPreview() = PreviewTheme { IncomeLossContent(IncomeLossUiState(), {}, {}, {}) }

@PhonePreview
@Composable
private fun IncomeLossResultPreview() = PreviewTheme {
    IncomeLossContent(
        IncomeLossUiState(result = IncomeLossResult(months = 3, essentialMonthly = 38_000, requirement = 1_14_000, emergencyFund = 75_000, shortfall = 39_000, monthsCovered = 2)),
        {}, {}, {},
    )
}
