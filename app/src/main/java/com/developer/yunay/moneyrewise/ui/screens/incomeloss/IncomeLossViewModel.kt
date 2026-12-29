package com.developer.yunay.moneyrewise.ui.screens.incomeloss

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.remote.IncomeLossDto
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import com.developer.yunay.moneyrewise.data.repository.rupees
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class IncomeLossResult(
    val months: Int,
    val essentialMonthly: Long,
    val requirement: Long,
    val emergencyFund: Long,
    val shortfall: Long,
    val monthsCovered: Int,
)

data class IncomeLossUiState(
    val months: String = "3",
    val result: IncomeLossResult? = null,
    val isBusy: Boolean = false,
    val error: String? = null,
) {
    val monthsValue: Int get() = months.toIntOrNull() ?: 0
    val canCalculate: Boolean get() = monthsValue in 1..60 && !isBusy
}

/** Figma "15 Income Loss": POST /simulator/income-loss — how long existing savings cover essential costs. */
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
                val dto = repository.incomeLoss(state.monthsValue)
                _uiState.update { it.copy(isBusy = false, result = dto.toResult()) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isBusy = false, error = e.message) }
            }
        }
    }
}

internal fun IncomeLossDto.toResult() = IncomeLossResult(
    months = months,
    essentialMonthly = essentialMonthlyExpenses.rupees(),
    requirement = requirement.rupees(),
    emergencyFund = emergencyFund.rupees(),
    shortfall = shortfall.rupees(),
    monthsCovered = (monthsCovered ?: 0.0).roundToInt(),
)
