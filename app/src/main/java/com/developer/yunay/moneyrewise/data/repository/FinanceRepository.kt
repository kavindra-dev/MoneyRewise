package com.developer.yunay.moneyrewise.data.repository

import com.developer.yunay.moneyrewise.data.model.RecurringSpend
import com.developer.yunay.moneyrewise.data.model.MonthReport
import com.developer.yunay.moneyrewise.data.model.GoalType
import com.developer.yunay.moneyrewise.data.model.SpendType
import com.developer.yunay.moneyrewise.data.model.AppNotification
import com.developer.yunay.moneyrewise.data.model.Bill
import com.developer.yunay.moneyrewise.data.model.FinancialSetup
import com.developer.yunay.moneyrewise.data.model.Goal
import com.developer.yunay.moneyrewise.data.model.GoalContribution
import com.developer.yunay.moneyrewise.data.model.HomeInsight
import com.developer.yunay.moneyrewise.data.model.HomeSummary
import com.developer.yunay.moneyrewise.data.model.NextStep
import com.developer.yunay.moneyrewise.data.model.Spend
import com.developer.yunay.moneyrewise.data.model.SpendCategory
import com.developer.yunay.moneyrewise.data.model.SpendTrend
import com.developer.yunay.moneyrewise.data.model.UserProfile
import com.developer.yunay.moneyrewise.data.remote.ApiClient
import com.developer.yunay.moneyrewise.data.remote.CanIBuyDto
import com.developer.yunay.moneyrewise.data.remote.ExpensesIncreaseDto
import com.developer.yunay.moneyrewise.data.remote.IncomeLossDto
import com.developer.yunay.moneyrewise.data.remote.PlanDto
import com.developer.yunay.moneyrewise.data.remote.SalaryChangeDto
import com.developer.yunay.moneyrewise.data.remote.SaveExtraDto
import com.developer.yunay.moneyrewise.data.remote.SendOtpDto
import com.developer.yunay.moneyrewise.data.remote.UserDto
import com.developer.yunay.moneyrewise.data.money.BillDue
import com.developer.yunay.moneyrewise.data.money.GoalInput
import com.developer.yunay.moneyrewise.data.money.GoalSetting
import com.developer.yunay.moneyrewise.data.money.IncomeSource
import com.developer.yunay.moneyrewise.data.money.Investment
import com.developer.yunay.moneyrewise.data.money.Loan
import com.developer.yunay.moneyrewise.data.money.MoneyAccount
import com.developer.yunay.moneyrewise.data.money.MoneyData
import com.developer.yunay.moneyrewise.data.money.MoneyEngine
import com.developer.yunay.moneyrewise.data.money.MoneyOverview
import com.developer.yunay.moneyrewise.data.money.PlanInput
import com.developer.yunay.moneyrewise.data.money.RepeatSpend
import com.developer.yunay.moneyrewise.data.money.WealthKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Single source of truth for the app's data, backed by the PHP API.
 * Screens observe the StateFlows; the suspend functions call the API and refresh those flows.
 * Every suspend function throws [com.developer.yunay.moneyrewise.data.remote.ApiException] on failure.
 */
object FinanceRepository {

    private val _profile = MutableStateFlow(UserProfile())
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private val _setup = MutableStateFlow(FinancialSetup())
    val setup: StateFlow<FinancialSetup> = _setup.asStateFlow()

    private val _home = MutableStateFlow(HomeSummary())
    val home: StateFlow<HomeSummary> = _home.asStateFlow()

    private val _categories = MutableStateFlow<List<SpendCategory>>(emptyList())
    val categories: StateFlow<List<SpendCategory>> = _categories.asStateFlow()

    /** The month the Spending tab shows; null = this month (the list in [categories]). */
    private val _spendingMonth = MutableStateFlow<java.time.YearMonth?>(null)
    val spendingMonth: StateFlow<java.time.YearMonth?> = _spendingMonth.asStateFlow()
    private val _pastCategories = MutableStateFlow<List<SpendCategory>>(emptyList())

    /** What the Spending tab and its detail screens list: this month's spends, or those of the month picked. */
    val shownCategories: Flow<List<SpendCategory>> =
        combine(_spendingMonth, _categories, _pastCategories) { month, now, past -> if (month == null) now else past }

    /** Every spend we have in memory (this month and the month being looked at), for detail and edit screens. */
    fun knownSpends(): Sequence<Spend> = (_categories.value + _pastCategories.value).asSequence().flatMap { it.spends }

