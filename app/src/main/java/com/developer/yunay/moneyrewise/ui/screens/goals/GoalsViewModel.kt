package com.developer.yunay.moneyrewise.ui.screens.goals

import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.util.UiText
import com.developer.yunay.moneyrewise.util.uiText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.model.Goal
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.developer.yunay.moneyrewise.util.toRupees

/** Figma "11 Savings Goals": GET /goals, and "Add money" on a card (POST /goals/{id}/contributions). */
class GoalsViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    val goals: StateFlow<List<Goal>> = repository.goals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), repository.goals.value)

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        viewModelScope.launch {
            try { repository.refreshGoals() } catch (e: Exception) { _error.value = e.message }
        }
    }

    fun errorShown() { _error.value = null }

    /** Id of the goal whose "Add money" is being sent, or null. */
    private val _addingTo = MutableStateFlow<Long?>(null)
    val addingTo: StateFlow<Long?> = _addingTo.asStateFlow()

    /** "₹2,000 added to Trip to GOA", shown once. */
    private val _message = MutableStateFlow<UiText?>(null)
    val message: StateFlow<UiText?> = _message.asStateFlow()

    fun messageShown() { _message.value = null }

    /** "Add money" on a goal card: adds [amount] to [goal]'s saved total, then calls [onAdded] (closes the dialog). */
    fun addMoney(goal: Goal, amount: Long, onAdded: () -> Unit) {
        if (amount <= 0 || _addingTo.value != null) return
        _addingTo.value = goal.id
        viewModelScope.launch {
            try {
                repository.addToGoal(goal.id, amount)
                _message.value = uiText(R.string.money_added, amount.toRupees(), goal.name)
                onAdded()
            } catch (e: Exception) {
                _error.value = e.message
            }
            _addingTo.value = null
        }
    }
}
