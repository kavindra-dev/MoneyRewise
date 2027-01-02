package com.developer.yunay.moneyrewise

import com.developer.yunay.moneyrewise.data.remote.ApiClient
import com.developer.yunay.moneyrewise.ui.screens.onboarding.PersonalDetailsUiState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountStateTest {
    private val saved = PersonalDetailsUiState("Rahul", "Sharma", "Male", "12/08/1996", saved = listOf("Rahul", "Sharma", "Male", "12/08/1996"))

    @Test
    fun saveNeedsAChange() {
        assertFalse(saved.canSaveEdit)
        assertFalse(saved.copy(firstName = "Rahul ").canSaveEdit) // spaces alone are not a change
        assertTrue(saved.copy(lastName = "Verma").canSaveEdit)
        assertFalse(saved.copy(lastName = "").canSaveEdit)
    }

    @Test
    fun suspendedAccountCannotSave() {
        assertFalse(saved.copy(lastName = "Verma", suspended = true).canSaveEdit)
    }

    @Test
    fun onlyReadsAndAccountActionsPassWhileSuspended() {
        assertTrue(ApiClient.allowedWhileSuspended("GET", "/api/goals"))
        assertTrue(ApiClient.allowedWhileSuspended("POST", "/api/auth/logout"))
        assertTrue(ApiClient.allowedWhileSuspended("POST", "/api/notifications/read-all"))
        assertTrue(ApiClient.allowedWhileSuspended("POST", "/api/profile/reactivate"))
        assertTrue(ApiClient.allowedWhileSuspended("DELETE", "/api/profile"))
        assertFalse(ApiClient.allowedWhileSuspended("POST", "/api/expenses"))
        assertFalse(ApiClient.allowedWhileSuspended("PUT", "/api/profile"))
        assertFalse(ApiClient.allowedWhileSuspended("DELETE", "/api/goals/4"))
    }
}
