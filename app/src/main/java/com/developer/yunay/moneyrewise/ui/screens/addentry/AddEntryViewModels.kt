package com.developer.yunay.moneyrewise.ui.screens.addentry

import com.developer.yunay.moneyrewise.data.model.GoalType
import com.developer.yunay.moneyrewise.data.model.EntryType
import com.developer.yunay.moneyrewise.data.model.SpendType
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.model.Spend
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import com.developer.yunay.moneyrewise.util.parseAmount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Shared form state for the three "Add new …" screens: a date (dd/MM/yyyy), a name and an amount. */
data class EntryFormState(
    val date: String = "",
    val name: String = "",
    val amount: String = "",
    /** The dropdown at the top (Add New Spending / Add New Goal); empty on screens without one. */
    val typeOptions: List<EntryType> = emptyList(),
    val type: EntryType? = null,
    /** Optional "Notes" (shown with the dropdown). */
    val notes: String = "",
    val isBusy: Boolean = false,
    val error: String? = null,
) {
    val amountValue: Long get() = amount.parseAmount()
    val needsType: Boolean get() = typeOptions.isNotEmpty()
    val isValid: Boolean get() = (!needsType || type != null) && date.isNotBlank() && name.isNotBlank() && amountValue > 0 && !isBusy
}

abstract class EntryFormViewModel(initial: EntryFormState = EntryFormState()) : ViewModel() {
    protected val _uiState = MutableStateFlow(initial)
    val uiState: StateFlow<EntryFormState> = _uiState.asStateFlow()

    fun onDate(v: String) = _uiState.update { it.copy(date = v) }
    fun onName(v: String) = _uiState.update { it.copy(name = v) }
    fun onType(v: EntryType) = _uiState.update { it.copy(type = v) }
    fun onNotes(v: String) = _uiState.update { it.copy(notes = v.take(255)) }
    fun onAmount(v: String) = _uiState.update { it.copy(amount = v.filter(Char::isDigit).take(10)) }
    fun errorShown() = _uiState.update { it.copy(error = null) }

    /** "Save": sends the entry to the API, then [onSaved] once the server has stored it. */
    fun save(onSaved: () -> Unit) {
        val s = _uiState.value
        if (!s.isValid) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                persist(s)
                _uiState.update { it.copy(isBusy = false) }
                onSaved()
            } catch (e: Exception) {
                _uiState.update { it.copy(isBusy = false, error = e.message) }
            }
        }
    }

    protected abstract suspend fun persist(state: EntryFormState)
}

/** "Add New Upcoming Bill" -> POST /bills */
class AddBillViewModel(private val repository: FinanceRepository = FinanceRepository) : EntryFormViewModel() {
    override suspend fun persist(state: EntryFormState) = repository.addBill(state.date, state.name.trim(), state.amountValue)
}

/** "Add New Spending" -> POST /expenses (the API files it under a category of the chosen type, from the "Spend for" text). */
class AddSpendViewModel(private val repository: FinanceRepository = FinanceRepository) : EntryFormViewModel(EntryFormState(typeOptions = SpendType.entries)) {
    override suspend fun persist(state: EntryFormState) =
        repository.addSpend(Spend(state.date, state.name.trim(), state.amountValue, note = state.notes.trim()), state.type as SpendType)
}

/** "Add New Goal" -> POST /goals */
class AddGoalViewModel(private val repository: FinanceRepository = FinanceRepository) : EntryFormViewModel(EntryFormState(typeOptions = GoalType.entries)) {
    override suspend fun persist(state: EntryFormState) =
        repository.addGoal(state.name.trim(), state.amountValue, state.date, state.type as GoalType, state.notes.trim())
}