    private val _bills = MutableStateFlow<List<Bill>>(emptyList())
    val bills: StateFlow<List<Bill>> = _bills.asStateFlow()

    /** "Bills before next salary" total from the API (unpaid bills due before the next salary). */
    private val _billsBeforeSalary = MutableStateFlow(0L)
    val billsBeforeSalary: StateFlow<Long> = _billsBeforeSalary.asStateFlow()

    private val _recurring = MutableStateFlow<List<RecurringSpend>?>(null)
    /** Repeating spends; null until loaded. */
    val recurring: StateFlow<List<RecurringSpend>?> = _recurring.asStateFlow()

    private val _goals = MutableStateFlow<List<Goal>>(emptyList())
    val goals: StateFlow<List<Goal>> = _goals.asStateFlow()

    /** Contribution history per goal id, loaded when a goal's detail screen opens. */
    private val _goalContributions = MutableStateFlow<Map<Long, List<GoalContribution>>>(emptyMap())
    val goalContributions: StateFlow<Map<Long, List<GoalContribution>>> = _goalContributions.asStateFlow()

    private val _money = MutableStateFlow<MoneyData?>(null)

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    val isSignedIn: Boolean get() = ApiClient.isSignedIn

    // ---- Sign in (03, 04) --------------------------------------------------------------------

    /** Remembers the number typed on Sign In, for the OTP screen. */
    fun setPhone(countryCode: String, formattedNumber: String) =
        _profile.update { it.copy(phoneCountryCode = countryCode, phoneNumber = formattedNumber) }

    /** Sends (or re-sends) the 6-digit code. Returns the server's reply, incl. debug_otp while testing. */
    suspend fun sendOtp(): SendOtpDto {
        val p = _profile.value
        return ApiClient.call { sendOtp(mapOf("country_code" to p.phoneCountryCode, "mobile" to p.phoneNumber.digits())) }
    }

    /** Verifies the code, stores the token and returns which screen comes next. */
    suspend fun verifyOtp(code: String): NextStep {
        val p = _profile.value
        val auth = ApiClient.call {
            verifyOtp(mapOf("country_code" to p.phoneCountryCode, "mobile" to p.phoneNumber.digits(), "code" to code, "device_name" to "Android"))
        }
        ApiClient.token = auth.token
        applyUser(auth.user)
        return auth.user.nextStep()
    }

    /** On launch with a saved token: reloads the user and says where to go. */
    suspend fun restoreSession(): NextStep {
        val user = ApiClient.call { me() }
        applyUser(user)
        if (user.nextStep() == NextStep.HOME) runCatching { loadPlan() }
        return user.nextStep()
    }

    suspend fun logout() {
        runCatching { ApiClient.call { logout() } }
        ApiClient.token = null
        clearCache()
    }

    // ---- Account: suspend, enable, delete (Profile > Personal information) ------------------

    /** The account becomes view-only until [reactivateAccount]. */
    suspend fun suspendAccount() = applyUser(ApiClient.call { suspendAccount() })

    suspend fun reactivateAccount() = applyUser(ApiClient.call { reactivateAccount() })

    /** Deletes the account and all its data on the server, then clears the session on the phone. */
    suspend fun deleteAccount() {
        ApiClient.call { deleteAccount(mapOf("confirm" to "DELETE")) }
        ApiClient.token = null
        clearCache()
    }

    // ---- Profile (05) ------------------------------------------------------------------------

    suspend fun saveProfile(firstName: String, lastName: String, gender: String, dateOfBirth: String) {
        val body = buildMap {
            put("first_name", firstName)
            put("last_name", lastName)
            if (gender.isNotBlank()) put("gender", genderToApi(gender))
            if (dateOfBirth.isNotBlank()) put("date_of_birth", dateOfBirth) // API accepts dd/MM/yyyy
        }
        applyUser(ApiClient.call { updateProfile(body) })
    }

    // ---- Financial plan (06, 07) -------------------------------------------------------------

    suspend fun loadPlan(): FinancialSetup {
        val plan = ApiClient.call { plan() }
        return plan.toSetup().also { _setup.value = it }
    }

    /** @param custom true for "I'll create mine", false for the 40-30-30 recommendation. */
    suspend fun saveSetup(setup: FinancialSetup, custom: Boolean) {
        val body: Map<String, Any> = mapOf(
            "plan_type" to if (custom) "custom" else "40_30_30",
            "monthly_salary" to setup.monthlySalary,
            "current_balance" to setup.currentBalance,
            "save_grow_target" to setup.saveGrowTarget,
            "essentials_target" to setup.essentialTarget,
            "buffer_target" to setup.bufferTarget,
            "existing_savings" to setup.existingSavings,
            "existing_debt" to setup.existingDebt,
        )
        _setup.value = ApiClient.call { savePlan(body) }.toSetup()
        runCatching { refreshMoney() }
    }

