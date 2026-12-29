package com.developer.yunay.moneyrewise

import com.developer.yunay.moneyrewise.data.remote.ExpensesIncreaseDto
import com.developer.yunay.moneyrewise.data.remote.SalaryChangeDto
import com.developer.yunay.moneyrewise.data.remote.SaveExtraDto
import com.developer.yunay.moneyrewise.data.remote.SaveExtraGoalDto
import com.developer.yunay.moneyrewise.data.remote.TargetsDto
import com.developer.yunay.moneyrewise.ui.screens.whatif.WhatIfKind
import com.developer.yunay.moneyrewise.ui.screens.whatif.toResult
import com.developer.yunay.moneyrewise.util.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The What-if screen shows the live API's numbers; these check the mapping from each reply. */
class WhatIfMappingTest {

    @Test fun salaryDrop_isWarning_andShowsSignedDifference() {
        val r = SalaryChangeDto(
            currentSalary = 65_000.0, newSalary = 60_000.0, monthlyDifference = -5_000.0,
            newTargets = TargetsDto(24_000.0, 18_000.0, 18_000.0), yearlySavingsChange = -24_000.0,
        ).toResult()
        assertTrue(r.isWarning)
        assertEquals("-₹5,000", r.rows.single { it.emphasis }.value)
        assertEquals("₹24,000", r.rows.first { it.label == UiText.Res(R.string.setup_save_grow_target) }.value)
    }

    @Test fun salaryRise_isPositive() {
        val r = SalaryChangeDto(currentSalary = 65_000.0, newSalary = 75_000.0, monthlyDifference = 10_000.0, yearlySavingsChange = 48_000.0).toResult()
        assertFalse(r.isWarning)
        assertEquals("+₹10,000", r.rows.single { it.emphasis }.value)
    }

    @Test fun expensesThatExceedIncome_warn() {
        val r = ExpensesIncreaseDto(currentMonthlyExpenses = 38_000.0, newMonthlyExpenses = 60_000.0, newAvailable = -3_550.0, yearlyImpact = 2_64_000.0).toResult()
        assertTrue(r.isWarning)
        assertEquals("-₹3,550", r.rows.single { it.emphasis }.value)
    }

    @Test fun saveExtra_listsGoals_andHidesZeroReturns() {
        val r = SaveExtraDto(
            monthlyAmount = 5_000.0, months = 12, totalDeposited = 60_000.0, totalValue = 60_000.0, returns = 0.0,
            goals = listOf(SaveExtraGoalDto(1, "Trip to GOA", 50_000.0, 10)),
        ).toResult()
        assertEquals("₹60,000", r.rows.single { it.emphasis }.value)
        assertTrue(r.rows.none { it.label == UiText.Res(R.string.row_returns) })
        assertEquals(UiText.Plural(R.plurals.duration_months, 10, listOf(10)), r.rows.first { it.label == UiText.Res(R.string.row_goal_reached_in, listOf("Trip to GOA")) }.valueText)
    }

    @Test fun unknownRouteKey_fallsBackToSalary() {
        assertEquals(WhatIfKind.ExpensesIncrease, WhatIfKind.fromRoute("expenses"))
        assertEquals(WhatIfKind.SalaryChange, WhatIfKind.fromRoute("nope"))
    }
}
