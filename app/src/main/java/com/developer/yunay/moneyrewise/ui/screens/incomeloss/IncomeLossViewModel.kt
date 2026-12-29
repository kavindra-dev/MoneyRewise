package com.developer.yunay.moneyrewise.ui.screens.incomeloss

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import com.developer.yunay.moneyrewise.data.repository.rupees
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The estimate for [months] without income.
 * Costs: essentials (the higher of the plan target and the 3-month average, from the API) plus everyday
 * spending (the higher of the plan's buffer and what has been spent this month).
 * Money to live on: savings from the plan plus what is saved in goals.
 */
data class IncomeLossResult(
    val months: Int,
    val essentialMonthly: Long,
    val spendingMonthly: Long,
    val savings: Long,
    val goalSavings: Long,
) {
    val monthlyCost: Long get() = essentialMonthly + spendingMonthly
    val available: Long get() = savings + goalSavings
    val requirement: Long get() = monthlyCost * months
    val shortfall: Long get() = (requirement - available).coerceAtLeast(0)
    /** Whole months the money lasts at the usual level of spending. */
    val monthsCovered: Int get() = if (monthlyCost > 0) (available / monthlyCost).toInt() else 0
    /** Whole months it lasts when only essentials are paid. */
    val monthsEssentialsOnly: Int get() = if (essentialMonthly > 0) (available / essentialMonthly).toInt() else 0
}

data class IncomeLossUiState(
    val months: String = "3",
    val result: IncomeLossResult? = null,
    val isBusy: Boolean = false,
    val error: String? = null,
) {
    val monthsValue: Int get() = months.toIntOrNull() ?: 0
    val canCalculate: Boolean get() = monthsValue in 1..60 && !isBusy
}

/** Figma "15 Income Loss": how long savings cover essentials and everyday spending with no income. */
class IncomeLossViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(IncomeLossUiState())
    val uiState: StateFlow<IncomeLossUiState> = _uiState.asStateFlow()

    fun onMonths(v: String) = _uiState.update { it.copy(months = v.filter(Char::isDigit).take(2), result = null) }
    fun errorShown() = _uiState.update { it.copy(error = null) }

    fun calculate() {
        val state = _uiState.value
        if (!state.canCalculate) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                val result = coroutineScope {
                    val essentials = async { repository.incomeLoss(state.monthsValue) }
                    val plan = async { repository.loadPlan() }
                    val home = async { runCatching { repository.refreshHome() } }
                    val goals = async { runCatching { repository.refreshGoals() } }
                    home.await(); goals.await()
                    val dto = essentials.await()
                    val setup = plan.await()
                    IncomeLossResult(
                        months = state.monthsValue,
                        essentialMonthly = dto.essentialMonthlyExpenses.rupees(),
                        spendingMonthly = maxOf(setup.bufferTarget, repository.home.value.spending),
                        savings = dto.emergencyFund.rupees(),
                        goalSavings = repository.goals.value.sumOf { it.saved },
                    )
                }
                _uiState.update { it.copy(isBusy = false, result = result) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isBusy = false, error = e.message) }
            }
        }
    }
}