    // ---- Home (08) / Spending (09) -----------------------------------------------------------

    suspend fun refreshHome() {
        val h = ApiClient.call { home() }
        _home.value = HomeSummary(
            greeting = h.greeting,
            firstName = h.firstName.orEmpty(),
            statusText = h.summary.statusText,
            onTrack = h.summary.onTrack,
            income = h.summary.income.rupees(),
            essentials = h.summary.essentials.rupees(),
            spending = h.summary.spending.rupees(),
            savings = h.summary.savings.rupees(),
            saveGrowSpending = h.summary.saveGrowSpending.rupees(),
            goalSavings = h.summary.goalSavings.rupees(),
            autoEssentials = (h.summary.billsPaid + h.summary.emiPaid).rupees(),
            autoSavings = h.summary.sipPaid.rupees(),
            availableThisMonth = h.summary.available.rupees(),
            insight = h.insight?.let {
                HomeInsight(it.categoryId, it.title, it.message, it.impactText, it.actionText, it.suggestedLimit.rupees())
            },
            upcomingBillsTotal = h.upcomingBills.total.rupees(),
            unreadNotifications = h.unreadNotifications,
        )
        if (h.firstName != null) _profile.update { it.copy(firstName = h.firstName) }
    }

    /** This month's category totals and spends; also reloads the other month the Spending tab may be showing. */
    suspend fun refreshSpending() = coroutineScope {
        val past = _spendingMonth.value
        val other = past?.let { async { runCatching { loadCategories(it) }.getOrNull() } }
        _categories.value = loadCategories(null)
        other?.await()?.let { if (_spendingMonth.value == past) _pastCategories.value = it }
    }

    /** Shows [month] on the Spending tab (null or this month = back to this month). */
    suspend fun showSpendingMonth(month: java.time.YearMonth?) {
        val m = month?.takeIf { it != java.time.YearMonth.now() }
        if (m != null) _pastCategories.value = loadCategories(m)
        _spendingMonth.value = m
    }

    /**
     * Category totals (GET /spending) plus the spends inside each one (GET /expenses) for [month] (null = this month).
     * Only categories with spends in that month are listed: a one-off spend from last month doesn't carry over,
     * a repeating one shows again once its day comes and the server adds it.
     */
    private suspend fun loadCategories(month: java.time.YearMonth?): List<SpendCategory> = coroutineScope {
        val key = month?.toString()
        val totals = async { ApiClient.call { spending(key) } }
        val list = async { ApiClient.call { expenses(key) } }
        val s = totals.await()
        val byCategory = list.await().items.groupBy { it.categoryId }
        s.categories.filter { it.amount > 0 || byCategory[it.categoryId].orEmpty().isNotEmpty() }.map { c ->
            val trend = when (c.trend) {
                "up" -> SpendTrend.UP
                "down" -> SpendTrend.DOWN
                else -> SpendTrend.NORMAL // "normal" and "new" (no history yet)
            }
            SpendCategory(
                name = c.name,
                amount = c.amount.rupees(),
                trend = trend,
                delta = kotlin.math.abs(c.difference ?: 0.0).rupees(),
                categoryId = c.categoryId,
                trendLabel = c.trendLabel,
                spends = byCategory[c.categoryId].orEmpty().map { e ->
                    Spend(apiDateToShort(e.spentOn), e.spendFor, e.amount.rupees(), e.id, e.note.orEmpty(), apiDateToLong(e.spentOn), apiDateToDisplay(e.spentOn), c.categoryId, e.spentOn)
                },
            )
        }
    }

    /** "Add New Spending". The API picks a category of [type] from the "Spend for" text. */
    suspend fun addSpend(spend: Spend, type: SpendType) {
        ApiClient.call {
            val body = mutableMapOf<String, Any>(
                "spent_on" to spend.date, "spend_for" to spend.spendFor, "amount" to spend.amount, "spend_type" to type.apiValue,
            )
            if (spend.note.isNotBlank()) body["note"] = spend.note
            addExpense(body)
        }
        refreshAfterMoneyChange()
    }

