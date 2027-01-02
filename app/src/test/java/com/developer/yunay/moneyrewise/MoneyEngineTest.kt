package com.developer.yunay.moneyrewise

import com.developer.yunay.moneyrewise.data.money.BillDue
import com.developer.yunay.moneyrewise.data.money.CashFix
import com.developer.yunay.moneyrewise.data.money.EventKind
import com.developer.yunay.moneyrewise.data.money.GoalInput
import com.developer.yunay.moneyrewise.data.money.GoalSetting
import com.developer.yunay.moneyrewise.data.money.GoalStatus
import com.developer.yunay.moneyrewise.data.money.IncomeSource
import com.developer.yunay.moneyrewise.data.money.Investment
import com.developer.yunay.moneyrewise.data.money.Loan
import com.developer.yunay.moneyrewise.data.money.MoneyData
import com.developer.yunay.moneyrewise.data.money.MoneyEngine
import com.developer.yunay.moneyrewise.data.money.PRIORITY_HIGH
import com.developer.yunay.moneyrewise.data.money.PRIORITY_LOW
import com.developer.yunay.moneyrewise.data.money.PlanInput
import com.developer.yunay.moneyrewise.data.money.RepeatSpend
import com.developer.yunay.moneyrewise.data.money.ScoreKind
import com.developer.yunay.moneyrewise.data.money.SliceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MoneyEngineTest {

    private val today = LocalDate.of(2027, 1, 18)

    private fun data(
        opening: Long = 40_000,
        balanceDay: LocalDate = today,
        incomes: List<IncomeSource> = emptyList(),
        investments: List<Investment> = emptyList(),
        loans: List<Loan> = emptyList(),
        settings: Map<Long, GoalSetting> = emptyMap(),
        pace: Map<Long, Long> = emptyMap(),
        spent: Long = 0,
        cushion: Long? = 5_000,
    ) = MoneyData(
        today = today, balanceSource = "accounts", balanceDay = balanceDay, openingBalance = opening, cushion = cushion,
        spentSince = spent, goalSavedSince = 0, billsPaidSince = 0, salary = 65_000, salaryDay = 1,
        incomes = incomes, investments = investments, loans = loans, goalSettings = settings, goalPace90 = pace,
    )

    private val plan = PlanInput(
        essentialsTarget = 19_500, bufferTarget = 19_500, saveTarget = 26_000, existingSavings = 10_000, existingDebt = 0,
        spentThisMonth = 18_000, savedThisMonth = 9_000, goalSavedThisMonth = 3_000,
    )

    @Test
    fun occurrencesUseTheLastDayInShortMonths() {
        val d = MoneyEngine.occurrences(31, LocalDate.of(2027, 1, 31), LocalDate.of(2027, 3, 31))
        assertEquals(listOf(LocalDate.of(2027, 2, 28), LocalDate.of(2027, 3, 31)), d)
        // The start day itself is not counted, the end day is
        assertEquals(listOf(LocalDate.of(2027, 2, 1)), MoneyEngine.occurrences(1, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 2, 1)))
    }

    @Test
    fun withNoIncomeSourcesThePlanSalaryIsUsed() {
        val incomes = MoneyEngine.effectiveIncomes(data())
        assertEquals(1, incomes.size)
        assertEquals(65_000L, incomes[0].amount)
        assertEquals(1, incomes[0].dayOfMonth)
    }

    @Test
    fun cashNowAddsIncomeAndTakesOffSpendsSipsAndEmis() {
        val d = data(
            opening = 20_000, balanceDay = LocalDate.of(2026, 12, 20), spent = 7_000,
            investments = listOf(Investment(1, "Index SIP", "sip", 30_000, 30_000, 3_000, 10, null, LocalDate.of(2026, 12, 20))),
            loans = listOf(Loan(1, "Bike", "bike", 20_000, 2_000, 5, null, 10, LocalDate.of(2026, 12, 20))),
        )
        // + salary on 1 Jan, − SIP on 10 Jan, − EMI on 5 Jan
        assertEquals(20_000L + 65_000 - 7_000 - 3_000 - 2_000, MoneyEngine.cashNow(d, MoneyEngine.effectiveIncomes(d), today))
    }

    @Test
    fun forecastFindsTheLowestPointBeforeSalary() {
        val d = data(opening = 30_000, cushion = 5_000)
        val bills = listOf(BillDue("Electricity", 1_850, LocalDate.of(2027, 1, 28), monthly = true))
        val repeats = listOf(RepeatSpend("Rent", 15_000, 27, LocalDate.of(2027, 1, 27)))
        val f = MoneyEngine.forecast(30_000, MoneyEngine.effectiveIncomes(d), bills, repeats, d, plan, 5_000, today)

        assertEquals(31, f.days.size)
        // Pace after a week: (18,000 spent − rent not yet due) / 18 days = 1,000 a day
        assertEquals(1_000L, f.dailySpend)
        assertTrue(f.dailyFromPace)
        // 28 Jan: 30,000 − 10 days × 1,000 − 15,000 − 1,850 = 3,150, under the 5,000 cushion
        assertEquals(LocalDate.of(2027, 1, 28), f.firstBelowCushion)
        // Lowest on 31 Jan, the day before salary
        assertEquals(LocalDate.of(2027, 1, 31), f.lowest.date)
        assertEquals(150L, f.lowest.balance)
        assertNull(f.firstBelowZero)
        val feb1 = f.days.first { it.date == LocalDate.of(2027, 2, 1) }
        assertTrue(feb1.events.any { it.kind == EventKind.INCOME && it.amount == 65_000L })
    }

    @Test
    fun safeToSpendKeepsBillsGoalsAndTheCushionAside() {
        val d = data(opening = 40_000)
        val bills = listOf(BillDue("Electricity", 1_850, LocalDate.of(2027, 1, 28), monthly = true))
        val repeats = listOf(RepeatSpend("Rent", 15_000, 27, LocalDate.of(2027, 1, 27)))
        val goals = listOf(GoalInput(7, "Bike", 60_000, 2_40_000, LocalDate.of(2027, 12, 31)))
        val o = MoneyEngine.overview(d, plan, bills, repeats, goals, today)

        assertEquals(LocalDate.of(2027, 2, 1), o.safe.nextIncome)
        assertEquals(14, o.safe.days) // 18–31 Jan
        assertEquals(16_850L, o.safe.committed)
        // Bike needs 1,80,000 over 12 months = 15,000; 3,000 already saved this month
        assertEquals(15_000L, o.goals.single().neededPerMonth)
        assertEquals(12_000L, o.safe.goalReserve)
        assertEquals(40_000L - 16_850 - 12_000 - 5_000, o.safe.freeToUse)
        assertEquals((40_000L - 16_850 - 12_000 - 5_000) / 14, o.safe.perDay)
        assertTrue(o.safe.fixes.isEmpty())
    }

    @Test
    fun shortOnCashSuggestsLowPriorityGoalsFirstThenTheCushion() {
        val d = data(
            opening = 20_000,
            settings = mapOf(1L to GoalSetting(PRIORITY_HIGH), 2L to GoalSetting(PRIORITY_LOW)),
        )
        val goals = listOf(
            GoalInput(1, "Laptop", 0, 12_000, LocalDate.of(2027, 7, 18)), // 2,000 a month
            GoalInput(2, "Goa trip", 0, 24_000, LocalDate.of(2027, 7, 18)), // 4,000 a month
        )
        val p = plan.copy(goalSavedThisMonth = 0)
        val bills = listOf(BillDue("Rent", 18_000, LocalDate.of(2027, 1, 25), monthly = false))
        val o = MoneyEngine.overview(d, p, bills, emptyList(), goals, today)

        // 20,000 − 18,000 − 6,000 − 5,000 = −9,000
        assertEquals(-9_000L, o.safe.freeToUse)
        assertEquals(0L, o.safe.perDay)
        assertEquals(
            listOf(CashFix.SkipGoal("Goa trip", 4_000), CashFix.SkipGoal("Laptop", 2_000), CashFix.UseCushion(3_000)),
            o.safe.fixes,
        )
    }

    @Test
    fun moneyCircleSplitsTheIncome() {
        val d = data(
            investments = listOf(Investment(1, "SIP", "sip", 0, 0, 6_500, 10, null, today)),
            loans = listOf(Loan(1, "Bike", "bike", 20_000, 2_000, 5, null, 10, today)),
            settings = mapOf(9L to GoalSetting(isSafetyFund = true)),
        )
        val goals = listOf(
            GoalInput(9, "Safety fund", 0, 48_000, LocalDate.of(2028, 1, 18)), // 4,000 a month
            GoalInput(7, "Bike", 0, 1_08_000, LocalDate.of(2028, 1, 18)), // 9,000 a month
        )
        val bills = listOf(BillDue("Electricity", 1_500, LocalDate.of(2027, 1, 28), monthly = true))
        val repeats = listOf(RepeatSpend("Rent", 15_000, 27, LocalDate.of(2027, 1, 27)))
        val c = MoneyEngine.circle(MoneyEngine.effectiveIncomes(d), plan, bills, repeats, d, goals, today)

        assertEquals(65_000L, c.income)
        assertEquals(18_500L, c.slices[SliceKind.MUST_PAY])
        assertEquals(39_000L - 18_500, c.slices[SliceKind.EVERYDAY])
        assertEquals(4_000L, c.slices[SliceKind.SAFETY])
        assertEquals(9_000L, c.slices[SliceKind.GOALS])
        assertEquals(6_500L, c.slices[SliceKind.INVESTING])
        assertEquals(65_000L - 18_500 - 20_500 - 4_000 - 9_000 - 6_500, c.unassigned)
        assertEquals(c.income, c.slices.values.sum())
    }

    @Test
    fun aGoalBehindGetsUnassignedMoneyAndAFinishDate() {
        // 1,80,000 left by Dec 2027: 15,000 a month; saving 12,000 a month now
        val d = data(pace = mapOf(7L to 36_000))
        val goal = GoalInput(7, "Bike", 60_000, 2_40_000, LocalDate.of(2027, 12, 31))
        val behind = MoneyEngine.goalPlans(listOf(goal), d, unassigned = 10_400, today).single()
        assertEquals(GoalStatus.BEHIND, behind.status)
        assertEquals(12_000L, behind.pacePerMonth)
        assertEquals(LocalDate.of(2028, 4, 18), behind.projectedFinish) // 15 months at 12,000
        assertEquals(4, behind.monthsLate)
        assertEquals(3_000L, behind.suggestedExtra)
        assertNull(behind.dateWithExtra)

        // Not enough unassigned money: the later date with what can be added
        val tight = MoneyEngine.goalPlans(listOf(goal), d, unassigned = 1_000, today).single()
        assertEquals(1_000L, tight.suggestedExtra)
        assertEquals(LocalDate.of(2028, 3, 18), tight.dateWithExtra) // 1,80,000 / 13,000 = 14 months
    }

    @Test
    fun loansAndInvestmentsMoveWithTime() {
        val start = LocalDate.of(2026, 10, 18)
        val loan = Loan(1, "Car", "car", 1_00_000, 10_000, 5, 12.0, null, start)
        val now = MoneyEngine.loanNow(loan, today) // 3 EMIs: Nov, Dec, Jan
        // Each EMI pays 1% interest on what is left, the rest comes off the loan
        assertEquals(72_729L, now.outstanding)
        assertEquals(8, now.monthsLeft)

        val sip = Investment(1, "SIP", "sip", 30_000, 33_000, 3_000, 10, null, start)
        assertEquals(33_000L + 3 * 3_000, MoneyEngine.investmentValue(sip, today))
    }

    @Test
    fun emiFormulaMatchesTheBankCalculation() {
        val r = MoneyEngine.emi(5_00_000, 10.5, 60)
        assertEquals(10_747L, r.emi)
        assertEquals(10_747L * 60 - 5_00_000, r.totalInterest)
        assertEquals(10_000L, MoneyEngine.emi(1_20_000, 0.0, 12).emi)
        assertNull(MoneyEngine.monthsToRepay(1_00_000, 500, 12.0)) // EMI below the interest
    }

    @Test
    fun scoreCountsSavingSafetyBillsBudgetAndDebt() {
        val d = data(settings = mapOf(9L to GoalSetting(isSafetyFund = true)))
        val goals = listOf(GoalInput(9, "Safety fund", 29_250, 58_500, LocalDate.of(2027, 12, 18)))
        val overdue = listOf(BillDue("Phone", 499, LocalDate.of(2027, 1, 10), monthly = true))
        val o = MoneyEngine.overview(d, plan, overdue, emptyList(), goals, today)
        val parts = o.score.parts.associateBy { it.kind }

        assertEquals(35, parts.getValue(ScoreKind.SAVING).score) // 9,000 / 65,000 = 13.8% of a 40% target
        assertEquals(50, parts.getValue(ScoreKind.SAFETY).score) // 1.5 of 3 months of essentials
        assertEquals(60, parts.getValue(ScoreKind.BILLS).score) // one bill overdue
        assertEquals(100, parts.getValue(ScoreKind.BUDGET).score) // 18,000 spent, 22,645 allowed by the 18th
        assertEquals(100, parts.getValue(ScoreKind.DEBT).score)
        assertEquals(69, o.score.total)
    }

    @Test
    fun purchaseBeyondFreeMoneyDelaysTheTopGoal() {
        val d = data(opening = 40_000)
        val goals = listOf(GoalInput(7, "Bike", 60_000, 2_40_000, LocalDate.of(2027, 12, 31)))
        val o = MoneyEngine.overview(d, plan, emptyList(), emptyList(), goals, today)
        val free = o.safe.freeToUse
        val impact = MoneyEngine.purchaseImpact(free + 20_000, o)
        assertEquals(20_000L, impact.fromGoals)
        assertEquals("Bike", impact.delayedGoal)
        assertEquals(2, impact.delayMonths) // 20,000 at 15,000 a month
    }
}
