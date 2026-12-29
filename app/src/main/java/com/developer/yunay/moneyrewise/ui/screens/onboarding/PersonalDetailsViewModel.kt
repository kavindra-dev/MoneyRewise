package com.developer.yunay.moneyrewise.ui.screens.onboarding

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
) {
    val isValid: Boolean get() = firstName.isNotBlank() && lastName.isNotBlank() && gender.isNotBlank() && dateOfBirth.isNotBlank()
}

class PersonalDetailsViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(
        repository.profile.value.let {
            PersonalDetailsUiState(it.firstName, it.lastName, it.gender, it.dateOfBirth)
        }
    )
    val uiState: StateFlow<PersonalDetailsUiState> = _uiState.asStateFlow()

    val genders = listOf("Male", "Female", "Other", "Prefer not to say")

    fun onFirstName(v: String) = _uiState.update { it.copy(firstName = v) }
    fun onLastName(v: String) = _uiState.update { it.copy(lastName = v) }
    fun onGender(v: String) = _uiState.update { it.copy(gender = v) }
    fun onDateOfBirth(v: String) = _uiState.update { it.copy(dateOfBirth = v) }
    fun errorShown() = _uiState.update { it.copy(error = null) }

    /** "Continue" / "Save": PUT /profile, then [onSaved]. */
    fun save(onSaved: () -> Unit) {
        val s = _uiState.value
        if (!s.isValid || s.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                repository.saveProfile(s.firstName.trim(), s.lastName.trim(), s.gender, s.dateOfBirth)
                _uiState.update { it.copy(isBusy = false) }
                onSaved()
            } catch (e: Exception) {
                _uiState.update { it.copy(isBusy = false, error = e.message) }
            }
        }
    }
}