    /** Edit a spend. @param date "dd/MM/yyyy". Its category stays the same. */
    suspend fun updateSpend(id: Long, date: String, spendFor: String, amount: Long, note: String) {
        ApiClient.call { updateExpense(id, mapOf("spent_on" to date, "spend_for" to spendFor, "amount" to amount, "note" to note)) }
        refreshAfterMoneyChange()
    }

    /** Removes a spend; Home totals and the Spending list are refreshed. */
    suspend fun deleteSpend(id: Long) {
        ApiClient.call { deleteExpense(id) }
        // Drop it at once so lists don't show it while the refresh runs
        _categories.update { cats -> cats.map { c -> c.copy(spends = c.spends.filterNot { it.id == id }) } }
        _pastCategories.update { cats -> cats.map { c -> c.copy(spends = c.spends.filterNot { it.id == id }) } }
        refreshAfterMoneyChange()
    }

    /** "Repeat every month" on Add New Spending: the server adds it on [startDate] ("dd/MM/yyyy") and monthly after. */
    suspend fun addRecurringSpend(spend: Spend, type: SpendType, startDate: String) {
        ApiClient.call {
            val body = mutableMapOf<String, Any>(
                "spend_for" to spend.spendFor, "amount" to spend.amount, "start_date" to startDate, "spend_type" to type.apiValue,
            )
            if (spend.note.isNotBlank()) body["note"] = spend.note
            addRecurring(body)
        }
        runCatching { refreshRecurring() }
        refreshAfterMoneyChange()
    }

    /**
     * "Repeat every month" on Edit spending: starts repeating an already-logged spend from its next monthly date
     * after today, so no month is added twice or back-filled.
     */
    suspend fun startRepeatingSpend(spend: Spend, startDate: java.time.LocalDate) {
        ApiClient.call {
            val body = mutableMapOf<String, Any>(
                "spend_for" to spend.spendFor, "amount" to spend.amount, "category_id" to spend.categoryId,
                "start_date" to startDate.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")),
            )
            if (spend.note.isNotBlank()) body["note"] = spend.note
            addRecurring(body)
        }
        runCatching { refreshRecurring() }
    }

    /** Keeps a repeating spend's future months in step with an edited spend. */
    suspend fun updateRecurringSpend(id: Long, spendFor: String, amount: Long, note: String) {
        ApiClient.call { updateRecurring(id, mapOf("spend_for" to spendFor, "amount" to amount, "note" to note)) }
        runCatching { refreshRecurring() }
    }

    suspend fun refreshRecurring() {
        _recurring.value = ApiClient.call { recurring() }.items.map {
            RecurringSpend(it.id, it.spendFor, it.amount.rupees(), it.dayOfMonth, apiDateToLong(it.nextDate), it.active, it.categoryName.orEmpty(), it.nextDate)
        }
    }

    /** Pauses or resumes a repeating spend (resuming carries on from the next due day). */
    suspend fun setRecurringActive(id: Long, active: Boolean) {
        ApiClient.call { updateRecurring(id, mapOf("active" to active)) }
        refreshRecurring()
        if (active) refreshAfterMoneyChange()
    }

    /** Stops a repeating spend; spends already added stay. */
    suspend fun deleteRecurring(id: Long) {
        ApiClient.call { deleteRecurring(id) }
        _recurring.update { list -> list?.filterNot { it.id == id } }
        runCatching { refreshRecurring() }
    }

    /** Everything the Monthly report shows for [month] ("2026-12"), with the month before for comparison. */
    suspend fun monthReport(month: java.time.YearMonth): MonthReport = coroutineScope {
        val key = month.toString()
        val prevKey = month.minusMonths(1).toString()
        val now = async { ApiClient.call { home(key) } }
        val prev = async { runCatching { ApiClient.call { home(prevKey) } }.getOrNull() }
        val cats = async { ApiClient.call { spending(key) } }
        val s = now.await().summary
        MonthReport(
            month = month,
            income = s.income.rupees(),
            essentials = s.essentials.rupees(),
            spending = s.spending.rupees(),
            savings = s.savings.rupees(),
            leftOver = s.available.rupees(),
            onTrack = s.onTrack,
            saveTarget = s.targets.saveGrow.rupees(),
            essentialsTarget = s.targets.essentials.rupees(),
            bufferTarget = s.targets.buffer.rupees(),
            topCategories = cats.await().categories.sortedByDescending { it.amount }.take(3).map { it.name to it.amount.rupees() },
            previousSpent = prev.await()?.summary?.let { (it.essentials + it.spending).rupees() },
            previousSaved = prev.await()?.summary?.savings?.rupees(),
        )
    }

