package com.developer.yunay.moneyrewise.ui.screens.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.model.AppNotification
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Notification screen: GET /notifications, then marks them read since the user has seen them. */
class NotificationsViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    val notifications: StateFlow<List<AppNotification>> = repository.notifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), repository.notifications.value)

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                repository.refreshNotifications()
                if (repository.notifications.value.any { !it.isRead }) repository.markAllNotificationsRead()
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun errorShown() { _error.value = null }
}
