package com.developer.yunay.moneyrewise.ui.screens.money

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.money.CashFix
import com.developer.yunay.moneyrewise.data.money.EventKind
import com.developer.yunay.moneyrewise.data.money.ForecastEvent
import com.developer.yunay.moneyrewise.data.money.GoalPlan
import com.developer.yunay.moneyrewise.data.money.GoalStatus
import com.developer.yunay.moneyrewise.data.money.PRIORITY_HIGH
import com.developer.yunay.moneyrewise.data.money.PRIORITY_LOW
import com.developer.yunay.moneyrewise.data.money.ScoreKind
import com.developer.yunay.moneyrewise.data.money.ScorePart
import com.developer.yunay.moneyrewise.data.money.SliceKind
import com.developer.yunay.moneyrewise.ui.theme.BrandOrange
import com.developer.yunay.moneyrewise.ui.theme.ChartSaving
import com.developer.yunay.moneyrewise.ui.theme.ChartSpending
import com.developer.yunay.moneyrewise.ui.theme.DangerRed
import com.developer.yunay.moneyrewise.ui.theme.PlanEssentials
import com.developer.yunay.moneyrewise.ui.theme.SuccessGreen
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.ui.theme.WarningAmber
import com.developer.yunay.moneyrewise.util.toRupees
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val UnassignedGrey = Color(0xFFCBD5E1)

fun SliceKind.color(): Color = when (this) {
    SliceKind.MUST_PAY -> PlanEssentials
    SliceKind.EVERYDAY -> ChartSpending
    SliceKind.SAFETY -> SuccessGreen
    SliceKind.GOALS -> BrandOrange
    SliceKind.INVESTING -> ChartSaving
    SliceKind.UNASSIGNED -> UnassignedGrey
}

@StringRes
fun SliceKind.label(): Int = when (this) {
    SliceKind.MUST_PAY -> R.string.slice_must_pay
    SliceKind.EVERYDAY -> R.string.slice_everyday
    SliceKind.SAFETY -> R.string.slice_safety
    SliceKind.GOALS -> R.string.slice_goals
    SliceKind.INVESTING -> R.string.slice_investing
    SliceKind.UNASSIGNED -> R.string.slice_unassigned
}

/** One line on what a slice of the money circle is made of. */
@StringRes
fun SliceKind.explain(): Int = when (this) {
    SliceKind.MUST_PAY -> R.string.slice_must_pay_explain
    SliceKind.EVERYDAY -> R.string.slice_everyday_explain
    SliceKind.SAFETY -> R.string.slice_safety_explain
    SliceKind.GOALS -> R.string.slice_goals_explain
    SliceKind.INVESTING -> R.string.slice_investing_explain
    SliceKind.UNASSIGNED -> R.string.slice_unassigned_explain
}

/** "Salary", "Rent · Bill", "Index fund · SIP" */
@Composable
fun eventLabel(e: ForecastEvent): String {
    val kind = stringResource(
        when (e.kind) {
            EventKind.INCOME -> R.string.event_income
            EventKind.BILL -> R.string.event_bill
            EventKind.REPEAT -> R.string.event_repeat
            EventKind.SIP -> R.string.event_sip
            EventKind.EMI -> R.string.event_emi
        }
    )
    return if (e.name.isBlank()) kind else "${e.name} · $kind"
}

@Composable
fun fixText(f: CashFix): String = when (f) {
    is CashFix.SkipGoal -> stringResource(R.string.fix_skip_goal, f.amount.toRupees(), f.goalName)
    is CashFix.UseCushion -> stringResource(R.string.fix_use_cushion, f.amount.toRupees())
    is CashFix.StillShort -> stringResource(R.string.fix_still_short, f.amount.toRupees())
}

private val monthYear = DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())
private val dayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
private val weekdayDayMonth = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())

fun LocalDate.monthYear(): String = format(monthYear)
fun LocalDate.dayMonth(): String = format(dayMonth)
fun LocalDate.weekdayDayMonth(): String = format(weekdayDayMonth)