    /** "Set ₹2,000 food limit" on the Home insight card. */
    suspend fun setCategoryLimit(categoryId: Long, monthlyLimit: Long) {
        ApiClient.call { setCategoryLimit(categoryId, mapOf("monthly_limit" to monthlyLimit)) }
    }

    // ---- Bills (10) --------------------------------------------------------------------------

    suspend fun refreshBills() {
        val b = ApiClient.call { bills() }
        _bills.value = b.items.map {
            Bill(it.dueLabel.ifBlank { it.dueDate }, it.name, it.amount.rupees(), it.id, apiDateToLong(it.dueDate), it.recurrence == "monthly", it.isOverdue, it.dueDate)
        }
        _billsBeforeSalary.value = b.totalBeforeNextSalary.rupees()
    }

    /** @param date "dd/MM/yyyy" from the date picker. @param monthly true when it comes back every month. */
    suspend fun addBill(date: String, name: String, amount: Long, monthly: Boolean = false) {
        ApiClient.call { addBill(mapOf("due_date" to date, "name" to name, "amount" to amount, "recurrence" to if (monthly) "monthly" else "none")) }
        refreshBills()
        runCatching { refreshHome() }
    }

    /** "Mark as paid": a monthly bill comes back with next month's date. */
    suspend fun payBill(id: Long) {
        ApiClient.call { payBill(id) }
        _bills.update { list -> list.filterNot { it.id == id } }
        runCatching { refreshBills() }
        runCatching { refreshHome() }
        runCatching { refreshMoney() }
    }

    // ---- Goals (11) --------------------------------------------------------------------------

    suspend fun refreshGoals() {
        val g = ApiClient.call { goals() }
        _goals.value = g.items.map {
            Goal(
                it.name, it.savedAmount.rupees(), it.targetAmount.rupees(), it.endDate?.let(::apiDateToDisplay).orEmpty(), it.id,
                note = it.note.orEmpty(), longEndDate = it.endDate?.let(::apiDateToLong).orEmpty(), goalType = it.goalType,
                endIso = it.endDate.orEmpty(),
            )
        }
    }

    /** @param endDate "dd/MM/yyyy" or blank. */
    suspend fun addGoal(name: String, target: Long, endDate: String, type: GoalType? = null, note: String = "") {
        val body = buildMap<String, Any> {
            put("name", name)
            put("target_amount", target)
            if (endDate.isNotBlank()) put("end_date", endDate)
            if (type != null) put("goal_type", type.apiValue)
            if (note.isNotBlank()) put("note", note)
        }
        ApiClient.call { addGoal(body) }
        refreshGoals()
    }

    /** Edit a goal. @param endDate "dd/MM/yyyy". */
    suspend fun updateGoal(id: Long, name: String, target: Long, endDate: String, type: GoalType?, note: String) {
        val body = buildMap<String, Any> {
            put("name", name)
            put("target_amount", target)
            if (endDate.isNotBlank()) put("end_date", endDate)
            if (type != null) put("goal_type", type.apiValue)
            put("note", note)
        }
        ApiClient.call { updateGoal(id, body) }
        refreshGoals()
        runCatching { refreshHome() }
    }

    /** Loads every goal's contribution history at once, for the Goals month filter; a goal that fails is skipped. */
    suspend fun refreshAllGoalContributions() = kotlinx.coroutines.coroutineScope {
        _goals.value.map { g -> async { runCatching { refreshGoalContributions(g.id) } } }.forEach { it.await() }
    }

    /** Loads [goalId]'s contribution history (GET /goals/{id}). */
    suspend fun refreshGoalContributions(goalId: Long) {
        val g = ApiClient.call { goal(goalId) }
        val list = g.contributions.orEmpty().map { GoalContribution(it.id, it.amount.rupees(), apiDateToLong(it.contributedOn), it.contributedOn) }
        _goalContributions.update { it + (goalId to list) }
    }

    /** "Add money" on a goal's detail screen: adds [amount] to what is saved (counts as this month's savings on Home). */
    suspend fun addToGoal(goalId: Long, amount: Long) {
        ApiClient.call { addGoalContribution(goalId, mapOf("amount" to amount)) }
        refreshGoals()
        runCatching { refreshGoalContributions(goalId) }
        runCatching { refreshHome() }
        // Reaching the target posts a "Goal reached" notification
        runCatching { refreshNotifications() }
        runCatching { refreshMoney() }
    }

