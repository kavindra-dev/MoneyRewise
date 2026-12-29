package com.developer.yunay.moneyrewise.ui.screens.whatif

import androidx.annotation.StringRes
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.util.UiText
import com.developer.yunay.moneyrewise.util.uiText
import com.developer.yunay.moneyrewise.util.uiPlural
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.remote.ExpensesIncreaseDto
import com.developer.yunay.moneyrewise.data.remote.SalaryChangeDto
import com.developer.yunay.moneyrewise.data.remote.SaveExtraDto
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import com.developer.yunay.moneyrewise.data.repository.rupees
import com.developer.yunay.moneyrewise.util.parseAmount
import com.developer.yunay.moneyrewise.util.toRupees
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The three What-if scenarios that share this screen; [routeKey] is the value in the navigation route. */
enum class WhatIfKind(
    val routeKey: String,
    @StringRes val title: Int,
    @StringRes val subtitle: Int,
    @StringRes val inputLabel: Int,
) {
    SalaryChange("salary", R.string.whatif_salary_title, R.string.whatif_salary_subtitle, R.string.whatif_salary_input),
    ExpensesIncrease("expenses", R.string.whatif_expenses_title, R.string.whatif_expenses_subtitle, R.string.whatif_expenses_input),
    SaveExtra("save", R.string.whatif_save_title, R.string.whatif_save_subtitle, R.string.whatif_save_input);

    companion object {
        fun fromRoute(key: String?) = entries.firstOrNull { it.routeKey == key } ?: SalaryChange
    }
}

/** One labelled amount in the result. [emphasis] marks the headline value. */
data class WhatIfRow(val label: UiText, val value: String, val emphasis: Boolean = false, val valueText: UiText? = null)

data class WhatIfResult(
    val rows: List<WhatIfRow>,
    val message: UiText,
    /** True when the outcome is a problem (salary drop, short each month); shown in red instead of green. */
    val isWarning: Boolean,
)

data class WhatIfUiState(
    val kind: WhatIfKind = WhatIfKind.SalaryChange,
    val amount: String = "",
    val result: WhatIfResult? = null,
    val isBusy: Boolean = false,
    val error: String? = null,
) {
    val canCalculate: Boolean get() = amount.parseAmount() > 0 && !isBusy
}

/**
 * 14 What-If Simulator → Salary change, Expenses increase and Save extra.
 * Sends the amount to POST simulator/salary-change, /expenses-increase or /save-extra.
 */
// @JvmOverloads adds the (SavedStateHandle) constructor that viewModel()'s default factory looks for;
// without it the screen crashed on open ("Cannot create an instance of WhatIfViewModel").
class WhatIfViewModel @JvmOverloads constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: FinanceRepository = FinanceRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(WhatIfUiState(kind = WhatIfKind.fromRoute(savedStateHandle["kind"])))
    val uiState: StateFlow<WhatIfUiState> = _uiState.asStateFlow()

    fun onAmount(v: String) = _uiState.update { it.copy(amount = v.filter(Char::isDigit).take(9), result = null) }
    fun errorShown() = _uiState.update { it.copy(error = null) }

    fun calculate() {
        val state = _uiState.value
        if (!state.canCalculate) return
        val amount = state.amount.parseAmount()
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                val result = when (state.kind) {
                    WhatIfKind.SalaryChange -> repository.salaryChange(amount).toResult()
                    WhatIfKind.ExpensesIncrease -> repository.expensesIncrease(amount).toResult()
                    WhatIfKind.SaveExtra -> repository.saveExtra(amount).toResult()
                }
                _uiState.update { it.copy(isBusy = false, result = result) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isBusy = false, error = e.message) }
            }
        }
    }
}

private fun Long.signedRupees() = if (this > 0) "+${toRupees()}" else toRupees()

internal fun SalaryChangeDto.toResult() = WhatIfResult(
    rows = listOf(
        WhatIfRow(uiText(R.string.row_current_salary), currentSalary.rupees().toRupees()),
        WhatIfRow(uiText(R.string.row_new_salary), newSalary.rupees().toRupees()),
        WhatIfRow(uiText(R.string.row_change_each_month), monthlyDifference.rupees().signedRupees(), emphasis = true),
        WhatIfRow(uiText(R.string.setup_save_grow_target), newTargets.saveGrowTarget.rupees().toRupees()),
        WhatIfRow(uiText(R.string.setup_essentials_target), newTargets.essentialsTarget.rupees().toRupees()),
        WhatIfRow(uiText(R.string.setup_buffer_target), newTargets.bufferTarget.rupees().toRupees()),
        WhatIfRow(uiText(R.string.row_savings_change_year), yearlySavingsChange.rupees().signedRupees()),
    ),
    message = if (monthlyDifference >= 0) uiText(R.string.whatif_salary_up_message, yearlySavingsChange.rupees().toRupees())
              else uiText(R.string.whatif_salary_down_message, newTargets.essentialsTarget.rupees().toRupees()),
    isWarning = monthlyDifference < 0,
)

internal fun ExpensesIncreaseDto.toResult() = WhatIfResult(
    rows = listOf(
        WhatIfRow(uiText(R.string.row_expenses_now), currentMonthlyExpenses.rupees().toRupees()),
        WhatIfRow(uiText(R.string.row_expenses_after), newMonthlyExpenses.rupees().toRupees()),
        WhatIfRow(uiText(R.string.row_available_after), newAvailable.rupees().toRupees(), emphasis = true),
        WhatIfRow(uiText(R.string.row_extra_cost_year), yearlyImpact.rupees().toRupees()),
    ),
    message = if (newAvailable < 0) uiText(R.string.whatif_expenses_short_message, (-newAvailable).rupees().toRupees())
              else uiText(R.string.whatif_expenses_ok_message, newAvailable.rupees().toRupees(), yearlyImpact.rupees().toRupees()),
    isWarning = newAvailable < 0,
)

internal fun SaveExtraDto.toResult() = WhatIfResult(
    rows = buildList {
        add(WhatIfRow(uiPlural(R.plurals.row_saved_in_months, months), totalValue.rupees().toRupees(), emphasis = true))
        if (returns > 0) add(WhatIfRow(uiText(R.string.row_returns), returns.rupees().toRupees()))
        goals.forEach { g ->
            g.monthsWithExtraOnly?.let { m ->
                add(WhatIfRow(uiText(R.string.row_goal_reached_in, g.name), "", valueText = uiPlural(R.plurals.duration_months, m)))
            }
        }
    },
    message = uiPlural(R.plurals.whatif_save_message, months, months, monthlyAmount.rupees().toRupees(), totalValue.rupees().toRupees()),
    isWarning = false,
)
