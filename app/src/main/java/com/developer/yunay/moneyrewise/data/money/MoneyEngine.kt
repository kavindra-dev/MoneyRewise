package com.developer.yunay.moneyrewise.data.money

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToLong

// ---- Results -----------------------------------------------------------------------------------

enum class EventKind { INCOME, BILL, REPEAT, SIP, EMI }

data class ForecastEvent(val kind: EventKind, val name: String, val amount: Long)

data class ForecastDay(val date: LocalDate, val balance: Long, val events: List<ForecastEvent>)

data class Forecast(
    val days: List<ForecastDay>,
    /** Everyday spending taken out each day. */
    val dailySpend: Long,
    /** True when [dailySpend] is this month's real pace, false when it comes from the plan. */
    val dailyFromPace: Boolean,
    val cushion: Long,
    val lowest: ForecastDay,
    val firstBelowCushion: LocalDate?,
    val firstBelowZero: LocalDate?,
)

sealed interface CashFix {
    /** Save [amount] less for this goal until payday. */
    data class SkipGoal(val goalName: String, val amount: Long) : CashFix
    data class UseCushion(val amount: Long) : CashFix
    /** Still this much short with no goal money and no cushion left. */
    data class StillShort(val amount: Long) : CashFix
}

data class SafeToSpend(
    val cashNow: Long,
    /** Next day money comes in, or null with no income set. */
    val nextIncome: LocalDate?,
    /** Days from today up to (not including) [nextIncome]; at least 1. */
    val days: Int,
    /** Bills, repeating spends, SIPs and EMIs due before then. */
    val committed: Long,
    /** This month's goal saving not done yet. */
    val goalReserve: Long,
    val cushion: Long,
    val freeToUse: Long,
    val perDay: Long,
    val fixes: List<CashFix>,
)

enum class SliceKind { MUST_PAY, EVERYDAY, SAFETY, GOALS, INVESTING, UNASSIGNED }

data class MoneyCircle(val income: Long, val slices: Map<SliceKind, Long>) {
    /** Negative when the month's commitments are more than the income. */
    val unassigned: Long get() = slices[SliceKind.UNASSIGNED] ?: 0
}

enum class GoalStatus { DONE, ON_TRACK, BEHIND, NOT_STARTED, NO_DATE }

data class GoalPlan(
    val goal: GoalInput,
    val setting: GoalSetting,
    val remaining: Long,
    /** Months left to the end date (at least 1), or null with no end date. */
    val monthsLeft: Int?,
    /** What to save each month to finish on time (0 with no end date). */
    val neededPerMonth: Long,
    /** Average of the last three months. */
    val pacePerMonth: Long,
    val projectedFinish: LocalDate?,
    val monthsLate: Int,
    val status: GoalStatus,
    /** Unassigned money the planner suggests adding each month. */
    val suggestedExtra: Long,
    /** When it would finish with the current pace plus [suggestedExtra], if that is still late. */
    val dateWithExtra: LocalDate?,
)

data class NetWorth(
    val cash: Long,
    val goals: Long,
    val investments: Long,
    /** Savings from the financial plan, counted only while no investments are listed. */
    val otherSavings: Long,
    val debts: Long,
) {
    val total: Long get() = cash + goals + investments + otherSavings - debts
}

enum class ScoreKind { SAVING, SAFETY, BILLS, BUDGET, DEBT }

/** [value] is what the part measures: % saved, months covered ×10, bills overdue, % of budget used, EMI % of income. */
data class ScorePart(val kind: ScoreKind, val score: Int, val value: Long)

data class MoneyScore(val total: Int, val parts: List<ScorePart>)

data class MoneyOverview(
    val cashNow: Long,
    val incomes: List<IncomeSource>,
    val forecast: Forecast,
    val safe: SafeToSpend,
    val circle: MoneyCircle,
    val goals: List<GoalPlan>,
    val netWorth: NetWorth,
    val score: MoneyScore,
    val investmentsNow: Map<Long, Long>,
    val loansNow: Map<Long, LoanNow>,
)

data class LoanNow(val outstanding: Long, val monthsLeft: Int?)

data class EmiResult(val emi: Long, val totalInterest: Long, val totalPaid: Long)

// ---- Engine ------------------------------------------------------------------------------------

