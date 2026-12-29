package com.developer.yunay.moneyrewise.ui.screens.whatif

import androidx.compose.foundation.layout.width
import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.util.asString
import com.developer.yunay.moneyrewise.util.uiText
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.InlineAmountField
import com.developer.yunay.moneyrewise.ui.components.PrimaryButton
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import com.developer.yunay.moneyrewise.ui.theme.InsightImpact
import com.developer.yunay.moneyrewise.ui.theme.SafeGreen
import com.developer.yunay.moneyrewise.ui.theme.SubtleSurface
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary

/**
 * What-if Salary change / Expenses increase / Save extra. These have no Figma screen, so they use
 * the "15 Income Loss" layout: header, one amount field, results in cards, Calculate at the bottom.
 */
@Composable
fun WhatIfScreen(onBack: () -> Unit, viewModel: WhatIfViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    WhatIfContent(state, viewModel::onAmount, viewModel::calculate, onBack)
}

@Composable
fun WhatIfContent(state: WhatIfUiState, onAmount: (String) -> Unit, onCalculate: () -> Unit, onBack: () -> Unit) {
    FormScreenLayout(
        horizontalPadding = 20.dp,
        bottomAction = { PrimaryButton(text = stringResource(R.string.action_calculate), enabled = state.canCalculate, onClick = onCalculate, fontSize = 16.sp) }
    ) {
        ScreenHeader(
            title = stringResource(state.kind.title),
            titleSize = 20.sp,
            titleColor = AccentOrange,
            titleAlign = TextAlign.End,
            subtitle = stringResource(state.kind.subtitle),
            subtitleAlign = TextAlign.End,
            onBack = onBack,
        )
        InlineAmountField(label = stringResource(state.kind.inputLabel), value = state.amount, onValueChange = onAmount, minHeight = 60.dp)
        Spacer(Modifier.height(4.dp))

        AnimatedVisibility(visible = state.result != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            state.result?.let { r ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    r.rows.firstOrNull { it.emphasis }?.let { headline ->
                        AppCard(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(headline.label.asString(), fontSize = 13.sp, color = TextSecondary, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(12.dp))
                                Text(headline.valueText?.asString() ?: headline.value, fontSize = 27.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
                            }
                        }
                    }
                    val others = r.rows.filterNot { it.emphasis }
                    if (others.isNotEmpty()) {
                        AppCard(Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                others.forEach { row ->
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(row.label.asString(), fontSize = 13.sp, color = TextSecondary, modifier = Modifier.weight(1f))
                                        Text(row.valueText?.asString() ?: row.value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
                                    }
                                }
                            }
                        }
                    }
                    AppCard(Modifier.fillMaxWidth(), containerColor = SubtleSurface) {
                        Text(
                            stringResource(if (r.isWarning) R.string.heads_up else R.string.looks_good),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (r.isWarning) InsightImpact else SafeGreen,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(r.message.asString(), fontSize = 13.sp, color = TextPrimary)
                    }
                }
            }
        }
    }
}

@PhonePreview
@Composable
private fun WhatIfInputPreview() = PreviewTheme { WhatIfContent(WhatIfUiState(amount = "75000"), {}, {}, {}) }

@PhonePreview
@Composable
private fun WhatIfResultPreview() = PreviewTheme {
    WhatIfContent(
        WhatIfUiState(
            kind = WhatIfKind.ExpensesIncrease,
            amount = "5000",
            result = WhatIfResult(
                rows = listOf(
                    WhatIfRow(uiText(R.string.row_expenses_now), "₹38,000"),
                    WhatIfRow(uiText(R.string.row_expenses_after), "₹43,000"),
                    WhatIfRow(uiText(R.string.row_available_after), "₹13,450", emphasis = true),
                    WhatIfRow(uiText(R.string.row_extra_cost_year), "₹60,000"),
                ),
                message = uiText(R.string.whatif_expenses_ok_message, "₹13,450", "₹60,000"),
                isWarning = false,
            ),
        ),
        {}, {}, {},
    )
}
