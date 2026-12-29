package com.developer.yunay.moneyrewise.ui.screens.onboarding

import androidx.annotation.StringRes
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.util.UiText
import com.developer.yunay.moneyrewise.util.uiText
import com.developer.yunay.moneyrewise.util.toRupees
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.model.FinancialSetup
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import com.developer.yunay.moneyrewise.navigation.SetupMode
import com.developer.yunay.moneyrewise.util.parseAmount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SetupField(@StringRes val label: Int) {
    MonthlySalary(R.string.setup_monthly_salary),
    CurrentBalance(R.string.setup_current_balance),
    SaveGrowTarget(R.string.setup_save_grow_target),
    EssentialTarget(R.string.setup_essentials_target),
    BufferTarget(R.string.setup_buffer_target),
    ExistingSavings(R.string.setup_existing_savings),
    ExistingDebt(R.string.setup_existing_debt),
}

data class FinancialSetupUiState(
    val mode: SetupMode = SetupMode.RECOMMENDED,
    /** Raw text per field so the user can type freely. */
    val values: Map<SetupField, String> = emptyMap(),
    /** In RECOMMENDED mode the targets are only shown after "Submit". */
    val targetsRevealed: Boolean = false,
    val isBusy: Boolean = false,
    val error: String? = null,
) {
    fun amount(field: SetupField): Long = values[field].orEmpty().parseAmount()

    val visibleFields: List<SetupField>
        get() = if (mode == SetupMode.RECOMMENDED && !targetsRevealed)
            listOf(SetupField.MonthlySalary, SetupField.CurrentBalance)
        else SetupField.entries

    @get:StringRes val primaryLabel: Int get() = if (mode == SetupMode.RECOMMENDED && !targetsRevealed) R.string.setup_show_plan else R.string.action_save

    val canSubmit: Boolean get() = amount(SetupField.MonthlySalary) > 0 && !isBusy

    /** Shown in custom/edit mode when the three targets don't add up to the salary. */
    val allocationHint: UiText?
        get() {
            if (visibleFields.size < SetupField.entries.size) return null
            val total = amount(SetupField.SaveGrowTarget) + amount(SetupField.EssentialTarget) + amount(SetupField.BufferTarget)
            val salary = amount(SetupField.MonthlySalary)
            return when {
                salary == 0L -> null
                total > salary -> uiText(R.string.setup_over_salary)
                total < salary -> uiText(R.string.setup_unallocated, (salary - total).toRupees())
                else -> null
            }
        }
}

class FinancialSetupViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val repository = FinanceRepository
    private val mode = savedStateHandle.get<String>("mode")
        ?.let { runCatching { SetupMode.valueOf(it) }.getOrNull() } ?: SetupMode.RECOMMENDED

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<FinancialSetupUiState> = _uiState.asStateFlow()

    init {
        // Profile > Financial plan: show what is saved on the server.
        if (mode == SetupMode.EDIT) viewModelScope.launch {
            try {
                val saved = repository.loadPlan()
                _uiState.update { it.copy(values = saved.toFieldMap()) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun errorShown() = _uiState.update { it.copy(error = null) }

    private fun initialState(): FinancialSetupUiState {
        val saved = repository.setup.value
        val values: Map<SetupField, String> = when (mode) {
            SetupMode.EDIT -> saved.toFieldMap()
            SetupMode.CUSTOM -> SetupField.entries.associateWith { "" } +
                mapOf(SetupField.ExistingSavings to "0", SetupField.ExistingDebt to "0")
            SetupMode.RECOMMENDED -> SetupField.entries.associateWith { "" }
        }
        return FinancialSetupUiState(mode = mode, values = values)
    }

    fun onValueChange(field: SetupField, raw: String) {
        val digits = raw.filter(Char::isDigit).take(10)
        _uiState.update { it.copy(values = it.values + (field to digits)) }
    }

    /**
     * RECOMMENDED, first tap ("Submit"): fills in the 40-30-30 targets on screen and returns false.
     * Otherwise ("Save"): PUT /plan and [onSaved] once the server has stored it; returns true when a save started.
     */
    fun onPrimaryAction(onSaved: () -> Unit = {}): Boolean {
        val state = _uiState.value
        if (!state.canSubmit) return false
        if (state.mode == SetupMode.RECOMMENDED && !state.targetsRevealed) {
            val salary = state.amount(SetupField.MonthlySalary)
            _uiState.update {
                it.copy(
                    targetsRevealed = true,
                    values = it.values + mapOf(
                        SetupField.SaveGrowTarget to (salary * 40 / 100).toString(),
                        SetupField.EssentialTarget to (salary * 30 / 100).toString(),
                        SetupField.BufferTarget to (salary * 30 / 100).toString(),
                        SetupField.ExistingSavings to it.values[SetupField.ExistingSavings].orEmpty().ifEmpty { "0" },
                        SetupField.ExistingDebt to it.values[SetupField.ExistingDebt].orEmpty().ifEmpty { "0" },
                    )
                )
            }
            return false
        }
        val setup = state.toSetup()
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                repository.saveSetup(setup, custom = !setup.isFortyThirtyThirty())
                _uiState.update { it.copy(isBusy = false) }
                onSaved()
            } catch (e: Exception) {
                _uiState.update { it.copy(isBusy = false, error = e.message) }
            }
        }
        return true
    }

    private fun FinancialSetup.toFieldMap() = mapOf(
        SetupField.MonthlySalary to monthlySalary.toString(),
        SetupField.CurrentBalance to currentBalance.toString(),
        SetupField.SaveGrowTarget to saveGrowTarget.toString(),
        SetupField.EssentialTarget to essentialTarget.toString(),
        SetupField.BufferTarget to bufferTarget.toString(),
        SetupField.ExistingSavings to existingSavings.toString(),
        SetupField.ExistingDebt to existingDebt.toString(),
    )
}

internal fun FinancialSetupUiState.toSetup() = FinancialSetup(
    monthlySalary = amount(SetupField.MonthlySalary),
    currentBalance = amount(SetupField.CurrentBalance),
    saveGrowTarget = amount(SetupField.SaveGrowTarget),
    essentialTarget = amount(SetupField.EssentialTarget),
    bufferTarget = amount(SetupField.BufferTarget),
    existingSavings = amount(SetupField.ExistingSavings),
    existingDebt = amount(SetupField.ExistingDebt),
)

/** True when the targets are exactly the 40-30-30 split of the salary (saved as plan_type "40_30_30"). */
internal fun FinancialSetup.isFortyThirtyThirty(): Boolean =
    saveGrowTarget == monthlySalary * 40 / 100 &&
        essentialTarget == monthlySalary * 30 / 100 &&
        bufferTarget == monthlySalary * 30 / 100