/**
 * All of the app's money maths in one place, with no Android or network code, so it can be unit tested.
 * Amounts are whole rupees. "Today" is passed in.
 */
object MoneyEngine {

    const val FORECAST_DAYS = 30

    fun overview(
        data: MoneyData,
        plan: PlanInput,
        bills: List<BillDue>,
        repeats: List<RepeatSpend>,
        goals: List<GoalInput>,
        today: LocalDate,
    ): MoneyOverview {
        val incomes = effectiveIncomes(data)
        val cash = cashNow(data, incomes, today)
        val circle = circle(incomes, plan, bills, repeats, data, goals, today)
        val goalPlans = goalPlans(goals, data, circle.unassigned, today)
        val cushion = cushion(data, circle.income)
        val forecast = forecast(cash, incomes, bills, repeats, data, plan, cushion, today)
        val safe = safeToSpend(cash, incomes, bills, repeats, data, plan, goalPlans, cushion, today)
        val invNow = data.investments.associate { it.id to investmentValue(it, today) }
        val loanNow = data.loans.associate { it.id to loanNow(it, today) }
        val worth = NetWorth(
            cash = cash,
            goals = goals.sumOf { it.saved },
            investments = invNow.values.sum(),
            otherSavings = if (data.investments.isEmpty()) plan.existingSavings else 0,
            debts = if (data.loans.isEmpty()) plan.existingDebt else loanNow.values.sumOf { it.outstanding },
        )
        val score = score(plan, circle, goalPlans, bills, data, today)
        return MoneyOverview(cash, incomes, forecast, safe, circle, goalPlans, worth, score, invNow, loanNow)
    }

    /** Income sources, or the plan's salary when none are listed yet. */
    fun effectiveIncomes(data: MoneyData): List<IncomeSource> {
        val active = data.incomes.filter { it.active && it.amount > 0 }
        if (active.isNotEmpty()) return active
        return if (data.salary > 0) listOf(IncomeSource(0, "", "salary", data.salary, data.salaryDay)) else emptyList()
    }

    /** The day [day] falls on in [month], or its last day in shorter months. */
    fun dayIn(month: YearMonth, day: Int): LocalDate = month.atDay(day.coerceIn(1, month.lengthOfMonth()))

    /** Dates after [from] and up to [to] (both exclusive/inclusive) that fall on [day] of a month. */
    fun occurrences(day: Int, from: LocalDate, to: LocalDate): List<LocalDate> {
        if (!to.isAfter(from)) return emptyList()
        val out = mutableListOf<LocalDate>()
        var m = YearMonth.from(from)
        val last = YearMonth.from(to)
        while (!m.isAfter(last)) {
            val d = dayIn(m, day)
            if (d.isAfter(from) && !d.isAfter(to)) out += d
            m = m.plusMonths(1)
        }
        return out
    }

    /** Cash in hand: the balances entered, then every income, spend, goal saving, bill, SIP and EMI since. */
    fun cashNow(data: MoneyData, incomes: List<IncomeSource>, today: LocalDate): Long {
        val from = data.balanceDay
        val incomeIn = incomes.sumOf { it.amount * occurrences(it.dayOfMonth, from, today).size }
        val sipOut = data.investments.sumOf { i -> i.sipDays(from, today).size * i.monthlyAmount }
        val emiOut = data.loans.sumOf { l -> emiDates(l, from, today).size * l.emi }
        return data.openingBalance + incomeIn - data.spentSince - data.goalSavedSince - data.billsPaidSince - sipOut - emiOut
    }

    /** The least cash to keep: the user's own figure, or 10% of monthly income rounded to ₹500 (at least ₹1,000). */
    fun cushion(data: MoneyData, monthlyIncome: Long): Long {
        data.cushion?.let { return it }
        if (monthlyIncome <= 0) return 0
        return maxOf(1_000L, (monthlyIncome / 10 / 500.0).roundToLong() * 500)
    }

    fun nextIncome(incomes: List<IncomeSource>, today: LocalDate): LocalDate? =
        incomes.mapNotNull { occurrences(it.dayOfMonth, today, today.plusMonths(2)).firstOrNull() }.minOrNull()

