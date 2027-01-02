package com.developer.yunay.moneyrewise.data.remote

import com.google.gson.annotations.SerializedName

/**
 * JSON shapes returned by the PHP API (api/ in the ServerAsset project).
 * Every response is wrapped as { "success": true|false, "message": "...", "data": {...}, "errors": {...} }.
 * Amounts arrive as numbers in rupees (e.g. 65000.0); the repository converts them to Long.
 */
data class ApiEnvelope<T>(
    val success: Boolean = false,
    val message: String? = null,
    val data: T? = null,
    val errors: Map<String, Any?>? = null,
)

// ---- Auth (03 Mobile Sign In, 04 OTP) --------------------------------------------------------

data class SendOtpDto(
    @SerializedName("sent_to") val sentTo: String? = null,
    @SerializedName("resend_in") val resendIn: Int = 30,
    @SerializedName("expires_in") val expiresIn: Int = 600,
    /** Only present while the server runs with 'debug' => true. */
    @SerializedName("debug_otp") val debugOtp: String? = null,
)

data class AuthDto(
    val user: UserDto,
    @SerializedName("is_new_user") val isNewUser: Boolean = false,
    val token: String,
    @SerializedName("expires_at") val expiresAt: String? = null,
)

data class UserDto(
    val id: Long = 0,
    @SerializedName("country_code") val countryCode: String = "+91",
    val mobile: String = "",
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    val gender: String? = null,
    /** "YYYY-MM-DD" */
    @SerializedName("date_of_birth") val dateOfBirth: String? = null,
    /** "personal_details", "financial_plan" or "home": the screen to open after sign-in. */
    @SerializedName("next_step") val nextStep: String = "home",
    /** True while the user has suspended their account: it is view-only until they enable it again. */
    val suspended: Boolean = false,
)

// ---- Plan (06 40-30-30, 07 Recommended Setup) ------------------------------------------------

data class PlanDto(
    @SerializedName("plan_type") val planType: String = "40_30_30",
    @SerializedName("save_grow_pct") val saveGrowPct: Int = 40,
    @SerializedName("essentials_pct") val essentialsPct: Int = 30,
    @SerializedName("buffer_pct") val bufferPct: Int = 30,
    @SerializedName("monthly_salary") val monthlySalary: Double = 0.0,
    @SerializedName("current_balance") val currentBalance: Double = 0.0,
    @SerializedName("save_grow_target") val saveGrowTarget: Double = 0.0,
    @SerializedName("essentials_target") val essentialsTarget: Double = 0.0,
    @SerializedName("buffer_target") val bufferTarget: Double = 0.0,
    @SerializedName("existing_savings") val existingSavings: Double = 0.0,
    @SerializedName("existing_debt") val existingDebt: Double = 0.0,
    @SerializedName("salary_day") val salaryDay: Int = 1,
)

// ---- Home (08) and Spending (09) -------------------------------------------------------------

data class HomeDto(
    val greeting: String = "Good morning,",
    @SerializedName("first_name") val firstName: String? = null,
    val summary: SummaryDto = SummaryDto(),
    val insight: InsightDto? = null,
    @SerializedName("upcoming_bills") val upcomingBills: UpcomingBillsSummaryDto = UpcomingBillsSummaryDto(),
    @SerializedName("unread_notifications") val unreadNotifications: Int = 0,
)

data class SummaryDto(
    val income: Double = 0.0,
    val essentials: Double = 0.0,
    val spending: Double = 0.0,
    val savings: Double = 0.0,
    @SerializedName("save_grow_spending") val saveGrowSpending: Double = 0.0,
    @SerializedName("goal_savings") val goalSavings: Double = 0.0,
    /** Paid bills and loan EMIs (already inside essentials) and SIP/RD instalments (inside savings). */
    @SerializedName("bills_paid") val billsPaid: Double = 0.0,
    @SerializedName("emi_paid") val emiPaid: Double = 0.0,
    @SerializedName("sip_paid") val sipPaid: Double = 0.0,
    val available: Double = 0.0,
    @SerializedName("on_track") val onTrack: Boolean = true,
    @SerializedName("status_text") val statusText: String = "",
    /** The plan's monthly targets, for the Monthly report. */
    val targets: SummaryTargetsDto = SummaryTargetsDto(),
)

data class SummaryTargetsDto(
    @SerializedName("save_grow") val saveGrow: Double = 0.0,
    val essentials: Double = 0.0,
    val buffer: Double = 0.0,
)

data class InsightDto(
    @SerializedName("category_id") val categoryId: Long = 0,
    val title: String = "",
    val message: String = "",
    @SerializedName("impact_text") val impactText: String = "",
    @SerializedName("action_text") val actionText: String = "",
    @SerializedName("suggested_limit") val suggestedLimit: Double = 0.0,
)

data class UpcomingBillsSummaryDto(
    @SerializedName("next_salary_date") val nextSalaryDate: String? = null,
    val total: Double = 0.0,
    val count: Int = 0,
)

