package com.developer.yunay.moneyrewise

import com.developer.yunay.moneyrewise.data.model.Goal
import com.developer.yunay.moneyrewise.data.model.GoalType
import com.developer.yunay.moneyrewise.ui.screens.goals.goalSections
import org.junit.Assert.assertEquals
import org.junit.Test

class GoalSectionsTest {
    private fun goal(id: Long, type: String?) = Goal(id = id, name = "G$id", saved = 0, target = 100, goalType = type)

    @Test
    fun groupsInFixedOrderAndSkipsEmptyTypes() {
        val s = goalSections(listOf(goal(1, "new_goal"), goal(2, "saving"), goal(3, "saving")))
        assertEquals(listOf(GoalType.Saving, GoalType.NewGoal), s.map { it.first })
        assertEquals(listOf(2L, 3L), s[0].second.map { it.id })
    }

    @Test
    fun untypedOrUnknownGoalsGoUnderPlans() {
        val s = goalSections(listOf(goal(1, null), goal(2, "other"), goal(3, "investment")))
        assertEquals(listOf(GoalType.Investment, GoalType.NewGoal), s.map { it.first })
        assertEquals(listOf(1L, 2L), s[1].second.map { it.id })
    }
}

class GoalsForMonthTest {
    private val today = java.time.YearMonth.of(2027, 1)
    private fun c(id: Long, amount: Long, iso: String) = com.developer.yunay.moneyrewise.data.model.GoalContribution(id, amount, iso, iso)
    private val trip = Goal(id = 1, name = "Trip", saved = 9_000, target = 20_000)
    private val car = Goal(id = 2, name = "Car", saved = 1_000, target = 50_000)
    private val history = mapOf(
        1L to listOf(c(1, 2_000, "2027-01-05"), c(2, 3_000, "2026-12-10"), c(3, 4_000, "2026-11-02")),
        2L to listOf(c(4, 1_000, "2027-01-02")),
    )

    @Test
    fun thisMonthShowsEveryGoalWithTodaysTotal() {
        val r = com.developer.yunay.moneyrewise.ui.screens.goals.goalsForMonth(listOf(trip, car), history, today, today)
        assertEquals(listOf(9_000L, 1_000L), r.map { it.goal.saved })
        assertEquals(listOf(2_000L, 1_000L), r.map { it.addedInMonth })
    }

    @Test
    fun earlierMonthShowsTotalsAtItsEndAndOnlyGoalsThatHadMoney() {
        val r = com.developer.yunay.moneyrewise.ui.screens.goals.goalsForMonth(listOf(trip, car), history, today.minusMonths(1), today)
        assertEquals(listOf(1L), r.map { it.goal.id })
        assertEquals(7_000L, r[0].goal.saved)
        assertEquals(3_000L, r[0].addedInMonth)
        val nov = com.developer.yunay.moneyrewise.ui.screens.goals.goalsForMonth(listOf(trip, car), history, today.minusMonths(2), today)
        assertEquals(4_000L, nov.single().goal.saved)
        assertEquals(emptyList<Any>(), com.developer.yunay.moneyrewise.ui.screens.goals.goalsForMonth(listOf(trip), history, today.minusMonths(3), today))
    }
}
