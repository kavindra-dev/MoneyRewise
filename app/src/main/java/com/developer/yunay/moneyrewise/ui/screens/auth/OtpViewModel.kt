package com.developer.yunay.moneyrewise.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.model.NextStep
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OtpUiState(
    val phone: String = "",
    val code: String = "",
    val secondsLeft: Int = OtpViewModel.RESEND_SECONDS,
    val isBusy: Boolean = false,
    val error: String? = null,
    /** Shown on screen only when the code couldn't be posted as a notification (notifications off). */
    val codeHint: String? = null,
) {
    val isComplete: Boolean get() = code.length == OtpViewModel.CODE_LENGTH
    val canResend: Boolean get() = secondsLeft == 0 && !isBusy
}

class OtpViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(
        OtpUiState(
            phone = repository.profile.value.let { "${it.phoneCountryCode} ${it.phoneNumber}".trim() },
            secondsLeft = OtpSession.lastSend?.resendIn ?: RESEND_SECONDS,
            codeHint = OtpSession.undeliveredCode,
        )
    )
    val uiState: StateFlow<OtpUiState> = _uiState.asStateFlow()
    private var timer: Job? = null

    init { startTimer() }

    fun onCodeChange(value: String) = _uiState.update { it.copy(code = value.filter(Char::isDigit).take(CODE_LENGTH)) }
    fun errorShown() = _uiState.update { it.copy(error = null) }

    /** "Resend code": asks the API for a new code and restarts the timer. */
    fun resend() {
        if (!_uiState.value.canResend) return
        _uiState.update { it.copy(isBusy = true, code = "") }
        viewModelScope.launch {
            try {
                OtpSession.deliver(repository.sendOtp())
                _uiState.update {
                    it.copy(isBusy = false, codeHint = OtpSession.undeliveredCode, secondsLeft = OtpSession.lastSend?.resendIn ?: RESEND_SECONDS)
                }
                startTimer()
            } catch (e: Exception) {
                _uiState.update { it.copy(isBusy = false, error = e.message) }
            }
        }
    }

    /** "Verify": checks the code with the API. [onVerified] gets the screen to open next. */
    fun verify(onVerified: (NextStep) -> Unit) {
        val state = _uiState.value
        if (!state.isComplete || state.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                val next = repository.verifyOtp(state.code)
                OtpSession.clear()
                _uiState.update { it.copy(isBusy = false, codeHint = null) }
                onVerified(next)
            } catch (e: Exception) {
                _uiState.update { it.copy(isBusy = false, code = "", error = e.message) }
            }
        }
    }

    private fun startTimer() {
        timer?.cancel()
        timer = viewModelScope.launch {
            while (_uiState.value.secondsLeft > 0) {
                delay(1_000)
                _uiState.update { it.copy(secondsLeft = it.secondsLeft - 1) }
            }
        }
    }

    companion object {
        const val CODE_LENGTH = 6
        const val RESEND_SECONDS = 30
    }
}
