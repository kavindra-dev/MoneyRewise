package com.developer.yunay.moneyrewise.ui.screens.spending

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.model.SpendCategory
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SpendingUiState(
    val categories: List<SpendCategory> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

/** Figma "09 Spending": GET /spending (this month vs the usual 3-month pattern). */
class SpendingViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    private val loading = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SpendingUiState> = combine(repository.categories, loading, error) { cats, l, e ->
        SpendingUiState(cats, l, e)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SpendingUiState(repository.categories.value))

    init { refresh() }

    fun refresh() {
        loading.value = true
        viewModelScope.launch {
            try { repository.refreshSpending() } catch (e: Exception) { error.value = e.message }
            loading.value = false
        }
    }

    fun errorShown() { error.value = null }
}