    /** Removes a contribution from the history; the goal's saved total goes down by its amount. */
    suspend fun removeGoalContribution(goalId: Long, contributionId: Long) {
        ApiClient.call { removeGoalContribution(goalId, contributionId) }
        // Drop it at once so the list doesn't show it while the refresh runs
        _goalContributions.update { m -> m[goalId]?.let { list -> m + (goalId to list.filterNot { it.id == contributionId }) } ?: m }
        refreshGoals()
        runCatching { refreshGoalContributions(goalId) }
        runCatching { refreshHome() }
    }

    // ---- Simulator (13, 15) ------------------------------------------------------------------

    suspend fun canIBuy(itemName: String, itemCost: Long): CanIBuyDto =
        ApiClient.call { canIBuy(mapOf("item_name" to itemName, "item_cost" to itemCost)) }

    suspend fun incomeLoss(months: Int): IncomeLossDto =
        ApiClient.call { incomeLoss(mapOf("months" to months)) }

    suspend fun salaryChange(newSalary: Long): SalaryChangeDto =
        ApiClient.call { salaryChange(mapOf("new_salary" to newSalary)) }

    suspend fun expensesIncrease(monthlyIncrease: Long): ExpensesIncreaseDto =
        ApiClient.call { expensesIncrease(mapOf("monthly_increase" to monthlyIncrease)) }

    suspend fun saveExtra(monthlyAmount: Long, months: Int = 12): SaveExtraDto =
        ApiClient.call { saveExtra(mapOf("monthly_amount" to monthlyAmount, "months" to months)) }

    // ---- My money: cash, income, investments, loans, forecast --------------------------------

    /** Reloads GET /money (balances, income sources, investments, loans, goal priorities). */
    suspend fun refreshMoney() {
        val m = ApiClient.call { money() }
        val today = isoDate(m.today) ?: LocalDate.now()
        _money.value = MoneyData(
            today = today,
            balanceSource = m.balanceSource,
            balanceDay = isoDate(m.balanceDay) ?: today,
            openingBalance = m.openingBalance.rupees(),
            cushion = m.cushion?.rupees(),
            spentSince = m.sinceAnchor.spent.rupees(),
            goalSavedSince = m.sinceAnchor.goalSaved.rupees(),
            billsPaidSince = m.sinceAnchor.billsPaid.rupees(),
            salary = m.salary.rupees(),
            salaryDay = m.salaryDay,
            accounts = m.accounts.map { MoneyAccount(it.id, it.name, it.kind, it.balance.rupees()) },
            incomes = m.incomeSources.map { IncomeSource(it.id, it.name, it.kind, it.amount.rupees(), it.dayOfMonth, it.active) },
            investments = m.investments.map {
                Investment(it.id, it.name, it.kind, it.invested.rupees(), it.currentValue.rupees(), it.monthlyAmount.rupees(),
                    it.debitDay, it.maturityDate?.let(::isoDate), isoDate(it.updatedAt.take(10)) ?: today)
            },
            loans = m.loans.map {
                Loan(it.id, it.name, it.kind, it.outstanding.rupees(), it.emi.rupees(), it.emiDay, it.interestRate, it.monthsLeft,
                    isoDate(it.updatedAt.take(10)) ?: today)
            },
            goalSettings = m.goalSettings.associate { it.goalId to GoalSetting(it.priority, it.isSafetyFund) },
            goalPace90 = m.goalPace.associate { it.goalId to it.last90Days.rupees() },
        )
    }

    /** Loads everything the money overview is worked out from, in parallel; a part that fails keeps its last value. */
    suspend fun refreshOverview() = coroutineScope {
        val money = async { runCatching { refreshMoney() } }
        listOf(
            async { runCatching { refreshHome() } },
            async { runCatching { refreshBills() } },
            async { runCatching { refreshRecurring() } },
            async { runCatching { refreshGoals() } },
            async { if (_setup.value == FinancialSetup()) runCatching { loadPlan() } },
        ).forEach { it.await() }
        // If GET /money can't be reached, work the figures out from the financial plan instead,
        // so Home and the money screens still show something. Only with no plan either is it an error.
        money.await().onFailure { error ->
            if (_money.value == null) {
                val fallback = planOnlyMoney() ?: throw error
                _money.value = fallback
            }
        }
        Unit
    }

