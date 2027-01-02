package com.developer.yunay.moneyrewise

import com.developer.yunay.moneyrewise.data.money.SafeToSpend
import com.developer.yunay.moneyrewise.ui.screens.canibuy.PurchaseVerdict
import com.developer.yunay.moneyrewise.ui.screens.canibuy.resultFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** "Can I buy this?" answers from the same safe-to-spend figure as the "Effect on your goals" card. */
class CanIBuyVerdictTest {
    // ₹40,000 cash; ₹12,000 of bills/SIPs/EMIs before payday; ₹6,000 goal saving to do; ₹5,000 cushion -> ₹17,000 free
    private val safe = SafeToSpend(
        cashNow = 40_000, nextIncome = LocalDate.of(2027, 2, 1), days = 30, committed = 12_000,
        goalReserve = 6_000, cushion = 5_000, freeToUse = 17_000, perDay = 566, fixes = emptyList(),
    )

    @Test
    fun fitsInFreeMoneyIsGoAhead() {
        val r = resultFor(17_000, safe)
        assertEquals(PurchaseVerdict.GO_AHEAD, r.verdict)
        assertEquals(17_000, r.safeToSpend)
        assertEquals(0, r.afterPurchase)
        assertTrue(r.onPhone)
    }

    @Test
    fun needingGoalSavingOrCushionIsWait() {
        assertEquals(PurchaseVerdict.WAIT, resultFor(17_001, safe).verdict)
        // free + goal saving + cushion = ₹28,000: the bills are still covered
        assertEquals(PurchaseVerdict.WAIT, resultFor(28_000, safe).verdict)
    }

    @Test
    fun eatingIntoBillsIsNotNow() {
        val r = resultFor(28_001, safe)
        assertEquals(PurchaseVerdict.NOT_NOW, r.verdict)
        assertEquals(12_000, r.upcomingBills)
    }

    @Test
    fun alreadyShortShowsZeroSafeAndNotNowForBigBuys() {
        val short = safe.copy(freeToUse = -2_000)
        val r = resultFor(10_000, short)
        assertEquals(0, r.safeToSpend)
        assertEquals(-12_000, r.afterPurchase)
        assertEquals(PurchaseVerdict.WAIT, resultFor(9_000, short).verdict)
        assertEquals(PurchaseVerdict.NOT_NOW, r.verdict)
    }
}