    /** Everyday spending a day: this month's real pace after a week of data, else the plan's budget. */
    fun dailySpend(plan: PlanInput, repeats: List<RepeatSpend>, today: LocalDate): Pair<Long, Boolean> {
        val repeatMonthly = repeats.sumOf { it.amount }
        val planDaily = maxOf(0L, plan.essentialsTarget + plan.bufferTarget - repeatMonthly) / 30
        val day = today.dayOfMonth
        val repeatsSoFar = repeats.filter { it.dayOfMonth <= day }.sumOf { it.amount }
        val actualDaily = maxOf(0L, plan.spentThisMonth - repeatsSoFar) / day
        val usePace = actualDaily > 0 && (day >= 7 || planDaily == 0L)
        return if (usePace) actualDaily to true else planDaily to false
    }

    fun forecast(
        cashNow: Long,
        incomes: List<IncomeSource>,
        bills: List<BillDue>,
        repeats: List<RepeatSpend>,
        data: MoneyData,
        plan: PlanInput,
        cushion: Long,
        today: LocalDate,
        horizon: Int = FORECAST_DAYS,
    ): Forecast {
        val end = today.plusDays(horizon.toLong())
        val events = mutableMapOf<LocalDate, MutableList<ForecastEvent>>()
        fun add(d: LocalDate, e: ForecastEvent) { events.getOrPut(if (d.isBefore(today)) today else d) { mutableListOf() } += e }

        incomes.forEach { s -> occurrences(s.dayOfMonth, today, end).forEach { add(it, ForecastEvent(EventKind.INCOME, s.name, s.amount)) } }
        bills.forEach { b -> billDates(b, end).forEach { add(it, ForecastEvent(EventKind.BILL, b.name, -b.amount)) } }
        repeats.forEach { r -> repeatDates(r, today, end).forEach { add(it, ForecastEvent(EventKind.REPEAT, r.name, -r.amount)) } }
        data.investments.forEach { i -> i.sipDays(today, end).forEach { add(it, ForecastEvent(EventKind.SIP, i.name, -i.monthlyAmount)) } }
        data.loans.forEach { l -> emiDates(l, today, end).forEach { add(it, ForecastEvent(EventKind.EMI, l.name, -l.emi)) } }

        val (daily, fromPace) = dailySpend(plan, repeats, today)
        var balance = cashNow
        val days = (0..horizon).map { i ->
            val d = today.plusDays(i.toLong())
            if (i > 0) balance -= daily
            val ev = events[d].orEmpty().sortedByDescending { it.amount }
            balance += ev.sumOf { it.amount }
            ForecastDay(d, balance, ev)
        }
        return Forecast(
            days = days,
            dailySpend = daily,
            dailyFromPace = fromPace,
            cushion = cushion,
            lowest = days.minBy { it.balance },
            firstBelowCushion = days.firstOrNull { it.balance < cushion }?.date,
            firstBelowZero = days.firstOrNull { it.balance < 0 }?.date,
        )
    }

    fun safeToSpend(
        cashNow: Long,
        incomes: List<IncomeSource>,
        bills: List<BillDue>,
        repeats: List<RepeatSpend>,
        data: MoneyData,
        plan: PlanInput,
        goals: List<GoalPlan>,
        cushion: Long,
        today: LocalDate,
    ): SafeToSpend {
        val next = nextIncome(incomes, today)
        // Up to the day before the next income; with none, to the end of the month
        val last = next?.minusDays(1) ?: YearMonth.from(today).atEndOfMonth()
        val days = (ChronoUnit.DAYS.between(today, last) + 1).toInt().coerceAtLeast(1)
        val committed = bills.sumOf { b -> billDates(b, last).size * b.amount } +
            repeats.sumOf { r -> repeatDates(r, today, last).size * r.amount } +
            data.investments.sumOf { i -> i.sipDays(today, last).size * i.monthlyAmount } +
            data.loans.sumOf { l -> emiDates(l, today, last).size * l.emi }

        val needs = goals.filter { it.status != GoalStatus.DONE && it.neededPerMonth > 0 }
        val needTotal = needs.sumOf { it.neededPerMonth }
        val reserve = maxOf(0L, needTotal - plan.goalSavedThisMonth)
        val free = cashNow - committed - reserve - cushion
        val perDay = if (free > 0) free / days else 0

        val fixes = mutableListOf<CashFix>()
        if (free < 0) {
            var short = -free
            // Goal saving first, lowest priority and latest date first, the safety fund last
            val order = needs.sortedWith(
                compareBy<GoalPlan> { it.setting.isSafetyFund }
                    .thenByDescending { it.setting.priority }
                    .thenByDescending { it.goal.endDate ?: LocalDate.MAX },
            )
            for (g in order) {
                if (short <= 0) break
                val share = if (needTotal > 0) g.neededPerMonth * reserve / needTotal else 0
                val take = minOf(share, short)
                if (take > 0) { fixes += CashFix.SkipGoal(g.goal.name, take); short -= take }
            }
            if (short > 0 && cushion > 0) {
                val take = minOf(cushion, short)
                fixes += CashFix.UseCushion(take)
                short -= take
            }
            if (short > 0) fixes += CashFix.StillShort(short)
        }
        return SafeToSpend(cashNow, next, days, committed, reserve, cushion, free, perDay, fixes)
    }

