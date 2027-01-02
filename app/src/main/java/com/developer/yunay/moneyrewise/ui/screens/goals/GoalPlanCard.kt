package com.developer.yunay.moneyrewise.ui.screens.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.money.GoalPlan
import com.developer.yunay.moneyrewise.data.money.GoalStatus
import com.developer.yunay.moneyrewise.data.money.PRIORITY_HIGH
import com.developer.yunay.moneyrewise.data.money.PRIORITY_LOW
import com.developer.yunay.moneyrewise.data.money.PRIORITY_MEDIUM
import com.developer.yunay.moneyrewise.ui.components.AmountRow
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.GoalProjectionChart
import com.developer.yunay.moneyrewise.ui.screens.money.MoneyViewModel
import com.developer.yunay.moneyrewise.ui.screens.money.goalStatusColor
import com.developer.yunay.moneyrewise.ui.screens.money.goalStatusText
import com.developer.yunay.moneyrewise.ui.screens.money.monthYear
import com.developer.yunay.moneyrewise.ui.screens.money.priorityLabel
import com.developer.yunay.moneyrewise.ui.theme.BrandOrange
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.SuccessContainer
import com.developer.yunay.moneyrewise.ui.theme.SuccessGreen
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.util.toRupees
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * The goal planner on a goal's detail screen: on track or late, what it needs each month, a chart of
 * where the current pace leads, a priority, and money to add from what is not yet assigned.
 */
@Composable
fun GoalPlanCard(goalId: Long, onAddMoney: (Long) -> Unit, viewModel: MoneyViewModel = viewModel(key = "goal-plan")) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val plan = state.overview?.goals?.firstOrNull { it.goal.id == goalId } ?: return
    GoalPlanContent(plan, onAddMoney, onPriority = { viewModel.setPriority(goalId, it) }, busy = state.isSaving)
}

@Composable
fun GoalPlanContent(p: GoalPlan, onAddMoney: (Long) -> Unit, onPriority: (Int) -> Unit, busy: Boolean = false) {
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = PaddingValues(18.dp)) {
        Text(stringResource(R.string.goalplan_title), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(goalStatusText(p), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = goalStatusColor(p.status))
        if (p.status != GoalStatus.DONE) {
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (p.neededPerMonth > 0) AmountRow(stringResource(R.string.goalplan_needed), stringResource(R.string.per_month, p.neededPerMonth.toRupees()), bold = true)
                AmountRow(stringResource(R.string.goalplan_pace), stringResource(R.string.per_month, p.pacePerMonth.toRupees()))
                p.projectedFinish?.let { AmountRow(stringResource(R.string.goalplan_finish), it.monthYear(), color = goalStatusColor(p.status)) }
            }
            val today = LocalDate.now()
            val horizon = listOfNotNull(p.goal.endDate, p.projectedFinish, p.dateWithExtra)
                .maxOrNull()?.let { ChronoUnit.MONTHS.between(today.withDayOfMonth(1), it.withDayOfMonth(1)).toInt() + 1 } ?: 12
            Spacer(Modifier.height(12.dp))
            GoalProjectionChart(
                saved = p.goal.saved, target = p.goal.target, pace = p.pacePerMonth + p.suggestedExtra, needed = p.neededPerMonth,
                months = horizon.coerceIn(2, 60), startDate = today,
                targetLabel = stringResource(R.string.goalplan_target, p.goal.target.toRupees()),
                description = goalStatusText(p),
            )
            Text(stringResource(R.string.goalplan_chart_key), fontSize = 12.sp, lineHeight = 16.sp, color = TextSecondary)

            if (p.suggestedExtra > 0) {
                Spacer(Modifier.height(12.dp))
                AppCard(Modifier.fillMaxWidth(), cornerRadius = 14.dp, containerColor = SuccessContainer, borderColor = Color(0xFFBBF7D0), contentPadding = PaddingValues(14.dp)) {
                    Text(stringResource(R.string.goalplan_can_close), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF166534))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (p.dateWithExtra == null) stringResource(R.string.goalplan_extra_on_time, p.suggestedExtra.toRupees())
                        else stringResource(R.string.goalplan_extra_later, p.suggestedExtra.toRupees(), p.dateWithExtra.monthYear()),
                        fontSize = 13.sp, lineHeight = 18.sp, color = Color(0xFF166534),
                    )
                    TextButton(onClick = { onAddMoney(p.suggestedExtra) }, contentPadding = PaddingValues(0.dp)) {
                        Text(stringResource(R.string.goalplan_add_now, p.suggestedExtra.toRupees()), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                    }
                }
            } else if (p.status == GoalStatus.BEHIND) {
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.goalplan_no_spare), fontSize = 13.sp, lineHeight = 18.sp, color = TextSecondary)
            }
        }
        if (!p.setting.isSafetyFund) {
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.goalplan_priority), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(stringResource(R.string.goalplan_priority_hint), fontSize = 12.sp, lineHeight = 16.sp, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(PRIORITY_HIGH, PRIORITY_MEDIUM, PRIORITY_LOW).forEach { level ->
                    FilterChip(
                        selected = p.setting.priority == level,
                        onClick = { if (!busy && p.setting.priority != level) onPriority(level) },
                        label = { Text(stringResource(priorityLabel(level)), fontSize = 13.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrandOrange, selectedLabelColor = Color.White),
                    )
                }
            }
        } else {
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.goalplan_safety_note), fontSize = 12.sp, lineHeight = 17.sp, color = PrimaryNavy)
        }
    }
}