    /** Money details built from the financial plan alone: its balance as cash today, its salary on the 1st. */
    private fun planOnlyMoney(): MoneyData? {
        val setup = _setup.value
        if (setup == FinancialSetup()) return null
        val today = LocalDate.now()
        return MoneyData(
            today = today, balanceSource = "plan", balanceDay = today, openingBalance = setup.currentBalance,
            cushion = null, spentSince = 0, goalSavedSince = 0, billsPaidSince = 0,
            salary = setup.monthlySalary, salaryDay = 1,
        )
    }

    /**
     * Cash now, the 30-day forecast, safe to spend, money circle, goal plans, net worth and money score,
     * worked out again whenever any of their data changes. Null until GET /money has loaded.
     */
    val overview: Flow<MoneyOverview?> = combine(_money, _setup, _home, _bills, _recurring, _goals) { a ->
        @Suppress("UNCHECKED_CAST")
        val money = a[0] as MoneyData? ?: return@combine null
        val setup = a[1] as FinancialSetup
        val home = a[2] as HomeSummary
        val bills = a[3] as List<Bill>
        val repeats = (a[4] as List<RecurringSpend>?).orEmpty()
        val goals = a[5] as List<Goal>
        MoneyEngine.overview(
            data = money,
            plan = PlanInput(
                essentialsTarget = setup.essentialTarget, bufferTarget = setup.bufferTarget, saveTarget = setup.saveGrowTarget,
                existingSavings = setup.existingSavings, existingDebt = setup.existingDebt,
                // Only what was logged as spends sets the everyday pace; bills, EMIs and SIPs are counted by the engine itself
                spentThisMonth = maxOf(0L, home.essentials - home.autoEssentials) + home.spending,
                savedThisMonth = maxOf(0L, home.savings - home.autoSavings), goalSavedThisMonth = home.goalSavings,
            ),
            bills = bills.mapNotNull { b -> isoDate(b.dueIso)?.let { BillDue(b.name, b.amount, it, b.monthly) } },
            repeats = repeats.filter { it.active }.mapNotNull { r -> isoDate(r.nextIso)?.let { RepeatSpend(r.spendFor, r.amount, r.dayOfMonth, it) } },
            goals = goals.map { GoalInput(it.id, it.name, it.saved, it.target, isoDate(it.endIso)) },
            today = LocalDate.now(),
        )
    }

    val money: StateFlow<MoneyData?> get() = _money.asStateFlow()

    /** Saves what each account holds right now; the forecast counts from this moment. */
    suspend fun saveAccounts(accounts: List<MoneyAccount>) {
        val list = accounts.map { a ->
            buildMap<String, Any> {
                if (a.id > 0) put("id", a.id)
                put("name", a.name)
                put("kind", a.kind)
                put("balance", a.balance)
            }
        }
        ApiClient.call { saveAccounts(mapOf("accounts" to list)) }
        refreshMoney()
        runCatching { loadPlan() }
    }

    /** @param cushion null for the default (10% of income). */
    suspend fun saveCushion(cushion: Long?) {
        ApiClient.call { saveMoneySettings(mapOf("cushion" to cushion)) }
        refreshMoney()
    }

    /** Adds ([id] 0) or changes an income source, investment or loan. */
    suspend fun saveWealthItem(kind: WealthKind, id: Long, body: Map<String, Any>) {
        ApiClient.call { if (id > 0) updateWealthItem(kind.path, id, body) else addWealthItem(kind.path, body) }
        refreshMoney()
        // Income sources change the plan's monthly income, which Home shows
        if (kind == WealthKind.Income) runCatching { loadPlan() }
        // EMIs and SIP instalments count in the Home totals, income sets the plan
        runCatching { refreshHome() }
    }

    suspend fun deleteWealthItem(kind: WealthKind, id: Long) {
        ApiClient.call { deleteWealthItem(kind.path, id) }
        refreshMoney()
        if (kind == WealthKind.Income) runCatching { loadPlan() }
        // EMIs and SIP instalments count in the Home totals, income sets the plan
        runCatching { refreshHome() }
    }

    suspend fun setGoalPriority(goalId: Long, priority: Int) {
        ApiClient.call { saveGoalSettings(goalId, mapOf("priority" to priority)) }
        refreshMoney()
    }

    /** Adds the "Safety fund" goal: [months] of essential costs, built up over 12 months. */
    suspend fun createSafetyFund(name: String, target: Long) {
        val end = LocalDate.now().plusMonths(12).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        val g = ApiClient.call { addGoal(mapOf("name" to name, "target_amount" to target, "end_date" to end, "goal_type" to GoalType.Saving.apiValue)) }
        ApiClient.call { saveGoalSettings(g.id, mapOf("is_safety_fund" to true, "priority" to 1)) }
        refreshGoals()
        refreshMoney()
    }