    /** How a month's income is meant to be used. */
    fun circle(
        incomes: List<IncomeSource>,
        plan: PlanInput,
        bills: List<BillDue>,
        repeats: List<RepeatSpend>,
        data: MoneyData,
        goals: List<GoalInput>,
        today: LocalDate,
    ): MoneyCircle {
        val income = incomes.sumOf { it.amount }
        val monthEnd = YearMonth.from(today).atEndOfMonth()
        val billsMonthly = bills.filter { it.monthly }.sumOf { it.amount } +
            bills.filter { !it.monthly && !it.dueDate.isAfter(monthEnd) }.sumOf { it.amount }
        val emis = data.loans.filter { loanNow(it, today).outstanding > 0 }.sumOf { it.emi }
        val mustPay = billsMonthly + repeats.sumOf { it.amount } + emis
        val everyday = maxOf(0L, plan.essentialsTarget + plan.bufferTarget - mustPay)
        val investing = data.investments.filter { it.isSipRunning(today) }.sumOf { it.monthlyAmount }
        var safety = 0L
        var goalNeed = 0L
        goals.forEach { g ->
            val need = monthlyNeed(g, today)
            if (data.goalSettings[g.id]?.isSafetyFund == true) safety += need else goalNeed += need
        }
        val unassigned = income - mustPay - everyday - investing - safety - goalNeed
        return MoneyCircle(
            income,
            linkedMapOf(
                SliceKind.MUST_PAY to mustPay, SliceKind.EVERYDAY to everyday, SliceKind.SAFETY to safety,
                SliceKind.GOALS to goalNeed, SliceKind.INVESTING to investing, SliceKind.UNASSIGNED to unassigned,
            ),
        )
    }

    /** Months from [today] to [end], rounded up, at least 1 (the same rule as the API's monthly_needed). */
    fun monthsUntil(end: LocalDate, today: LocalDate): Int =
        ceil(ChronoUnit.DAYS.between(today, end) / 30.44).toInt().coerceAtLeast(1)

    fun monthlyNeed(g: GoalInput, today: LocalDate): Long {
        val remaining = maxOf(0L, g.target - g.saved)
        val end = g.endDate ?: return 0
        if (remaining == 0L) return 0
        return ceil(remaining.toDouble() / monthsUntil(end, today)).toLong()
    }

    /** Each goal's status, with unassigned money shared out by priority to goals that are behind. */
    fun goalPlans(goals: List<GoalInput>, data: MoneyData, unassigned: Long, today: LocalDate): List<GoalPlan> {
        val base = goals.map { g ->
            val setting = data.goalSettings[g.id] ?: GoalSetting()
            val remaining = maxOf(0L, g.target - g.saved)
            val pace = (data.goalPace90[g.id] ?: 0) / 3
            val need = monthlyNeed(g, today)
            val months = g.endDate?.let { monthsUntil(it, today) }
            val finish = when {
                remaining == 0L -> today
                pace > 0 -> today.plusMonths(ceil(remaining.toDouble() / pace).toLong())
                else -> null
            }
            val late = if (g.endDate != null && finish != null && finish.isAfter(g.endDate))
                ChronoUnit.MONTHS.between(YearMonth.from(g.endDate), YearMonth.from(finish)).toInt().coerceAtLeast(1) else 0
            val status = when {
                remaining == 0L -> GoalStatus.DONE
                g.endDate == null -> GoalStatus.NO_DATE
                pace == 0L -> GoalStatus.NOT_STARTED
                late > 0 -> GoalStatus.BEHIND
                else -> GoalStatus.ON_TRACK
            }
            GoalPlan(g, setting, remaining, months, need, pace, finish, late, status, 0, null)
        }
        var left = maxOf(0L, unassigned)
        val extra = mutableMapOf<Long, Long>()
        base.filter { it.status == GoalStatus.BEHIND || it.status == GoalStatus.NOT_STARTED }
            .sortedWith(compareBy<GoalPlan> { if (it.setting.isSafetyFund) 0 else it.setting.priority }.thenBy { it.goal.endDate })
            .forEach { p ->
                val gap = maxOf(0L, p.neededPerMonth - p.pacePerMonth)
                val give = minOf(gap, left)
                left -= give
                extra[p.goal.id] = give
            }
        return base.map { p ->
            val give = extra[p.goal.id] ?: 0
            val rate = p.pacePerMonth + give
            val stillLate = p.goal.endDate != null && rate < p.neededPerMonth
            p.copy(
                suggestedExtra = give,
                dateWithExtra = if (stillLate && rate > 0) today.plusMonths(ceil(p.remaining.toDouble() / rate).toLong()) else null,
            )
        }
    }

