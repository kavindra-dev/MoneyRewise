package com.developer.yunay.moneyrewise.ui.screens.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.model.Bill
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UpcomingBillsUiState(
    val bills: List<Bill> = emptyList(),
    /** "Bills before next salary", worked out by the API from your salary day. */
    val total: Long = 0,
    val error: String? = null,
)

/** Figma "10 Upcoming Bills": GET /bills (unpaid bills). */
class UpcomingBillsViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    private val error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<UpcomingBillsUiState> = combine(repository.bills, repository.billsBeforeSalary, error) { bills, total, e ->
        UpcomingBillsUiState(bills, total, e)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UpcomingBillsUiState(repository.bills.value, repository.billsBeforeSalary.value))

    init {
        viewModelScope.launch {
            try { repository.refreshBills() } catch (e: Exception) { error.value = e.message }
        }
    }

    fun errorShown() { error.value = null }
}
