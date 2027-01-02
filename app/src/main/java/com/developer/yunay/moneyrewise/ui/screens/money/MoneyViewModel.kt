package com.developer.yunay.moneyrewise.ui.screens.money

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.money.MoneyAccount
import com.developer.yunay.moneyrewise.data.money.MoneyData
import com.developer.yunay.moneyrewise.data.money.MoneyOverview
import com.developer.yunay.moneyrewise.data.money.SliceKind
import com.developer.yunay.moneyrewise.data.money.WealthKind
import com.developer.yunay.moneyrewise.data.model.FinancialSetup
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import com.developer.yunay.moneyrewise.util.UiText
import com.developer.yunay.moneyrewise.util.uiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MoneyUiState(
    /** Null until GET /money has loaded. */
    val overview: MoneyOverview? = null,
    val money: MoneyData? = null,
    val setup: FinancialSetup = FinancialSetup(),
    val isLoading: Boolean = false,
    /** True while a save or delete is being sent. */
    val isSaving: Boolean = false,
    val error: String? = null,
    val message: UiText? = null,
)

/**
 * Shared by Home, the cash forecast, money score, My money, the goal planner and the EMI check:
 * the [MoneyOverview] the engine works out from the repository's data, plus the saves.
 */
class MoneyViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {

    private data class Status(val loading: Boolean = false, val saving: Boolean = false, val error: String? = null, val message: UiText? = null)
    private val status = MutableStateFlow(Status())

    val uiState: StateFlow<MoneyUiState> = combine(repository.overview, repository.money, repository.setup, status) { o, m, s, st ->
        MoneyUiState(o, m, s, st.loading, st.saving, st.error, st.message)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MoneyUiState())

    init { refresh() }

    fun refresh() {
        if (status.value.loading) return
        status.update { it.copy(loading = true) }
        viewModelScope.launch {
            try {
                repository.refreshOverview()
                status.update { it.copy(loading = false) }
            } catch (e: Exception) {
                status.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    fun errorShown() = status.update { it.copy(error = null, message = null) }

    fun saveCushion(value: Long?, onDone: () -> Unit = {}) = save(uiText(R.string.money_saved), onDone) { repository.saveCushion(value) }

    fun saveAccounts(accounts: List<MoneyAccount>, onDone: () -> Unit) =
        save(uiText(R.string.money_balances_saved), onDone) { repository.saveAccounts(accounts) }

    fun saveItem(kind: WealthKind, id: Long, body: Map<String, Any>, onDone: () -> Unit) =
        save(uiText(R.string.money_saved), onDone) { repository.saveWealthItem(kind, id, body) }

    fun deleteItem(kind: WealthKind, id: Long, onDone: () -> Unit) =
        save(uiText(R.string.money_deleted), onDone) { repository.deleteWealthItem(kind, id) }

    fun setPriority(goalId: Long, priority: Int) = save(null, {}) { repository.setGoalPriority(goalId, priority) }

    /** Adds the safety fund goal: three months of essential costs, rounded up to ₹1,000. */
    fun createSafetyFund(name: String, onDone: () -> Unit = {}) {
        val target = safetyFundTarget(uiState.value) ?: return
        save(uiText(R.string.safety_created), onDone) { repository.createSafetyFund(name, target) }
    }

    private fun save(done: UiText?, onDone: () -> Unit, block: suspend () -> Unit) {
        if (status.value.saving) return
        status.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                block()
                status.update { it.copy(saving = false, message = done) }
                onDone()
            } catch (e: Exception) {
                status.update { it.copy(saving = false, error = e.message) }
            }
        }
    }

    companion object {
        /** 3 × monthly essentials (from the plan, else bills + everyday plan), in whole thousands; null with nothing to go on. */
        fun safetyFundTarget(state: MoneyUiState): Long? {
            val circle = state.overview?.circle
            val monthly = state.setup.essentialTarget.takeIf { it > 0 }
                ?: circle?.let { (it.slices[SliceKind.MUST_PAY] ?: 0) + (it.slices[SliceKind.EVERYDAY] ?: 0) }
                ?: return null
            if (monthly <= 0) return null
            return (monthly * 3 + 999) / 1000 * 1000
        }
    }
}
