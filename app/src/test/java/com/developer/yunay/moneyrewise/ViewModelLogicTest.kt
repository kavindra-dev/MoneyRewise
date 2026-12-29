package com.developer.yunay.moneyrewise

import com.developer.yunay.moneyrewise.R
import androidx.lifecycle.SavedStateHandle
import com.developer.yunay.moneyrewise.data.model.FinancialSetup
import com.developer.yunay.moneyrewise.data.model.NextStep
import com.developer.yunay.moneyrewise.data.remote.CanIBuyDto
import com.developer.yunay.moneyrewise.data.remote.UserDto
import com.developer.yunay.moneyrewise.data.repository.apiDateToDisplay
import com.developer.yunay.moneyrewise.data.repository.formatMobile
import com.developer.yunay.moneyrewise.data.repository.genderFromApi
import com.developer.yunay.moneyrewise.data.repository.genderToApi
import com.developer.yunay.moneyrewise.data.repository.nextStep
import com.developer.yunay.moneyrewise.navigation.SetupMode
import com.developer.yunay.moneyrewise.ui.screens.canibuy.PurchaseVerdict
import com.developer.yunay.moneyrewise.ui.screens.canibuy.toResult
import com.developer.yunay.moneyrewise.ui.screens.incomeloss.IncomeLossResult
import com.developer.yunay.moneyrewise.ui.screens.onboarding.FinancialSetupViewModel
import com.developer.yunay.moneyrewise.ui.screens.onboarding.SetupField
import com.developer.yunay.moneyrewise.ui.screens.onboarding.isFortyThirtyThirty
import com.developer.yunay.moneyrewise.util.toRupees
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewModelLogicTest {

    @Test
    fun rupees_useIndianGrouping() {
        assertEquals("₹1,85,000", 185_000L.toRupees())
        assertEquals("₹18,450", 18_450L.toRupees())
        assertEquals("₹999", 999L.toRupees())
    }

    @Test
    fun recommendedSetup_submitRevealsFortyThirtyThirtyTargets() {
        val vm = FinancialSetupViewModel(SavedStateHandle(mapOf("mode" to SetupMode.RECOMMENDED.name)))
        assertEquals(2, vm.uiState.value.visibleFields.size)
        vm.onValueChange(SetupField.MonthlySalary, "65000")
        vm.onValueChange(SetupField.CurrentBalance, "32450")

        assertFalse("first tap only reveals targets", vm.onPrimaryAction())
        val s = vm.uiState.value
        assertEquals(SetupField.entries.size, s.visibleFields.size)
        assertEquals(26_000L, s.amount(SetupField.SaveGrowTarget))
        assertEquals(19_500L, s.amount(SetupField.EssentialTarget))
        assertEquals(19_500L, s.amount(SetupField.BufferTarget))
        assertEquals(R.string.action_save, s.primaryLabel)
        // The second tap sends PUT /plan; that path is covered by the API's own end-to-end checks.
    }

    @Test
    fun setup_isSavedAsFortyThirtyThirtyOnlyWhenTargetsMatch() {
        assertTrue(FinancialSetup(65_000, 0, 26_000, 19_500, 19_500).isFortyThirtyThirty())
        assertFalse(FinancialSetup(65_000, 0, 30_000, 19_500, 15_500).isFortyThirtyThirty())
    }

    @Test
    fun apiValues_mapToScreenValues() {
        assertEquals("prefer_not_to_say", genderToApi("Prefer not to say"))
        assertEquals("Prefer not to say", genderFromApi("prefer_not_to_say"))
        assertEquals("Male", genderFromApi("male"))
        assertEquals("25/12/1998", apiDateToDisplay("1998-12-25"))
        assertEquals("98765 43210", "9876543210".formatMobile())
        assertEquals(NextStep.PERSONAL_DETAILS, UserDto(nextStep = "personal_details").nextStep())
        assertEquals(NextStep.FINANCIAL_PLAN, UserDto(nextStep = "financial_plan").nextStep())
        assertEquals(NextStep.HOME, UserDto(nextStep = "home").nextStep())
    }

    @Test
    fun incomeLoss_estimate_countsEssentialsSpendingAndSavings() {
        val r = IncomeLossResult(months = 3, essentialMonthly = 30_000, spendingMonthly = 10_000, savings = 70_000, goalSavings = 20_000)
        assertEquals(40_000L, r.monthlyCost)
        assertEquals(90_000L, r.available)
        assertEquals(1_20_000L, r.requirement)
        assertEquals(30_000L, r.shortfall)
        assertEquals(2, r.monthsCovered)
        assertEquals(3, r.monthsEssentialsOnly)
    }

    @Test
    fun canIBuy_apiVerdict_mapsToScreenVerdict() {
        val r = CanIBuyDto(safeToSpend = 18_450.0, afterPurchase = 6_450.0, upcomingBills = 27_899.0, verdict = "wait").toResult()
        assertEquals(6_450L, r.afterPurchase)
        assertEquals(PurchaseVerdict.WAIT, r.verdict)
        assertEquals(PurchaseVerdict.NOT_NOW, CanIBuyDto(verdict = "not_now").toResult().verdict)
        assertEquals(PurchaseVerdict.GO_AHEAD, CanIBuyDto(verdict = "safe").toResult().verdict)
    }
}
