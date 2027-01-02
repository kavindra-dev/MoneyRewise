package com.developer.yunay.moneyrewise.ui.screens.onboarding

import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.remote.ApiClient
import com.developer.yunay.moneyrewise.util.UiText
import com.developer.yunay.moneyrewise.util.uiText
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PersonalDetailsUiState(
    val firstName: String = "",
    val lastName: String = "",
    val gender: String = "",
    val dateOfBirth: String = "",
    val isBusy: Boolean = false,
    val error: String? = null,
    /** The details as last saved, to tell whether anything was changed. */
    val saved: List<String> = emptyList(),
    /** The account is suspended (view-only). */
    val suspended: Boolean = false,
    /** Suspend, enable or delete is running. */
    val accountBusy: Boolean = false,
    /** "Your account is suspended." / "Your account is active again.", shown once. */
    val message: UiText? = null,
    /** True once the account is deleted; the screen then leaves for Welcome. */
    val deleted: Boolean = false,
) {
    val isValid: Boolean get() = firstName.isNotBlank() && lastName.isNotBlank() && gender.isNotBlank() && dateOfBirth.isNotBlank()
    val hasChanges: Boolean get() = listOf(firstName.trim(), lastName.trim(), gender, dateOfBirth) != saved
    /** Editing from Profile: saving needs a change, and a suspended account can't be changed. */
    val canSaveEdit: Boolean get() = isValid && hasChanges && !isBusy && !suspended
}

class PersonalDetailsViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(
        repository.profile.value.let {
            PersonalDetailsUiState(it.firstName, it.lastName, it.gender, it.dateOfBirth, saved = listOf(it.firstName, it.lastName, it.gender, it.dateOfBirth))
        }
    )
    val uiState: StateFlow<PersonalDetailsUiState> = combine(_uiState, ApiClient.suspended) { s, susp -> s.copy(suspended = susp) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _uiState.value.copy(suspended = ApiClient.suspended.value))

    val genders = listOf("Male", "Female", "Other", "Prefer not to say")

    fun onFirstName(v: String) = _uiState.update { it.copy(firstName = v) }
    fun onLastName(v: String) = _uiState.update { it.copy(lastName = v) }
    fun onGender(v: String) = _uiState.update { it.copy(gender = v) }
    fun onDateOfBirth(v: String) = _uiState.update { it.copy(dateOfBirth = v) }
    fun errorShown() = _uiState.update { it.copy(error = null) }
    fun messageShown() = _uiState.update { it.copy(message = null) }

    fun suspendAccount() = account(uiText(R.string.account_suspended_done)) { repository.suspendAccount() }
    fun reactivateAccount() = account(uiText(R.string.account_enabled_done)) { repository.reactivateAccount() }
    fun deleteAccount() = account(null) { repository.deleteAccount(); _uiState.update { it.copy(deleted = true) } }

    private fun account(done: UiText?, block: suspend () -> Unit) {
        if (_uiState.value.accountBusy) return
        _uiState.update { it.copy(accountBusy = true) }
        viewModelScope.launch {
            try {
                block()
                _uiState.update { it.copy(accountBusy = false, message = done) }
            } catch (e: Exception) {
                _uiState.update { it.copy(accountBusy = false, error = e.message) }
            }
        }
    }

    /** "Continue" / "Save": PUT /profile, then [onSaved]. */
    fun save(onSaved: () -> Unit) {
        val s = _uiState.value
        if (!s.isValid || s.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                repository.saveProfile(s.firstName.trim(), s.lastName.trim(), s.gender, s.dateOfBirth)
                _uiState.update { it.copy(isBusy = false, saved = listOf(s.firstName.trim(), s.lastName.trim(), s.gender, s.dateOfBirth)) }
                onSaved()
            } catch (e: Exception) {
                _uiState.update { it.copy(isBusy = false, error = e.message) }
            }
        }
    }
}