    /** What an investment is worth today: the value entered plus every SIP instalment since. */
    fun investmentValue(i: Investment, today: LocalDate): Long = i.currentValue + i.sipDays(i.valueDate, today).size * i.monthlyAmount

    /** What is left on a loan today, after the EMIs since its balance was entered. */
    fun loanNow(l: Loan, today: LocalDate): LoanNow {
        val paid = occurrences(l.emiDay, l.balanceDate, today).size
        val r = (l.interestRate ?: 0.0) / 1200
        var bal = l.outstanding.toDouble()
        repeat(paid) {
            if (bal <= 0) return@repeat
            bal -= l.emi - bal * r
        }
        val out = bal.coerceAtLeast(0.0).roundToLong()
        val months = l.monthsLeft?.let { (it - paid).coerceAtLeast(0) } ?: monthsToRepay(out, l.emi, l.interestRate)
        return LoanNow(out, if (out == 0L) 0 else months)
    }

    /** Months to clear [outstanding] at [emi] a month; null when the EMI doesn't cover the interest. */
    fun monthsToRepay(outstanding: Long, emi: Long, yearlyRate: Double?): Int? {
        if (outstanding <= 0) return 0
        if (emi <= 0) return null
        val r = (yearlyRate ?: 0.0) / 1200
        if (r == 0.0) return ceil(outstanding.toDouble() / emi).toInt()
        val x = 1 - r * outstanding / emi
        if (x <= 0) return null
        return ceil(-ln(x) / ln(1 + r)).toInt()
    }

    /** The standard EMI formula. */
    fun emi(principal: Long, yearlyRate: Double, months: Int): EmiResult {
        if (principal <= 0 || months <= 0) return EmiResult(0, 0, 0)
        val r = yearlyRate / 1200
        val emi = if (r == 0.0) principal.toDouble() / months
        else principal * r * (1 + r).pow(months) / ((1 + r).pow(months) - 1)
        val e = ceil(emi).toLong()
        val total = e * months
        return EmiResult(e, total - principal, total)
    }

