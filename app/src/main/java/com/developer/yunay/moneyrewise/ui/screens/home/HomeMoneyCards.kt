package com.developer.yunay.moneyrewise.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.money.MoneyOverview
import com.developer.yunay.moneyrewise.data.money.SliceKind
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.DonutSlice
import com.developer.yunay.moneyrewise.ui.components.LegendRow
import com.developer.yunay.moneyrewise.ui.components.RingChart
import com.developer.yunay.moneyrewise.ui.components.scoreColor
import com.developer.yunay.moneyrewise.ui.screens.money.HeadsUpCard
import com.developer.yunay.moneyrewise.ui.screens.money.SafeToSpendCard
import com.developer.yunay.moneyrewise.ui.screens.money.color
import com.developer.yunay.moneyrewise.ui.screens.money.label
import com.developer.yunay.moneyrewise.ui.screens.money.explain
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.withStyle
import com.developer.yunay.moneyrewise.ui.theme.DangerRed
import com.developer.yunay.moneyrewise.ui.theme.InsightAction
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.util.toRupees

/** What Home adds on top: safe to spend, the cash heads-up, the money circle, money score and net worth. */
@Composable
fun HomeMoneyCards(
    o: MoneyOverview,
    onOpenForecast: () -> Unit,
    onOpenScore: () -> Unit,
    onOpenMyMoney: () -> Unit,
    onOpenGoals: () -> Unit,
) {
    SafeToSpendCard(o.safe, onClick = onOpenForecast)
    HeadsUpCard(o.forecast, o.safe, onOpen = onOpenForecast)
    MoneyCircleCard(o, onOpenGoals)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AppCard(Modifier.weight(1f), cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp), onClick = onOpenScore) {
            Text(stringResource(R.string.score_title), fontSize = 13.sp, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${o.score.total}", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = scoreColor(o.score.total))
                Text(" /100", fontSize = 13.sp, color = TextSecondary)
            }
        }
        AppCard(Modifier.weight(1f), cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp), onClick = onOpenMyMoney) {
            Text(stringResource(R.string.networth_title), fontSize = 13.sp, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            Text(o.netWorth.total.toRupees(), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = if (o.netWorth.total < 0) DangerRed else TextPrimary, maxLines = 1)
        }
    }
}

/** The month's income as a ring: must pay, everyday, safety fund, goals, investing and what is not yet assigned. */
@Composable
private fun MoneyCircleCard(o: MoneyOverview, onOpenGoals: () -> Unit) {
    val c = o.circle
    if (c.income <= 0) return
    AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp), onClick = onOpenGoals) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.circle_title), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
            Text(c.income.toRupees(), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val shown = c.slices.filter { it.value > 0 }
            val free = c.unassigned
            val pct = if (c.income > 0) (maxOf(0L, free) * 100 / c.income) else 0
            RingChart(
                slices = shown.map { (k, v) -> DonutSlice(v.toFloat(), k.color()) },
                description = stringResource(R.string.circle_description, c.income.toRupees()),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.circle_free), fontSize = 11.sp, color = TextSecondary)
                    Text(if (free < 0) "−" else "$pct%", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = if (free < 0) DangerRed else TextPrimary)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                SliceKind.entries.forEach { k ->
                    val v = c.slices[k] ?: 0
                    if (v != 0L || k == SliceKind.UNASSIGNED) {
                        LegendRow(stringResource(k.label()), v.toRupees(), k.color(), bold = k == SliceKind.UNASSIGNED)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        val free = c.unassigned
        Text(
            when {
                free < 0 -> stringResource(R.string.circle_over, (-free).toRupees())
                o.goals.any { it.suggestedExtra > 0 } -> stringResource(R.string.circle_suggest, o.goals.sumOf { it.suggestedExtra }.toRupees())
                free > 0 -> stringResource(R.string.circle_free_hint, free.toRupees())
                else -> stringResource(R.string.circle_all_assigned)
            },
            fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = if (free < 0) DangerRed else InsightAction,
        )
        // "What do these mean?": one line per slice shown, so labels like "Left over" explain themselves
        var explain by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
        Text(
            stringResource(if (explain) R.string.circle_explain_hide else R.string.circle_explain_show),
            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary,
            modifier = Modifier.padding(top = 6.dp)
                .clickable(role = androidx.compose.ui.semantics.Role.Button) { explain = !explain }
                .padding(vertical = 6.dp),
        )
        androidx.compose.animation.AnimatedVisibility(visible = explain) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SliceKind.entries.filter { k -> (c.slices[k] ?: 0) != 0L || k == SliceKind.UNASSIGNED }.forEach { k ->
                    Text(
                        androidx.compose.ui.text.buildAnnotatedString {
                            withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = TextPrimary)) { append(stringResource(k.label())) }
                            append(": ")
                            append(stringResource(k.explain()))
                        },
                        fontSize = 12.sp, lineHeight = 17.sp, color = TextSecondary,
                    )
                }
            }
        }
    }
}
