package com.developer.yunay.moneyrewise.ui.screens.addentry

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.developer.yunay.moneyrewise.data.model.GoalType
import com.developer.yunay.moneyrewise.data.model.EntryType
import com.developer.yunay.moneyrewise.data.model.SpendType
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.developer.yunay.moneyrewise.data.model.Spend
import com.developer.yunay.moneyrewise.data.model.RecurringSpend
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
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
    /** Optional "Notes" (Add/Edit spending and goals). */
    val notes: String = "",
    val hasNotes: Boolean = typeOptions.isNotEmpty(),
    /** Shows the "Repeat every month" switch (Add bill, Add spending). */
    val canRepeat: Boolean = false,
    val repeat: Boolean = false,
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
    fun onRepeat(v: Boolean) = _uiState.update { it.copy(repeat = v) }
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
class AddBillViewModel(private val repository: FinanceRepository = FinanceRepository) : EntryFormViewModel(EntryFormState(canRepeat = true)) {
    override suspend fun persist(state: EntryFormState) = repository.addBill(state.date, state.name.trim(), state.amountValue, monthly = state.repeat)
}

/** "Add New Spending" -> POST /expenses (the API files it under a category of the chosen type, from the "Spend for" text). */
class AddSpendViewModel(private val repository: FinanceRepository = FinanceRepository) :
    EntryFormViewModel(EntryFormState(typeOptions = SpendType.entries, canRepeat = true)) {
    override suspend fun persist(state: EntryFormState) {
        val spend = Spend(state.date, state.name.trim(), state.amountValue, note = state.notes.trim())
        // "Repeat every month": the server adds it on this date and then monthly
        if (state.repeat) repository.addRecurringSpend(spend, state.type as SpendType, state.date)
        else repository.addSpend(spend, state.type as SpendType)
    }
}

/**
 * "Edit spending" -> PUT /expenses/{id}. Prefilled from the cached Spending list; the category is kept.
 * "Repeat every month" shows whether a repeating spend with this name on this day exists: turning it on
 * starts one from the next monthly date after today, turning it off stops it (spends already added stay).
 */
class EditSpendViewModel(private val id: Long, private val repository: FinanceRepository = FinanceRepository) :
    EntryFormViewModel(EntryFormState(hasNotes = true, canRepeat = true)) {
    private var original: Spend? = null
    private var repeatingId: Long? = null

    init {
        viewModelScope.launch {
            val spend = find() ?: runCatching { repository.refreshSpending() }.let { find() }
            val repeats = repository.recurring.value ?: runCatching { repository.refreshRecurring() }.let { repository.recurring.value }
            if (spend != null) {
                original = spend
                repeatingId = repeats.orEmpty().firstOrNull { matches(it, spend) }?.id
                _uiState.update {
                    it.copy(
                        date = spend.formDate, name = spend.spendFor, amount = spend.amount.toString(), notes = spend.note,
                        repeat = repeatingId != null,
                    )
                }
            }
        }
    }

    private fun find() = repository.knownSpends().firstOrNull { it.id == id }

    override suspend fun persist(state: EntryFormState) {
        val name = state.name.trim()
        val notes = state.notes.trim()
        repository.updateSpend(id, state.date, name, state.amountValue, notes)
        val spend = original ?: return
        val existing = repeatingId
        when {
            state.repeat && existing == null -> {
                val day = parseFormDate(state.date) ?: parseIso(spend.isoDate) ?: return
                repository.startRepeatingSpend(
                    spend.copy(spendFor = name, amount = state.amountValue, note = notes), nextMonthlyAfter(day, LocalDate.now()),
                )
            }
            state.repeat && existing != null -> repository.updateRecurringSpend(existing, name, state.amountValue, notes)
            !state.repeat && existing != null -> repository.deleteRecurring(existing)
        }
    }

    companion object {
        fun factory(id: Long): ViewModelProvider.Factory = viewModelFactory { initializer { EditSpendViewModel(id) } }

        /** A repeating spend "is" this spend when the name matches and it falls on the spend's day of the month. */
        internal fun matches(r: RecurringSpend, spend: Spend): Boolean {
            val day = parseIso(spend.isoDate)?.dayOfMonth ?: return false
            val lastDay = parseIso(spend.isoDate)!!.lengthOfMonth()
            return r.spendFor.trim().equals(spend.spendFor.trim(), ignoreCase = true) &&
                (r.dayOfMonth == day || (day == lastDay && r.dayOfMonth > lastDay))
        }

        /** The first date on [date]'s day of the month (the last day in shorter months) that is after [today] and after [date]. */
        internal fun nextMonthlyAfter(date: LocalDate, today: LocalDate): LocalDate {
            var m = YearMonth.from(date).plusMonths(1)
            while (true) {
                val d = m.atDay(minOf(date.dayOfMonth, m.lengthOfMonth()))
                if (d.isAfter(today)) return d
                m = m.plusMonths(1)
            }
        }

        private fun parseIso(v: String): LocalDate? = runCatching { LocalDate.parse(v) }.getOrNull()
        private fun parseFormDate(v: String): LocalDate? =
            runCatching { LocalDate.parse(v, DateTimeFormatter.ofPattern("dd/MM/yyyy")) }.getOrNull()
    }
}

/** "Edit goal" -> PUT /goals/{id}. Prefilled from the cached Goals list. */
class EditGoalViewModel(private val id: Long, private val repository: FinanceRepository = FinanceRepository) :
    EntryFormViewModel(EntryFormState(typeOptions = GoalType.entries)) {
    init {
        viewModelScope.launch {
            val goal = find() ?: runCatching { repository.refreshGoals() }.let { find() }
            if (goal != null) _uiState.update {
                it.copy(
                    date = goal.endDate, name = goal.name, amount = goal.target.toString(), notes = goal.note,
                    type = GoalType.entries.firstOrNull { t -> t.apiValue == goal.goalType },
                )
            }
        }
    }

    private fun find() = repository.goals.value.firstOrNull { it.id == id }

    override suspend fun persist(state: EntryFormState) =
        repository.updateGoal(id, state.name.trim(), state.amountValue, state.date, state.type as? GoalType, state.notes.trim())

    companion object {
        fun factory(id: Long): ViewModelProvider.Factory = viewModelFactory { initializer { EditGoalViewModel(id) } }
    }
}

/** "Add New Goal" -> POST /goals */
class AddGoalViewModel(private val repository: FinanceRepository = FinanceRepository) : EntryFormViewModel(EntryFormState(typeOptions = GoalType.entries)) {
    override suspend fun persist(state: EntryFormState) =
        repository.addGoal(state.name.trim(), state.amountValue, state.date, state.type as GoalType, state.notes.trim())
}