    fun score(plan: PlanInput, circle: MoneyCircle, goals: List<GoalPlan>, bills: List<BillDue>, data: MoneyData, today: LocalDate): MoneyScore {
        val income = circle.income
        fun clamp(v: Double) = v.coerceIn(0.0, 100.0).roundToLong().toInt()

        val monthStart = today.withDayOfMonth(1).minusDays(1)
        val sipSoFar = data.investments.sumOf { it.sipDays(monthStart, today).size * it.monthlyAmount }
        val saved = plan.savedThisMonth + sipSoFar
        val savePct = if (income > 0) saved * 100.0 / income else 0.0
        val targetPct = if (income > 0 && plan.saveTarget > 0) plan.saveTarget * 100.0 / income else 20.0
        val saving = ScorePart(ScoreKind.SAVING, clamp(savePct / targetPct * 100), savePct.roundToLong())

        val monthlyEssentials = if (plan.essentialsTarget > 0) plan.essentialsTarget else (circle.slices[SliceKind.MUST_PAY] ?: 0)
        val fund = goals.firstOrNull { it.setting.isSafetyFund }?.goal?.saved ?: 0
        val months = if (monthlyEssentials > 0) fund.toDouble() / monthlyEssentials else 0.0
        val safety = ScorePart(ScoreKind.SAFETY, clamp(months / 3 * 100), (months * 10).roundToLong())

        val overdue = bills.count { it.dueDate.isBefore(today) }
        val billsPart = ScorePart(ScoreKind.BILLS, (100 - overdue * 40).coerceAtLeast(0), overdue.toLong())

        val budget = plan.essentialsTarget + plan.bufferTarget
        val pace = budget * today.dayOfMonth.toDouble() / today.lengthOfMonth()
        val used = if (budget > 0) plan.spentThisMonth * 100.0 / pace else 0.0
        val budgetScore = if (budget <= 0 || plan.spentThisMonth <= pace) 100 else clamp(100 - (used - 100))
        val budgetPart = ScorePart(ScoreKind.BUDGET, budgetScore, used.roundToLong())

        val emis = data.loans.filter { loanNow(it, today).outstanding > 0 }.sumOf { it.emi }
        val emiPct = if (income > 0) emis * 100.0 / income else if (emis > 0) 100.0 else 0.0
        val debt = ScorePart(ScoreKind.DEBT, clamp((50 - emiPct) / 30 * 100), emiPct.roundToLong())

        val parts = listOf(saving, safety, billsPart, budgetPart, debt)
        return MoneyScore(parts.map { it.score }.average().roundToLong().toInt(), parts)
    }

    /** What [cost] bought today does: how much comes out of goal money and how many months it delays the top goal. */
    fun purchaseImpact(cost: Long, overview: MoneyOverview): PurchaseImpact {
        val free = maxOf(0L, overview.safe.freeToUse)
        val fromGoals = maxOf(0L, cost - free)
        val top = overview.goals
            .filter { it.status != GoalStatus.DONE && it.neededPerMonth > 0 && !it.setting.isSafetyFund }
            .minWithOrNull(compareBy<GoalPlan> { it.setting.priority }.thenBy { it.goal.endDate })
        val delay = if (fromGoals > 0 && top != null) ceil(fromGoals.toDouble() / top.neededPerMonth).toInt() else 0
        return PurchaseImpact(free, fromGoals, top?.goal?.name, delay)
    }

    // ---- date helpers ----------------------------------------------------------------------

    /** A bill's due dates up to [end]; a monthly bill repeats, and an overdue one counts as due today. */
    private fun billDates(b: BillDue, end: LocalDate): List<LocalDate> {
        if (b.dueDate.isAfter(end)) return emptyList()
        if (!b.monthly) return listOf(b.dueDate)
        val out = mutableListOf(b.dueDate)
        var next = dayIn(YearMonth.from(b.dueDate).plusMonths(1), b.dueDate.dayOfMonth)
        while (!next.isAfter(end)) {
            out += next
            next = dayIn(YearMonth.from(next).plusMonths(1), b.dueDate.dayOfMonth)
        }
        return out
    }

    private fun repeatDates(r: RepeatSpend, from: LocalDate, to: LocalDate): List<LocalDate> =
        occurrences(r.dayOfMonth, from, to).filter { !it.isBefore(r.nextDate) }

    private fun Investment.sipDays(from: LocalDate, to: LocalDate): List<LocalDate> {
        val day = debitDay ?: return emptyList()
        if (monthlyAmount <= 0) return emptyList()
        return occurrences(day, from, to).filter { maturityDate == null || !it.isAfter(maturityDate) }
    }

    private fun Investment.isSipRunning(today: LocalDate) =
        monthlyAmount > 0 && debitDay != null && (maturityDate == null || maturityDate.isAfter(today))

    /** EMI dates after [from] up to [to], stopping once the loan is repaid. */
    private fun emiDates(l: Loan, from: LocalDate, to: LocalDate): List<LocalDate> {
        val left = loanNow(l, from)
        val dates = occurrences(l.emiDay, from, to)
        val limit = left.monthsLeft ?: dates.size
        return if (left.outstanding <= 0) emptyList() else dates.take(limit)
    }
}

data class PurchaseImpact(
    /** Free money until payday that can pay for it. */
    val fromFree: Long,
    /** The rest, which would have to come out of goal saving. */
    val fromGoals: Long,
    val delayedGoal: String?,
    val delayMonths: Int,
)