data class SpendingDto(
    val month: String = "",
    val total: Double = 0.0,
    val categories: List<CategoryRowDto> = emptyList(),
)

data class CategoryRowDto(
    @SerializedName("category_id") val categoryId: Long = 0,
    val name: String = "",
    val amount: Double = 0.0,
    val usual: Double? = null,
    val difference: Double? = null,
    /** "up", "down", "normal" or "new" */
    val trend: String = "normal",
    @SerializedName("trend_label") val trendLabel: String = "",
)

data class ExpensesDto(
    val items: List<ExpenseDto> = emptyList(),
    @SerializedName("month_total") val monthTotal: Double = 0.0,
)

data class ExpenseDto(
    val id: Long = 0,
    @SerializedName("category_id") val categoryId: Long = 0,
    @SerializedName("category_name") val categoryName: String? = null,
    @SerializedName("spend_for") val spendFor: String = "",
    val amount: Double = 0.0,
    @SerializedName("spent_on") val spentOn: String = "",
    val note: String? = null,
)

// ---- Bills (10) -----------------------------------------------------------------------------

data class BillsDto(
    val items: List<BillDto> = emptyList(),
    @SerializedName("next_salary_date") val nextSalaryDate: String? = null,
    @SerializedName("total_before_next_salary") val totalBeforeNextSalary: Double = 0.0,
)

data class BillDto(
    val id: Long = 0,
    val name: String = "",
    val amount: Double = 0.0,
    @SerializedName("due_date") val dueDate: String = "",
    /** "Oct 10" */
    @SerializedName("due_label") val dueLabel: String = "",
    @SerializedName("is_paid") val isPaid: Boolean = false,
    @SerializedName("is_overdue") val isOverdue: Boolean = false,
    /** "none" or "monthly": a monthly bill gets next month's copy when it is paid. */
    val recurrence: String = "none",
)

/** One repeating spend (GET /recurring). */
data class RecurringDto(
    val id: Long = 0,
    @SerializedName("spend_for") val spendFor: String = "",
    val amount: Double = 0.0,
    @SerializedName("category_name") val categoryName: String? = null,
    val note: String? = null,
    @SerializedName("day_of_month") val dayOfMonth: Int = 1,
    @SerializedName("next_date") val nextDate: String = "",
    val active: Boolean = true,
)

data class RecurringListDto(val items: List<RecurringDto> = emptyList())

// ---- Goals (11) -----------------------------------------------------------------------------

data class GoalsDto(val items: List<GoalDto> = emptyList())

data class GoalDto(
    val id: Long = 0,
    val name: String = "",
    @SerializedName("target_amount") val targetAmount: Double = 0.0,
    @SerializedName("saved_amount") val savedAmount: Double = 0.0,
    @SerializedName("end_date") val endDate: String? = null,
    val status: String = "active",
    @SerializedName("progress_percent") val progressPercent: Int = 0,
    @SerializedName("goal_type") val goalType: String? = null,
    val note: String? = null,
    /** Only in GET /goals/{id}: money added to the goal, newest first. */
    val contributions: List<GoalContributionDto>? = null,
)

data class GoalContributionDto(
    val id: Long = 0,
    val amount: Double = 0.0,
    /** "2026-12-29" */
    @SerializedName("contributed_on") val contributedOn: String = "",
)

// ---- Simulator (13 Can I Buy, 15 Income Loss) ------------------------------------------------

data class CanIBuyDto(
    @SerializedName("safe_to_spend") val safeToSpend: Double = 0.0,
    @SerializedName("after_purchase") val afterPurchase: Double = 0.0,
    @SerializedName("upcoming_bills") val upcomingBills: Double = 0.0,
    /** "safe", "wait" or "not_now" */
    val verdict: String = "safe",
    val title: String = "",
    val message: String = "",
)

data class IncomeLossDto(
    val months: Int = 0,
    @SerializedName("essential_monthly_expenses") val essentialMonthlyExpenses: Double = 0.0,
    val requirement: Double = 0.0,
    @SerializedName("emergency_fund") val emergencyFund: Double = 0.0,
    val shortfall: Double = 0.0,
    @SerializedName("months_covered") val monthsCovered: Double? = null,
)

/** POST simulator/salary-change and the plan targets it compares. */
data class TargetsDto(
    @SerializedName("save_grow_target") val saveGrowTarget: Double = 0.0,
    @SerializedName("essentials_target") val essentialsTarget: Double = 0.0,
    @SerializedName("buffer_target") val bufferTarget: Double = 0.0,
)

data class SalaryChangeDto(
    @SerializedName("current_salary") val currentSalary: Double = 0.0,
    @SerializedName("new_salary") val newSalary: Double = 0.0,
    @SerializedName("monthly_difference") val monthlyDifference: Double = 0.0,
    @SerializedName("current_targets") val currentTargets: TargetsDto = TargetsDto(),
    @SerializedName("new_targets") val newTargets: TargetsDto = TargetsDto(),
    @SerializedName("yearly_savings_change") val yearlySavingsChange: Double = 0.0,
    val message: String = "",
)

