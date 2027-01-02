package com.developer.yunay.moneyrewise

import com.developer.yunay.moneyrewise.data.model.RecurringSpend
import com.developer.yunay.moneyrewise.data.model.Spend
import com.developer.yunay.moneyrewise.ui.screens.addentry.EditSpendViewModel
import com.developer.yunay.moneyrewise.ui.screens.spending.SpendingViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Repeating an edited spend, and the "Repeats later this month" list on the Spending tab. */
class SpendingMonthTest {
    private val today = LocalDate.of(2027, 1, 2)

    @Test
    fun repeatStartsOnTheNextMonthlyDateAfterToday() {
        // Logged on 24 Dec: January's is still to come
        assertEquals(LocalDate.of(2027, 1, 24), EditSpendViewModel.nextMonthlyAfter(LocalDate.of(2026, 12, 24), today))
        // Logged on 1 Dec: January's day has passed, so no back-fill, start in February
        assertEquals(LocalDate.of(2027, 2, 1), EditSpendViewModel.nextMonthlyAfter(LocalDate.of(2026, 12, 1), today))
        // An old spend doesn't add the missed months
        assertEquals(LocalDate.of(2027, 1, 10), EditSpendViewModel.nextMonthlyAfter(LocalDate.of(2026, 8, 10), today))
        // Logged today: next month
        assertEquals(LocalDate.of(2027, 2, 2), EditSpendViewModel.nextMonthlyAfter(today, today))
        // The 31st becomes the last day of a shorter month
        assertEquals(LocalDate.of(2027, 2, 28), EditSpendViewModel.nextMonthlyAfter(LocalDate.of(2027, 1, 31), LocalDate.of(2027, 1, 31)))
    }

    @Test
    fun aRepeatingSpendMatchesByNameAndDay() {
        val spend = Spend("24 Dec", "Rent", 12_000, id = 1, isoDate = "2026-12-24")
        assertTrue(EditSpendViewModel.matches(RecurringSpend(9, " rent ", 12_000, 24, "", true), spend))
        assertFalse(EditSpendViewModel.matches(RecurringSpend(9, "Rent", 12_000, 5, "", true), spend))
        assertFalse(EditSpendViewModel.matches(RecurringSpend(9, "Gym", 12_000, 24, "", true), spend))
        // Repeats on the 31st land on 28 Feb
        val feb = Spend("28 Feb", "Rent", 12_000, id = 2, isoDate = "2027-02-28")
        assertTrue(EditSpendViewModel.matches(RecurringSpend(9, "Rent", 12_000, 31, "", true), feb))
    }

    @Test
    fun repeatsLaterListsOnlyActiveOnesStillToComeThisMonth() {
        val list = listOf(
            RecurringSpend(1, "Rent", 12_000, 5, "5 Jan, 2027", true, nextIso = "2027-01-05"),
            RecurringSpend(2, "Gym", 1_500, 20, "20 Jan, 2027", false, nextIso = "2027-01-20"),
            RecurringSpend(3, "Netflix", 650, 1, "1 Feb, 2027", true, nextIso = "2027-02-01"),
            RecurringSpend(4, "Milk", 900, 2, "2 Jan, 2027", true, nextIso = "2027-01-02"),
        )
        assertEquals(listOf(1L), SpendingViewModel.repeatsLater(list, today).map { it.id })
    }
}
