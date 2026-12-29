package com.developer.yunay.moneyrewise.ui.screens.home

import androidx.annotation.StringRes
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.util.UiText
import com.developer.yunay.moneyrewise.util.uiText
import com.developer.yunay.moneyrewise.data.model.SpendCategory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.model.HomeInsight
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import com.developer.yunay.moneyrewise.util.toRupees
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime

data class HomeUiState(
    @StringRes val greeting: Int = R.string.greeting_morning,
    val name: String = "",
    val status: String = "",
    val onTrack: Boolean = true,
    val availableThisMonth: Long = 0,
    val income: Long = 0,
    val essentials: Long = 0,
    val spending: Long = 0,
    val savings: Long = 0,
    /** Donut slices: Save & Grow spending (SIP, FD…) and money added to goals this month. */
    val saveGrowSpending: Long = 0,
    val goalsSaved: Long = 0,
    val insight: HomeInsight? = null,
    /** This month's figures for the insight's category, so its text can be written in the user's language. */
    val insightCategory: SpendCategory? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val message: UiText? = null,
)

/** Figma "08 Home Dashboard": every figure comes from GET /home. */
class HomeViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {

    private val status = MutableStateFlow(Status())
    private data class Status(val isLoading: Boolean = false, val error: String? = null, val message: UiText? = null)

    val uiState: StateFlow<HomeUiState> = combine(repository.home, repository.profile, status, repository.categories) { home, profile, st, categories ->
        HomeUiState(
            greeting = greetingFor(LocalTime.now().hour),
            name = home.firstName.ifBlank { profile.firstName },
            status = home.statusText,
            onTrack = home.onTrack,
            availableThisMonth = home.availableThisMonth,
            income = home.income,
            essentials = home.essentials,
            spending = home.spending,
            savings = home.savings,
            saveGrowSpending = home.saveGrowSpending,
            goalsSaved = home.goalSavings,
            insight = home.insight,
            insightCategory = home.insight?.let { i -> categories.firstOrNull { it.categoryId == i.categoryId } },
            isLoading = st.isLoading,
            error = st.error,
            message = st.message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init { refresh() }

    fun refresh() {
        status.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            try {
                // Spending too, for the insight card's figures; the card still shows if this fails.
                launch { runCatching { repository.refreshSpending() } }
                repository.refreshHome()
                status.update { it.copy(isLoading = false) }
            } catch (e: Exception) {
                status.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    /** "Set ₹2,000 food limit →" on the insight card. */
    fun applySuggestedLimit() {
        val insight = uiState.value.insight ?: return
        viewModelScope.launch {
            try {
                repository.setCategoryLimit(insight.categoryId, insight.suggestedLimit)
                status.update { it.copy(message = uiText(R.string.home_limit_saved, insight.suggestedLimit.toRupees())) }
            } catch (e: Exception) {
                status.update { it.copy(error = e.message) }
            }
        }
    }

    fun errorShown() = status.update { it.copy(error = null, message = null) }

    private fun greetingFor(hour: Int) = when (hour) {
        in 5..11 -> R.string.greeting_morning
        in 12..16 -> R.string.greeting_afternoon
        else -> R.string.greeting_evening
    }
}
