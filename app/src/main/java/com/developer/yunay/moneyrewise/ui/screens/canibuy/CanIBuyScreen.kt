package com.developer.yunay.moneyrewise.ui.screens.canibuy

import com.developer.yunay.moneyrewise.util.parseAmount

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import androidx.compose.ui.text.style.TextAlign
import com.developer.yunay.moneyrewise.ui.theme.WaitAmber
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
import androidx.compose.ui.graphics.Color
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
import com.developer.yunay.moneyrewise.ui.theme.InsightImpact
import com.developer.yunay.moneyrewise.ui.theme.SuccessContainer
import com.developer.yunay.moneyrewise.ui.theme.SuccessGreen
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.ui.theme.WarningAmber
import com.developer.yunay.moneyrewise.ui.theme.WarningContainer
import com.developer.yunay.moneyrewise.util.toRupees

/** Figma "13 Can I Buy" (input) and "13 Can I Buy2" (result). */
@Composable
fun CanIBuyScreen(onBack: () -> Unit, viewModel: CanIBuyViewModel = viewModel(), moneyViewModel: com.developer.yunay.moneyrewise.ui.screens.money.MoneyViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val money by moneyViewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    // What the purchase does to this month's goal saving, from the money overview
    val impact = money.overview?.takeIf { state.result != null }?.let {
        com.developer.yunay.moneyrewise.data.money.MoneyEngine.purchaseImpact(state.itemCost.parseAmount(), it)
    }
    CanIBuyContent(state, viewModel::onItemName, viewModel::onItemCost, viewModel::check, onBack, impact)
}

/** What the Can I Buy screen draws for a given [state]; used by the screen and its previews. */
@Composable
fun CanIBuyContent(
    state: CanIBuyUiState,
    onItemName: (String) -> Unit,
    onItemCost: (String) -> Unit,
    onCheck: () -> Unit,
    onBack: () -> Unit,
    impact: com.developer.yunay.moneyrewise.data.money.PurchaseImpact? = null,
) {
    FormScreenLayout(
        horizontalPadding = 20.dp,
        bottomAction = { PrimaryButton(text = stringResource(R.string.canibuy_check), enabled = state.canCheck, onClick = onCheck, fontSize = 16.sp) }
    ) {
        ScreenHeader(
            title = stringResource(R.string.canibuy_title),
            subtitle = stringResource(R.string.canibuy_subtitle),
            onBack = onBack,
            titleAlign = TextAlign.End,
            subtitleAlign = if (state.result == null) TextAlign.End else TextAlign.Start,
        )
        Spacer(Modifier.height(4.dp))
        // Orange values while typing (13 Can I Buy), dark once the status is shown (13 Can I Buy2).
        val valueColor = if (state.result == null) AccentOrange else TextPrimary
        LabeledTextField(label = stringResource(R.string.field_item_name), value = state.itemName, onValueChange = onItemName, placeholder = stringResource(R.string.field_item_name_placeholder), valueColor = valueColor)
        LabeledTextField(
            label = stringResource(R.string.field_item_cost),
            value = state.itemCost,
            onValueChange = onItemCost,
            placeholder = "₹12,000",
            prefix = "₹",
            keyboardType = KeyboardType.Number,
            valueColor = valueColor,
            groupDigits = true,
        )
        AnimatedVisibility(visible = state.result != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            state.result?.let { result ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.canibuy_result_title), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    AppCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.safe_to_spend), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(12.dp))
                            Text(result.safeToSpend.toRupees(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = SafeGreen)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.after_purchase, result.afterPurchase.toRupees()),
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary,
                            textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    val (title, message, color, _) = verdictCopy(result)
                    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color)
                        Spacer(Modifier.height(8.dp))
                        Text(message, fontSize = 13.sp, color = TextPrimary)
                    }
                    if (impact != null) {
                        AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                            Text(stringResource(R.string.impact_title), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                when {
                                    impact.fromGoals <= 0 -> stringResource(R.string.impact_free, impact.fromFree.toRupees())
                                    impact.delayedGoal != null && impact.delayMonths > 0 -> androidx.compose.ui.res.pluralStringResource(
                                        R.plurals.impact_delay, impact.delayMonths, impact.fromGoals.toRupees(), impact.delayedGoal, impact.delayMonths,
                                    )
                                    else -> stringResource(R.string.impact_from_savings, impact.fromGoals.toRupees())
                                },
                                fontSize = 13.sp, lineHeight = 18.sp, color = if (impact.fromGoals > 0) InsightImpact else TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class VerdictCopy(val title: String, val message: String, val color: Color, val container: Color)

@Composable
private fun verdictCopy(r: PurchaseResult) = when (r.verdict) {
    PurchaseVerdict.GO_AHEAD -> VerdictCopy(stringResource(R.string.verdict_go), stringResource(R.string.verdict_go_message, r.upcomingBills.toRupees()), SafeGreen, SuccessContainer)
    PurchaseVerdict.WAIT -> VerdictCopy(
        stringResource(R.string.verdict_wait),
        if (r.onPhone) stringResource(R.string.verdict_wait_goals_message) else stringResource(R.string.verdict_wait_message, r.upcomingBills.toRupees()),
        WaitAmber, WarningContainer,
    )
    PurchaseVerdict.NOT_NOW -> VerdictCopy(
        stringResource(R.string.verdict_not_now),
        if (r.onPhone) stringResource(R.string.verdict_not_now_commitments_message, r.upcomingBills.toRupees()) else stringResource(R.string.verdict_not_now_message),
        InsightImpact, DangerContainer,
    )
}

@PhonePreview
@Composable
private fun CanIBuyInputPreview() = PreviewTheme {
    CanIBuyContent(CanIBuyUiState(itemName = "Headphones", itemCost = "12000"), {}, {}, {}, {})
}

@PhonePreview
@Composable
private fun CanIBuyResultPreview() = PreviewTheme {
    CanIBuyContent(
        CanIBuyUiState(
            itemName = "Headphones",
            itemCost = "12000",
            result = PurchaseResult(safeToSpend = 18_450, afterPurchase = 6_450, upcomingBills = 27_899, verdict = PurchaseVerdict.WAIT),
        ),
        {}, {}, {}, {},
    )
}
