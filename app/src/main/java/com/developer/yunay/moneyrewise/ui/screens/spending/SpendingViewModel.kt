package com.developer.yunay.moneyrewise.ui.screens.spending

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.model.RecurringSpend
import com.developer.yunay.moneyrewise.data.model.SpendCategory
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class SpendingUiState(
    val categories: List<SpendCategory> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    /** The month shown; the month filter at the top changes it. */
    val month: YearMonth = YearMonth.now(),
    /** Repeating spends still to come this month (only when this month is shown). */
    val repeatsLater: List<RecurringSpend> = emptyList(),
) {
    val isThisMonth: Boolean get() = month == YearMonth.now()
    /** The filter goes back up to two years. */
    val canGoBack: Boolean get() = month > YearMonth.now().minusMonths(24)
}

/** Figma "09 Spending": GET /spending (the month vs the usual 3-month pattern), for this month or one picked. */
class SpendingViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    private val loading = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SpendingUiState> = combine(
        repository.shownCategories, repository.spendingMonth, repository.recurring, loading, error,
    ) { cats, month, repeats, l, e ->
        val shown = month ?: YearMonth.now()
        SpendingUiState(cats, l, e, shown, if (month == null) repeatsLater(repeats.orEmpty()) else emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SpendingUiState(repository.categories.value))

    init {
        refresh()
        viewModelScope.launch { runCatching { repository.refreshRecurring() } }
    }

    fun refresh() = load(repository.spendingMonth.value)

    private fun load(month: YearMonth?) {
        loading.value = true
        viewModelScope.launch {
            try {
                if (month == null) repository.refreshSpending() else repository.showSpendingMonth(month)
            } catch (e: Exception) { error.value = e.message }
            loading.value = false
        }
    }

    fun previousMonth() {
        val s = uiState.value
        if (s.canGoBack && !loading.value) showMonth(s.month.minusMonths(1))
    }

    fun nextMonth() {
        val s = uiState.value
        if (!s.isThisMonth && !loading.value) showMonth(s.month.plusMonths(1))
    }

    fun thisMonth() = showMonth(YearMonth.now())

    private fun showMonth(month: YearMonth) {
        loading.value = true
        viewModelScope.launch {
            try {
                repository.showSpendingMonth(month)
                if (month == YearMonth.now()) repository.refreshSpending()
            } catch (e: Exception) { error.value = e.message }
            loading.value = false
        }
    }

    fun errorShown() { error.value = null }

    companion object {
        /** Active repeating spends whose next day is later this month: they are added on that day. */
        internal fun repeatsLater(all: List<RecurringSpend>, today: LocalDate = LocalDate.now()): List<RecurringSpend> =
            all.filter { r ->
                val next = runCatching { LocalDate.parse(r.nextIso) }.getOrNull()
                r.active && next != null && next.isAfter(today) && YearMonth.from(next) == YearMonth.from(today)
            }.sortedBy { it.nextIso }
    }
}