    // ---- Notifications -----------------------------------------------------------------------

    suspend fun refreshNotifications() {
        val n = ApiClient.call { notifications() }
        _notifications.value = n.items.map { item ->
            val text = listOfNotNull(item.title.takeIf { it.isNotBlank() }, item.body?.takeIf { it.isNotBlank() }).joinToString("\n")
            AppNotification(item.id.toInt(), text, item.isRead)
        }
    }

    suspend fun markAllNotificationsRead() {
        ApiClient.call { markAllNotificationsRead() }
        _notifications.update { list -> list.map { it.copy(isRead = true) } }
        _home.update { it.copy(unreadNotifications = 0) }
    }

    // ---- internals ---------------------------------------------------------------------------

    /** Spending changes Home totals, the Spending list and possibly notifications (limit crossed). */
    private suspend fun refreshAfterMoneyChange() = coroutineScope {
        val jobs = listOf(
            async { runCatching { refreshHome() } },
            async { runCatching { refreshSpending() } },
            async { runCatching { refreshNotifications() } },
            async { runCatching { refreshMoney() } },
        )
        jobs.forEach { it.await() }
    }

    private fun applyUser(u: UserDto) = ApiClient.setSuspended(u.suspended).let { _ -> _profile.update {
        it.copy(
            phoneCountryCode = u.countryCode,
            phoneNumber = u.mobile.formatMobile(),
            firstName = u.firstName.orEmpty(),
            lastName = u.lastName.orEmpty(),
            gender = genderFromApi(u.gender),
            dateOfBirth = u.dateOfBirth?.let(::apiDateToDisplay).orEmpty(),
        )
    } }

    private fun clearCache() {
        ApiClient.setSuspended(false)
        _profile.value = UserProfile()
        _setup.value = FinancialSetup()
        _home.value = HomeSummary()
        _categories.value = emptyList()
        _bills.value = emptyList()
        _billsBeforeSalary.value = 0
        _goals.value = emptyList()
        _recurring.value = null
        _goalContributions.value = emptyMap()
        _notifications.value = emptyList()
        _money.value = null
    }

    private fun PlanDto.toSetup() = FinancialSetup(
        monthlySalary = monthlySalary.rupees(),
        currentBalance = currentBalance.rupees(),
        saveGrowTarget = saveGrowTarget.rupees(),
        essentialTarget = essentialsTarget.rupees(),
        bufferTarget = bufferTarget.rupees(),
        existingSavings = existingSavings.rupees(),
        existingDebt = existingDebt.rupees(),
    )
}

// ---- Mapping helpers (internal so unit tests can check them) ---------------------------------

internal fun Double.rupees(): Long = roundToLong()

internal fun String.digits(): String = filter(Char::isDigit)

/** "9876543210" -> "98765 43210", the format the Sign In screen uses. */
internal fun String.formatMobile(): String = digits().let { if (it.length > 5) "${it.take(5)} ${it.drop(5)}" else it }

internal fun UserDto.nextStep(): NextStep = when (nextStep) {
    "personal_details" -> NextStep.PERSONAL_DETAILS
    "financial_plan" -> NextStep.FINANCIAL_PLAN
    else -> NextStep.HOME
}

/** "Prefer not to say" -> "prefer_not_to_say" */
internal fun genderToApi(display: String): String = display.trim().lowercase(Locale.ROOT).replace(' ', '_')

/** "prefer_not_to_say" -> "Prefer not to say" */
internal fun genderFromApi(value: String?): String =
    value?.replace('_', ' ')?.replaceFirstChar { it.titlecase(Locale.ROOT) }.orEmpty()

/** "2026-12-24" -> "24 Dec" */
internal fun apiDateToShort(value: String): String = runCatching {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
}.getOrDefault(value)

/** "2026-12-25" -> "25 Dec, 2026" (Figma "Detail Screen") */
internal fun apiDateToLong(value: String): String = runCatching {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("d MMM, yyyy", Locale.getDefault()))
}.getOrDefault(value)

/** "2027-01-18" -> a date, or null when blank or not a date. */
internal fun isoDate(value: String?): LocalDate? = value?.takeIf { it.length >= 10 }?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }

/** "2026-12-25" -> "25/12/2026" */
internal fun apiDateToDisplay(value: String): String = runCatching {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
}.getOrDefault(value)
