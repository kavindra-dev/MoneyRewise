package com.developer.yunay.moneyrewise.ui.screens.detail

import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.util.UiText
import com.developer.yunay.moneyrewise.util.uiText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import com.developer.yunay.moneyrewise.data.model.GoalContribution
import com.developer.yunay.moneyrewise.util.toRupees
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** The screen a detail was opened from; it decides which list the item is looked up in and how it is labelled. */
enum class DetailSource { Spending, Goal, Bill }

data class ItemDetailUiState(
    val item: ItemDetail? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    /** Id of the contribution being removed, or null. */
    val removingContributionId: Long? = null,
    /** True while "Add money" is being sent to the API. */
    val isAddingMoney: Boolean = false,
    /** "₹2,000 added to Trip to GOA", shown once after money was added. */
    val message: UiText? = null,
    /** True while a spend is being deleted or a bill marked as paid. */
    val isDeleting: Boolean = false,
)

/** Finds item [id] in the list that belongs to [source] and maps it to what the detail screen shows. */
class ItemDetailViewModel(
    private val source: DetailSource,
    private val id: Long,
    private val repository: FinanceRepository = FinanceRepository,
) : ViewModel() {
    private val loading = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)

    private val item = when (source) {
        // This month's spends, or those of another month picked on the Spending tab
        DetailSource.Spending -> combine(repository.categories, repository.shownCategories) { now, shown ->
            (now + shown).asSequence().flatMap { it.spends }.firstOrNull { it.id == id }
                ?.let { ItemDetail(it.spendFor, "Date", it.longDate, "Amount", it.amount, it.note) }
        }
        DetailSource.Goal -> combine(repository.goals, repository.goalContributions) { goals, history ->
            goals.firstOrNull { it.id == id }
                ?.let {
                    ItemDetail(
                        it.name, "End date", it.longEndDate, "Target", it.target, it.note,
                        goal = GoalSavings(it.saved, it.target, it.progress, history[id]),
                    )
                }
        }
        DetailSource.Bill -> repository.bills.map { bills ->
            bills.firstOrNull { it.id == id }
                ?.let { ItemDetail(it.name, "Due date", it.longDate, "Amount", it.amount, "", monthly = it.monthly, overdue = it.isOverdue) }
        }
    }

    private val adding = MutableStateFlow(false)
    private val message = MutableStateFlow<UiText?>(null)
    private val removing = MutableStateFlow<Long?>(null)
    private val deleting = MutableStateFlow(false)

    val uiState: StateFlow<ItemDetailUiState> = combine(
        combine(item, loading, error, ::Triple),
        adding, message, removing, deleting,
    ) { (i, l, e), a, m, r, d ->
        ItemDetailUiState(i, l, e, r, a, m, d)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ItemDetailUiState(isLoading = true))

    init { refresh() }

    /** Reloads the source list so the screen also works when nothing is cached (e.g. after the app was restarted). */
    private fun refresh() {
        loading.value = true
        viewModelScope.launch {
            try {
                when (source) {
                    DetailSource.Spending -> repository.refreshSpending()
                    DetailSource.Goal -> coroutineScope {
                        launch { repository.refreshGoals() }
                        launch { repository.refreshGoalContributions(id) }
                    }
                    DetailSource.Bill -> repository.refreshBills()
                }
            } catch (e: Exception) {
                error.value = e.message
            }
            loading.value = false
        }
    }

    fun errorShown() { error.value = null }

    fun messageShown() { message.value = null }

    /** Removes [contribution] (after the user confirmed), then calls [onRemoved] (closes the dialog). */
    fun removeContribution(contribution: GoalContribution, onRemoved: () -> Unit) {
        if (source != DetailSource.Goal || removing.value != null) return
        removing.value = contribution.id
        viewModelScope.launch {
            try {
                repository.removeGoalContribution(id, contribution.id)
                val name: Any = repository.goals.value.firstOrNull { it.id == id }?.name ?: uiText(R.string.your_goal)
                message.value = uiText(R.string.money_removed, contribution.amount.toRupees(), name)
                onRemoved()
            } catch (e: Exception) {
                error.value = e.message
            }
            removing.value = null
        }
    }

    /** Deletes this spend (after the user confirmed), then calls [onDeleted] (leaves the screen). */
    fun deleteSpend(onDeleted: () -> Unit) {
        if (source != DetailSource.Spending || deleting.value) return
        deleting.value = true
        viewModelScope.launch {
            try {
                repository.deleteSpend(id)
                onDeleted()
            } catch (e: Exception) {
                error.value = e.message
            }
            deleting.value = false
        }
    }

    /** "Mark as paid" on a bill, then [onPaid] (leaves the screen; a monthly bill comes back next month). */
    fun payBill(onPaid: () -> Unit) {
        if (source != DetailSource.Bill || deleting.value) return
        deleting.value = true
        viewModelScope.launch {
            try {
                repository.payBill(id)
                onPaid()
            } catch (e: Exception) {
                error.value = e.message
            }
            deleting.value = false
        }
    }

    /** "Add money" on a goal: adds [amount] to its saved total, then calls [onAdded] (closes the dialog). */
    fun addMoney(amount: Long, onAdded: () -> Unit) {
        if (source != DetailSource.Goal || amount <= 0 || adding.value) return
        adding.value = true
        viewModelScope.launch {
            try {
                repository.addToGoal(id, amount)
                val name: Any = repository.goals.value.firstOrNull { it.id == id }?.name ?: uiText(R.string.your_goal)
                message.value = uiText(R.string.money_added, amount.toRupees(), name)
                onAdded()
            } catch (e: Exception) {
                error.value = e.message
            }
            adding.value = false
        }
    }

    companion object {
        fun factory(source: DetailSource, id: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer { ItemDetailViewModel(source, id) }
        }
    }
}
