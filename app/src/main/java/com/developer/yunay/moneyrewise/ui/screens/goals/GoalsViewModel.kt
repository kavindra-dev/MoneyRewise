package com.developer.yunay.moneyrewise.ui.screens.goals

import com.developer.yunay.moneyrewise.data.model.GoalContribution
import com.developer.yunay.moneyrewise.data.repository.isoDate
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import java.time.YearMonth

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

    /** The month the list shows: this month, or an earlier one picked with the month filter. */
    private val _month = MutableStateFlow(YearMonth.now())
    private val _loadingHistory = MutableStateFlow(false)

    val monthState: StateFlow<GoalsMonthState> =
        combine(repository.goals, repository.goalContributions, _month, _loadingHistory) { g, c, m, l ->
            GoalsMonthState(month = m, goals = goalsForMonth(g, c, m), isLoading = l)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GoalsMonthState())

    init {
        viewModelScope.launch {
            try { repository.refreshGoals() } catch (e: Exception) { _error.value = e.message }
            loadHistory()
        }
    }

    private suspend fun loadHistory() {
        _loadingHistory.value = true
        try { repository.refreshAllGoalContributions() } finally { _loadingHistory.value = false }
    }

    fun previousMonth() { if (monthState.value.canGoBack) _month.update { it.minusMonths(1) } }
    fun nextMonth() { if (!monthState.value.isThisMonth) _month.update { it.plusMonths(1) } }
    fun thisMonth() { _month.value = YearMonth.now() }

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

/** One goal as it stood in a month: [saved] is the total at the end of that month (today for this month). */
data class MonthGoal(val goal: Goal, val addedInMonth: Long)

data class GoalsMonthState(
    val month: YearMonth = YearMonth.now(),
    val goals: List<MonthGoal> = emptyList(),
    val isLoading: Boolean = false,
) {
    val isThisMonth: Boolean get() = month >= YearMonth.now()
    /** Up to two years back, like the Spending filter. */
    val canGoBack: Boolean get() = month > YearMonth.now().minusMonths(24)
}

/**
 * Goals for [month] from their contribution history.
 * - This month: every goal, with its saved total today and what was added this month.
 * - An earlier month: only goals that had money added by the end of that month; the saved total is today's
 *   less everything added after that month.
 */
internal fun goalsForMonth(
    goals: List<Goal>,
    contributions: Map<Long, List<GoalContribution>>,
    month: YearMonth,
    today: YearMonth = YearMonth.now(),
): List<MonthGoal> = goals.mapNotNull { g ->
    val history = contributions[g.id].orEmpty().mapNotNull { c -> isoDate(c.isoDate)?.let { YearMonth.from(it) to c.amount } }
    val added = history.filter { it.first == month }.sumOf { it.second }
    if (month >= today) return@mapNotNull MonthGoal(g, added)
    if (history.none { it.first <= month }) return@mapNotNull null
    val later = history.filter { it.first > month }.sumOf { it.second }
    MonthGoal(g.copy(saved = (g.saved - later).coerceAtLeast(0)), added)
}
