package com.developer.yunay.moneyrewise.ui.screens.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.model.NextStep
import com.developer.yunay.moneyrewise.data.remote.ApiException
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Where the app goes after the splash animation. */
sealed interface LaunchTarget {
    /** No saved sign-in: show Welcome. */
    data object Welcome : LaunchTarget
    /** Signed in already: continue onboarding or open Home. */
    data class SignedIn(val next: NextStep) : LaunchTarget
}

class SplashViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    private val _target = MutableStateFlow<LaunchTarget?>(null)
    /** Set once the animation has played and the saved session (if any) has been checked. */
    val target: StateFlow<LaunchTarget?> = _target.asStateFlow()

    // Check the saved token with the API while the logo animates.
    private val session = viewModelScope.async {
        if (!repository.isSignedIn) return@async LaunchTarget.Welcome
        try {
            LaunchTarget.SignedIn(repository.restoreSession())
        } catch (e: ApiException) {
            // 401: the token was rejected and cleared -> sign in again.
            // Anything else (offline, server down): keep the user signed in; Home shows the error.
            if (e.status == 401 || !repository.isSignedIn) LaunchTarget.Welcome else LaunchTarget.SignedIn(NextStep.HOME)
        }
    }

    /** Called by the UI once the logo animation has played. */
    fun onAnimationFinished() {
        if (_target.value != null) return
        viewModelScope.launch {
            delay(HOLD_AFTER_ANIMATION_MS)
            _target.value = session.await()
        }
    }

    companion object {
        const val HOLD_AFTER_ANIMATION_MS = 1_200L
    }
}
