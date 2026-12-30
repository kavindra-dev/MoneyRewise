package com.developer.yunay.moneyrewise.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.remote.SendOtpDto
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import com.developer.yunay.moneyrewise.util.OtpNotifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SignInUiState(
    val country: Country = Countries.india,
    val phoneNumber: String = "",
    val isBusy: Boolean = false,
    val error: String? = null,
    /** True once the user picked a country, so the phone's own country no longer replaces it. */
    val countryChosen: Boolean = false,
) {
    val countryCode: String get() = country.dialCode
    val isValid: Boolean get() = country.isValid(phoneNumber)
    /** "98765 43210" for India, "(555) 123-4567" for +1, plain digits elsewhere. */
    val formatted: String get() = country.format(phoneNumber)
}

class SignInViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    /** Longest number allowed anywhere (ITU: 15 digits with the country code), plus a typed leading 0. */
    fun onPhoneChange(value: String) = _uiState.update { it.copy(phoneNumber = value.filter(Char::isDigit).take(16)) }
    fun onCountryChange(country: Country) = _uiState.update { it.copy(country = country, countryChosen = true) }

    /** The phone's own country (SIM / network / region), used until the user picks one. */
    fun suggestCountry(country: Country) = _uiState.update { if (it.countryChosen) it else it.copy(country = country) }
    fun errorShown() = _uiState.update { it.copy(error = null) }

    /** "Continue": asks the API to send the code, then opens the OTP screen. */
    fun submit(onSent: () -> Unit) {
        val state = _uiState.value
        if (!state.isValid || state.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            repository.setPhone(state.countryCode, state.formatted)
            try {
                OtpSession.deliver(repository.sendOtp())
                _uiState.update { it.copy(isBusy = false) }
                onSent()
            } catch (e: Exception) {
                _uiState.update { it.copy(isBusy = false, error = e.message) }
            }
        }
    }
}

/** Hand-over from Sign In to the OTP screen: the resend timer and how the code reached the user. */
internal object OtpSession {
    var lastSend: SendOtpDto? = null

    /** The code, kept only when it couldn't be shown as a notification, so the OTP screen can show it instead. */
    var undeliveredCode: String? = null

    /**
     * Stores the reply and, when the server returns the code (its 'debug' mode, until SMS is set up),
     * shows it to the user as an app notification. The code is never typed in for the user.
     */
    fun deliver(reply: SendOtpDto) {
        lastSend = reply
        val code = reply.debugOtp
        undeliveredCode = if (code != null && !OtpNotifier.show(code, (reply.expiresIn / 60).coerceAtLeast(1))) code else null
    }

    fun clear() {
        lastSend = null
        undeliveredCode = null
    }
}
