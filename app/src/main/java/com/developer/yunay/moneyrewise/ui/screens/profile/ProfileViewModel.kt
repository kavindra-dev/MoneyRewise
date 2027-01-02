package com.developer.yunay.moneyrewise.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isSigningOut: Boolean = false,
    /** True once the session is cleared; the screen then navigates to Sign In. */
    val signedOut: Boolean = false,
)

/**
 * 17 Profile. Sign out calls POST auth/logout so the server revokes the token, then always
 * clears the saved token and cached data locally, even when the server can't be reached.
 */
class ProfileViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    /** "Enable account" on the suspended card. */
    fun reactivate() {
        viewModelScope.launch { runCatching { repository.reactivateAccount() } }
    }

    fun signOut() {
        if (_state.value.isSigningOut) return
        _state.value = ProfileUiState(isSigningOut = true)
        viewModelScope.launch {
            repository.logout()
            _state.value = ProfileUiState(signedOut = true)
        }
    }
}
