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
            availableThisMonth = h.summary.available.rupees(),
            insight = h.insight?.let {
                HomeInsight(it.categoryId, it.title, it.message, it.impactText, it.actionText, it.suggestedLimit.rupees())
            },
            upcomingBillsTotal = h.upcomingBills.total.rupees(),
            unreadNotifications = h.unreadNotifications,
        )
        if (h.firstName != null) _profile.update { it.copy(firstName = h.firstName) }
    }

    /** Category totals (GET /spending) plus the spends inside each one (GET /expenses), for this month. */
    suspend fun refreshSpending() = coroutineScope {
        val totals = async { ApiClient.call { spending() } }
        val list = async { ApiClient.call { expenses() } }
        val s = totals.await()
        val byCategory = list.await().items.groupBy { it.categoryId }
        _categories.value = s.categories.map { c ->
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
                    Spend(apiDateToShort(e.spentOn), e.spendFor, e.amount.rupees(), e.id, e.note.orEmpty(), apiDateToLong(e.spentOn), apiDateToDisplay(e.spentOn))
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

    suspend fun refreshRecurring() {
        _recurring.value = ApiClient.call { recurring() }.items.map {
            RecurringSpend(it.id, it.spendFor, it.amount.rupees(), it.dayOfMonth, apiDateToLong(it.nextDate), it.active, it.categoryName.orEmpty())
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
            Bill(it.dueLabel.ifBlank { it.dueDate }, it.name, it.amount.rupees(), it.id, apiDateToLong(it.dueDate), it.recurrence == "monthly", it.isOverdue)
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
    }

    // ---- Goals (11) --------------------------------------------------------------------------

    suspend fun refreshGoals() {
        val g = ApiClient.call { goals() }
        _goals.value = g.items.map {
            Goal(
                it.name, it.savedAmount.rupees(), it.targetAmount.rupees(), it.endDate?.let(::apiDateToDisplay).orEmpty(), it.id,
                note = it.note.orEmpty(), longEndDate = it.endDate?.let(::apiDateToLong).orEmpty(), goalType = it.goalType,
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

    /** Loads [goalId]'s contribution history (GET /goals/{id}). */
    suspend fun refreshGoalContributions(goalId: Long) {
        val g = ApiClient.call { goal(goalId) }
        val list = g.contributions.orEmpty().map { GoalContribution(it.id, it.amount.rupees(), apiDateToLong(it.contributedOn)) }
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
        )
        jobs.forEach { it.await() }
    }

    private fun applyUser(u: UserDto) = _profile.update {
        it.copy(
            phoneCountryCode = u.countryCode,
            phoneNumber = u.mobile.formatMobile(),
            firstName = u.firstName.orEmpty(),
            lastName = u.lastName.orEmpty(),
            gender = genderFromApi(u.gender),
            dateOfBirth = u.dateOfBirth?.let(::apiDateToDisplay).orEmpty(),
        )
    }

    private fun clearCache() {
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

/** "2026-12-25" -> "25/12/2026" */
internal fun apiDateToDisplay(value: String): String = runCatching {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
}.getOrDefault(value)
