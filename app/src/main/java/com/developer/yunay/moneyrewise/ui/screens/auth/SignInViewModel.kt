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
    val countryCode: String = "+91",
    val phoneNumber: String = "",
    val isBusy: Boolean = false,
    val error: String? = null,
) {
    val digits: String get() = phoneNumber.filter { it.isDigit() }
    val isValid: Boolean get() = digits.length == 10
    /** "98765 43210" style formatting used in the design. */
    val formatted: String get() = if (digits.length > 5) "${digits.take(5)} ${digits.drop(5)}" else digits
}

class SignInViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    val countryCodes = listOf("+91", "+1", "+44", "+61", "+971")

    fun onPhoneChange(value: String) = _uiState.update { it.copy(phoneNumber = value.filter(Char::isDigit).take(10)) }
    fun onCountryCodeChange(code: String) = _uiState.update { it.copy(countryCode = code) }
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
        OtpNotifier.clear()
    }
}
