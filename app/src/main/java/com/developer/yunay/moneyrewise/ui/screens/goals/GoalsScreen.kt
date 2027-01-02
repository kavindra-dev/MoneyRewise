package com.developer.yunay.moneyrewise.ui.screens.goals

import com.developer.yunay.moneyrewise.data.money.GoalPlan
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.developer.yunay.moneyrewise.data.model.GoalType
import com.developer.yunay.moneyrewise.ui.screens.money.MoneyViewModel
import com.developer.yunay.moneyrewise.ui.screens.money.goalStatusColor
import com.developer.yunay.moneyrewise.ui.screens.money.goalStatusText
import com.developer.yunay.moneyrewise.ui.screens.money.priorityLabel
import com.developer.yunay.moneyrewise.ui.theme.SuccessContainer
import com.developer.yunay.moneyrewise.ui.theme.SuccessGreen

import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.ui.components.MessageToast
import com.developer.yunay.moneyrewise.ui.preview.PreviewData
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import com.developer.yunay.moneyrewise.ui.components.CenteredHeader
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.data.model.Goal
import com.developer.yunay.moneyrewise.ui.components.AddFab
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.BottomTab
import com.developer.yunay.moneyrewise.ui.components.MainTabScaffold
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import com.developer.yunay.moneyrewise.ui.theme.BrandOrange
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.util.toRupees
import com.developer.yunay.moneyrewise.ui.components.AddMoneyDialog
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable

/** Figma "11 Savings Goals". */
@Composable
fun GoalsScreen(
    onTabSelected: (BottomTab) -> Unit,
    onAddGoal: () -> Unit,
    onOpenGoal: (Long) -> Unit = {},
    viewModel: GoalsViewModel = viewModel(),
    moneyViewModel: MoneyViewModel = viewModel(),
) {
    val money by moneyViewModel.uiState.collectAsStateWithLifecycle()
    val plans = money.overview?.goals.orEmpty().associateBy { it.goal.id }
    val safetyName = stringResource(R.string.safety_name)
    val safetyTarget = MoneyViewModel.safetyFundTarget(money)
    val hasSafety = money.overview?.goals?.any { it.setting.isSafetyFund } == true
    val monthState by viewModel.monthState.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val addingTo by viewModel.addingTo.collectAsStateWithLifecycle()
    ErrorToast(error, viewModel::errorShown)
    MessageToast(message, viewModel::messageShown)
    GoalsContent(
        monthState.goals.map { it.goal }, onTabSelected, onAddGoal, onOpenGoal, addingTo = addingTo, onAddMoney = viewModel::addMoney, plans = plans,
        added = monthState.goals.associate { it.goal.id to it.addedInMonth },
        pastMonth = if (monthState.isThisMonth) null else com.developer.yunay.moneyrewise.ui.screens.spending.monthLabel(monthState.month),
        loadingMonth = monthState.isLoading && !monthState.isThisMonth,
        monthFilter = {
            com.developer.yunay.moneyrewise.ui.screens.spending.MonthFilter(
                monthState.month, monthState.canGoBack, monthState.isThisMonth,
                viewModel::previousMonth, viewModel::nextMonth, viewModel::thisMonth,
            )
        },
        safetyCard = if (monthState.isThisMonth && money.overview != null && !hasSafety && safetyTarget != null) ({
            SafetyFundCard(safetyTarget, busy = money.isSaving, onCreate = { moneyViewModel.createSafetyFund(safetyName) })
        }) else null,
    )
}

/** What the Goals screen draws for a list of [goals]; used by the screen and its previews. */
@Composable
fun GoalsContent(
    goals: List<Goal>,
    onTabSelected: (BottomTab) -> Unit,
    onAddGoal: () -> Unit,
    onOpenGoal: (Long) -> Unit = {},
    /** Goal whose "Add money" is being saved, or null. */
    addingTo: Long? = null,
    /** (goal, amount, onDone): adds money to the goal, then onDone closes the dialog. */
    onAddMoney: (Goal, Long, () -> Unit) -> Unit = { _, _, _ -> },
    /** The goal planner's view of each goal, by id (status line, priority). */
    plans: Map<Long, GoalPlan> = emptyMap(),
    /** "Start a safety fund" while the user has none. */
    safetyCard: (@Composable () -> Unit)? = null,
    /** Money added to each goal (by id) in the month shown. */
    added: Map<Long, Long> = emptyMap(),
    /** "November 2026" when an earlier month is shown (totals as at its end, no "Add money"); null for this month. */
    pastMonth: String? = null,
    /** The contribution history for an earlier month is still loading. */
    loadingMonth: Boolean = false,
    /** "‹ Month ›" under the header. */
    monthFilter: (@Composable () -> Unit)? = null,
) {
    // The goal the "Add money" dialog is open for; kept by id so a refreshed list still finds it
    var addMoneyFor by rememberSaveable { mutableStateOf<Long?>(null) }
    MainTabScaffold(
        selectedTab = BottomTab.Goals,
        onTabSelected = onTabSelected,
        horizontalPadding = 28.dp,
        floatingAction = { AddFab(onClick = onAddGoal, contentDescription = stringResource(R.string.goals_add)) },
    ) {
        CenteredHeader(stringResource(R.string.goals_title), stringResource(R.string.goals_subtitle))
        Spacer(Modifier.height(2.dp))
        monthFilter?.invoke()
        safetyCard?.invoke()
        when {
            loadingMonth && goals.isEmpty() -> Text(stringResource(R.string.loading), fontSize = 14.sp, color = TextSecondary)
            goals.isEmpty() && pastMonth != null -> Text(stringResource(R.string.goals_empty_month, pastMonth), fontSize = 14.sp, color = TextSecondary)
            goals.isEmpty() -> Text(stringResource(R.string.goals_empty), fontSize = 14.sp, color = TextSecondary)
        }
        // One expandable section per goal type (Saving, Investment, Plans); inside, the safety fund first, then by priority
        goalSections(goals).forEach { (type, list) ->
            var open by rememberSaveable(type) { mutableStateOf(true) }
            GoalSectionHeader(type, list, open, onToggle = { open = !open })
            AnimatedVisibility(visible = open, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    list.sortedBy { g -> plans[g.id]?.let { if (it.setting.isSafetyFund) 0 else it.setting.priority } ?: 2 }
                        .forEach { g -> GoalCard(
                            g, plans[g.id], added[g.id] ?: 0, pastMonth, onClick = { onOpenGoal(g.id) },
                            onAddMoney = if (pastMonth == null) ({ addMoneyFor = g.id }) else null,
                        )
                    }
                }
            }
        }
    }

    goals.firstOrNull { it.id == addMoneyFor }?.let { g ->
        val busy = addingTo == g.id
        AddMoneyDialog(
            goalName = g.name,
            remaining = (g.target - g.saved).coerceAtLeast(0),
            isBusy = busy,
            onDismiss = { if (!busy) addMoneyFor = null },
            onConfirm = { amount -> onAddMoney(g, amount) { addMoneyFor = null } },
        )
    }
}

