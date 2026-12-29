package com.developer.yunay.moneyrewise.ui.screens.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class StartViewModel : ViewModel() {
    private val _readyToContinue = MutableStateFlow(false)
    val readyToContinue: StateFlow<Boolean> = _readyToContinue.asStateFlow()

    init {
        viewModelScope.launch {
            delay(START_HOLD_MS)
            _readyToContinue.value = true
        }
    }

    companion object {
        const val START_HOLD_MS = 700L
    }
}