/** One line on a goal: "On track", "4 months late at this pace" … */
@Composable
fun goalStatusText(p: GoalPlan): String = when (p.status) {
    GoalStatus.DONE -> stringResource(R.string.goal_status_done)
    GoalStatus.ON_TRACK -> stringResource(R.string.goal_status_on_track)
    GoalStatus.BEHIND -> pluralStringResource(R.plurals.goal_status_behind, p.monthsLate, p.monthsLate)
    GoalStatus.NOT_STARTED -> stringResource(R.string.goal_status_not_started, p.neededPerMonth.toRupees())
    GoalStatus.NO_DATE -> stringResource(R.string.goal_status_no_date)
}

fun goalStatusColor(s: GoalStatus): Color = when (s) {
    GoalStatus.DONE, GoalStatus.ON_TRACK -> SuccessGreen
    GoalStatus.BEHIND -> DangerRed
    GoalStatus.NOT_STARTED -> WarningAmber
    GoalStatus.NO_DATE -> TextSecondary
}

@StringRes
fun priorityLabel(p: Int): Int = when (p) {
    PRIORITY_HIGH -> R.string.priority_high
    PRIORITY_LOW -> R.string.priority_low
    else -> R.string.priority_medium
}

@StringRes
fun ScoreKind.title(): Int = when (this) {
    ScoreKind.SAVING -> R.string.score_saving
    ScoreKind.SAFETY -> R.string.score_safety
    ScoreKind.BILLS -> R.string.score_bills
    ScoreKind.BUDGET -> R.string.score_budget
    ScoreKind.DEBT -> R.string.score_debt
}

/** What the part measured, e.g. "18% of your income saved this month". */
@Composable
fun scoreDetail(p: ScorePart): String = when (p.kind) {
    ScoreKind.SAVING -> stringResource(R.string.score_saving_detail, p.value)
    ScoreKind.SAFETY -> stringResource(R.string.score_safety_detail, String.format(Locale.getDefault(), "%.1f", p.value / 10.0))
    ScoreKind.BILLS -> if (p.value == 0L) stringResource(R.string.score_bills_none) else pluralStringResource(R.plurals.score_bills_detail, p.value.toInt(), p.value.toInt())
    ScoreKind.BUDGET -> stringResource(R.string.score_budget_detail, p.value)
    ScoreKind.DEBT -> stringResource(R.string.score_debt_detail, p.value)
}

/** What to do to raise a part that is below 75. */
@StringRes
fun ScoreKind.tip(): Int = when (this) {
    ScoreKind.SAVING -> R.string.score_saving_tip
    ScoreKind.SAFETY -> R.string.score_safety_tip
    ScoreKind.BILLS -> R.string.score_bills_tip
    ScoreKind.BUDGET -> R.string.score_budget_tip
    ScoreKind.DEBT -> R.string.score_debt_tip
}

/** Options of the "Type" field on the My money forms: API value to label. */
val incomeKinds = listOf(
    "salary" to R.string.income_salary, "freelance" to R.string.income_freelance, "business" to R.string.income_business,
    "rent" to R.string.income_rent, "interest" to R.string.income_interest, "other" to R.string.kind_other,
)
val investmentKinds = listOf(
    "sip" to R.string.inv_sip, "mutual_fund" to R.string.inv_mutual_fund, "stocks" to R.string.inv_stocks, "fd" to R.string.inv_fd,
    "rd" to R.string.inv_rd, "ppf" to R.string.inv_ppf, "gold" to R.string.inv_gold, "other" to R.string.kind_other,
)
val loanKinds = listOf(
    "home" to R.string.loan_home, "car" to R.string.loan_car, "bike" to R.string.loan_bike, "personal" to R.string.loan_personal,
    "education" to R.string.loan_education, "credit_card" to R.string.loan_credit_card, "other" to R.string.kind_other,
)
val accountKinds = listOf("bank" to R.string.account_bank, "cash" to R.string.account_cash, "wallet" to R.string.account_wallet)

@StringRes
fun kindLabel(list: List<Pair<String, Int>>, value: String): Int = list.firstOrNull { it.first == value }?.second ?: R.string.kind_other