/**
 * Goals grouped by type, in the order Saving, Investment, Plans; a type with no goals is left out.
 * Goals saved without a type (older goals) go under Plans.
 */
internal fun goalSections(goals: List<Goal>): List<Pair<GoalType, List<Goal>>> {
    val byType = goals.groupBy { g -> GoalType.entries.firstOrNull { it.apiValue == g.goalType } ?: GoalType.NewGoal }
    return GoalType.entries.mapNotNull { t -> byType[t]?.takeIf { it.isNotEmpty() }?.let { t to it } }
}

/** A section's title row: type, number of goals, saved of target and an arrow; tapping it shows or hides the goals. */
@Composable
private fun GoalSectionHeader(type: GoalType, goals: List<Goal>, open: Boolean, onToggle: () -> Unit) {
    val title = stringResource(type.label)
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(200), label = "chevron")
    val action = stringResource(if (open) R.string.section_hide else R.string.section_show, title)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClickLabel = action, onClick = onToggle)
            .semantics { stateDescription = action }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp)).background(BorderLight).padding(horizontal = 8.dp, vertical = 1.dp),
                ) { Text("${goals.size}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary) }
            }
            Text(
                stringResource(R.string.goal_progress, goals.sumOf { it.saved }.toRupees(), goals.sumOf { it.target }.toRupees()),
                fontSize = 13.sp, color = TextSecondary,
            )
        }
        Text("⌄", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.rotate(turn))
    }
}

@Composable
private fun GoalCard(goal: Goal, plan: GoalPlan?, added: Long, pastMonth: String?, onClick: () -> Unit, onAddMoney: (() -> Unit)?) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val progress by animateFloatAsState(if (started) goal.progress else 0f, tween(800), label = "goal")

    AppCard(
        Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(start = 18.dp, end = 26.dp, top = 16.dp, bottom = 16.dp),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(goal.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                if (plan != null) {
                    Text(
                        if (plan.setting.isSafetyFund) stringResource(R.string.safety_badge) else stringResource(R.string.priority_line, stringResource(priorityLabel(plan.setting.priority))),
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (plan.setting.isSafetyFund) SuccessGreen else TextSecondary,
                    )
                }
                Text(stringResource(R.string.goal_progress, goal.saved.toRupees(), goal.target.toRupees()), fontSize = 15.sp, color = TextSecondary)
                if (added > 0) {
                    Text(
                        if (pastMonth == null) stringResource(R.string.goal_added_this_month, added.toRupees())
                        else stringResource(R.string.goal_added_in_month, added.toRupees(), pastMonth),
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SuccessGreen,
                    )
                }
            }
            Text("${(goal.progress * 100).toInt()}%", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
        }
        Spacer(Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = BrandOrange,
            trackColor = BorderLight,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Spacer(Modifier.height(6.dp))
        // The planner's status is about today, so it only shows for this month
        if (plan != null && pastMonth == null) {
            Text(goalStatusText(plan), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = goalStatusColor(plan.status))
        }
        if (onAddMoney != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onAddMoney, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                    Text(stringResource(R.string.goal_add_money), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                }
            }
        }
    }
}

/** "Start a safety fund": three months of essential costs, the first thing the goal planner fills. */
@Composable
private fun SafetyFundCard(target: Long, busy: Boolean, onCreate: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, containerColor = SuccessContainer, borderColor = androidx.compose.ui.graphics.Color(0xFFBBF7D0)) {
        Text(stringResource(R.string.safety_card_title), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color(0xFF166534))
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.safety_card_text, target.toRupees()), fontSize = 13.sp, lineHeight = 18.sp, color = androidx.compose.ui.graphics.Color(0xFF166534))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onCreate, enabled = !busy) {
                Text(stringResource(R.string.safety_card_action), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
            }
        }
    }
}

@PhonePreview
@Composable
private fun GoalsPreview() = PreviewTheme { GoalsContent(PreviewData.goals, {}, {}) }