/** POST simulator/expenses-increase */
data class ExpensesIncreaseDto(
    @SerializedName("current_monthly_expenses") val currentMonthlyExpenses: Double = 0.0,
    @SerializedName("monthly_increase") val monthlyIncrease: Double = 0.0,
    @SerializedName("new_monthly_expenses") val newMonthlyExpenses: Double = 0.0,
    @SerializedName("current_available") val currentAvailable: Double = 0.0,
    @SerializedName("new_available") val newAvailable: Double = 0.0,
    @SerializedName("yearly_impact") val yearlyImpact: Double = 0.0,
    val message: String = "",
)

/** POST simulator/save-extra */
data class SaveExtraDto(
    @SerializedName("monthly_amount") val monthlyAmount: Double = 0.0,
    val months: Int = 12,
    @SerializedName("total_deposited") val totalDeposited: Double = 0.0,
    @SerializedName("total_value") val totalValue: Double = 0.0,
    val returns: Double = 0.0,
    val message: String = "",
    val goals: List<SaveExtraGoalDto> = emptyList(),
)

data class SaveExtraGoalDto(
    @SerializedName("goal_id") val goalId: Long = 0,
    val name: String = "",
    @SerializedName("remaining_amount") val remainingAmount: Double = 0.0,
    @SerializedName("months_with_extra_only") val monthsWithExtraOnly: Int? = null,
)

// ---- Notifications ---------------------------------------------------------------------------

data class NotificationsDto(
    val items: List<NotificationDto> = emptyList(),
    @SerializedName("unread_count") val unreadCount: Int = 0,
)

data class NotificationDto(
    val id: Long = 0,
    val type: String = "general",
    val title: String = "",
    val body: String? = null,
    @SerializedName("is_read") val isRead: Boolean = false,
    @SerializedName("created_at") val createdAt: String? = null,
)

// ---- My money (GET /money) ------------------------------------------------------------------

data class MoneyDto(
    val today: String = "",
    @SerializedName("balance_source") val balanceSource: String = "plan",
    @SerializedName("balance_day") val balanceDay: String = "",
    @SerializedName("opening_balance") val openingBalance: Double = 0.0,
    val cushion: Double? = null,
    @SerializedName("since_anchor") val sinceAnchor: SinceAnchorDto = SinceAnchorDto(),
    val salary: Double = 0.0,
    @SerializedName("salary_day") val salaryDay: Int = 1,
    val accounts: List<AccountDto> = emptyList(),
    @SerializedName("income_sources") val incomeSources: List<IncomeSourceDto> = emptyList(),
    val investments: List<InvestmentDto> = emptyList(),
    val loans: List<LoanDto> = emptyList(),
    @SerializedName("goal_settings") val goalSettings: List<GoalSettingDto> = emptyList(),
    @SerializedName("goal_pace") val goalPace: List<GoalPaceDto> = emptyList(),
)

data class SinceAnchorDto(
    val spent: Double = 0.0,
    @SerializedName("goal_saved") val goalSaved: Double = 0.0,
    @SerializedName("bills_paid") val billsPaid: Double = 0.0,
)

data class AccountDto(val id: Long = 0, val name: String = "", val kind: String = "bank", val balance: Double = 0.0)

data class AccountsDto(val accounts: List<AccountDto> = emptyList())

data class IncomeSourceDto(
    val id: Long = 0,
    val name: String = "",
    val kind: String = "salary",
    val amount: Double = 0.0,
    @SerializedName("day_of_month") val dayOfMonth: Int = 1,
    val active: Boolean = true,
)

data class InvestmentDto(
    val id: Long = 0,
    val name: String = "",
    val kind: String = "other",
    val invested: Double = 0.0,
    @SerializedName("current_value") val currentValue: Double = 0.0,
    @SerializedName("monthly_amount") val monthlyAmount: Double = 0.0,
    @SerializedName("debit_day") val debitDay: Int? = null,
    @SerializedName("maturity_date") val maturityDate: String? = null,
    /** UTC "2027-01-18 09:30:00": when the value was last entered. */
    @SerializedName("updated_at") val updatedAt: String = "",
)

data class LoanDto(
    val id: Long = 0,
    val name: String = "",
    val kind: String = "other",
    val outstanding: Double = 0.0,
    val emi: Double = 0.0,
    @SerializedName("emi_day") val emiDay: Int = 5,
    @SerializedName("interest_rate") val interestRate: Double? = null,
    @SerializedName("months_left") val monthsLeft: Int? = null,
    @SerializedName("updated_at") val updatedAt: String = "",
)

data class GoalSettingDto(
    @SerializedName("goal_id") val goalId: Long = 0,
    val priority: Int = 2,
    @SerializedName("is_safety_fund") val isSafetyFund: Boolean = false,
)

data class GoalPaceDto(
    @SerializedName("goal_id") val goalId: Long = 0,
    @SerializedName("last_90_days") val last90Days: Double = 0.0,
)
