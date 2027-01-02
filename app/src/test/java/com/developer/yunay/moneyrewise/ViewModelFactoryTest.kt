package com.developer.yunay.moneyrewise

import androidx.lifecycle.SavedStateHandle
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Screens get their ViewModel with `viewModel()`, whose default factory needs a no-argument constructor
 * or one taking only a SavedStateHandle. A ViewModel without either crashes its screen on open
 * (this happened to What-if and the Monthly report), so check every one here.
 */
class ViewModelFactoryTest {
    private val base = "com.developer.yunay.moneyrewise.ui.screens."
    private val viewModels = listOf(
        "addentry.AddBillViewModel", "addentry.AddGoalViewModel", "addentry.AddSpendViewModel",
        "canibuy.CanIBuyViewModel", "onboarding.FinancialSetupViewModel", "goals.GoalsViewModel",
        "home.HomeViewModel", "incomeloss.IncomeLossViewModel", "money.MoneyViewModel",
        "report.MonthlyReportViewModel", "notifications.NotificationsViewModel", "auth.OtpViewModel",
        "onboarding.PersonalDetailsViewModel", "profile.ProfileViewModel", "recurring.RecurringViewModel",
        "auth.SignInViewModel", "spending.SpendingViewModel", "splash.SplashViewModel",
        "start.StartViewModel", "bills.UpcomingBillsViewModel", "whatif.WhatIfViewModel",
    )

    @Test
    fun everyScreenViewModelHasAConstructorTheDefaultFactoryCanUse() {
        val broken = viewModels.filterNot { name ->
            Class.forName(base + name).constructors.any { c ->
                c.parameterTypes.isEmpty() || c.parameterTypes.contentEquals(arrayOf(SavedStateHandle::class.java))
            }
        }
        assertTrue("These would crash their screen on open: $broken", broken.isEmpty())
    }
}
