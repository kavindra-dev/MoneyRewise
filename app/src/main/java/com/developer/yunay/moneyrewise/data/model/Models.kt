package com.developer.yunay.moneyrewise.data.model

import androidx.annotation.StringRes
import com.developer.yunay.moneyrewise.R

data class UserProfile(
    val phoneCountryCode: String = "+91",
    val phoneNumber: String = "",
    val firstName: String = "",
    val lastName: String = "",
    /** Display text, e.g. "Male", "Prefer not to say". */
    val gender: String = "",
    /** "dd/MM/yyyy", as the date picker shows it. */
    val dateOfBirth: String = "",
)

data class FinancialSetup(
    val monthlySalary: Long = 0,
    val currentBalance: Long = 0,
    val saveGrowTarget: Long = 0,
    val essentialTarget: Long = 0,
    val bufferTarget: Long = 0,
    val existingSavings: Long = 0,
    val existingDebt: Long = 0,
)

enum class SpendTrend { UP, NORMAL, DOWN }

data class SpendCategory(
    val name: String,
    val amount: Long,
    val trend: SpendTrend,
    val delta: Long = 0,
    val categoryId: Long = 0,
    /** Ready-made label from the API: "↑ ₹500", "↓ ₹300", "→ Normal" or "New". */
    val trendLabel: String = "",
    /** This month's individual spends in this category, newest first. */
    val spends: List<Spend> = emptyList(),
)

/** One spend. [date] is "dd/MM/yyyy" when sent from the form, "24 Dec" when it comes from the API. */
data class Spend(
    val date: String,
    val spendFor: String,
    val amount: Long,
    val id: Long = 0,
    val note: String = "",
    /** "24 Dec 2026", for the detail screen. */
    val longDate: String = date,
    /** "24/12/2026", to prefill the Edit form. */
    val formDate: String = "",
    val categoryId: Long = 0,
    /** "2026-12-24" */
    val isoDate: String = "",
)

/** An option of the dropdown at the top of an "Add new …" screen; [apiValue] is what the API stores. */
interface EntryType {
    @get:StringRes val label: Int
    val apiValue: String
}

/** "Select Spending Type" on Add New Spending, sent as spend_type; the API files the spend under a category of that type. */
enum class SpendType(override val label: Int, override val apiValue: String) : EntryType {
    Essentials(R.string.spend_type_essentials, "essentials"),
    Spending(R.string.spend_type_spending, "spending"),
    Others(R.string.spend_type_other, "others"),
}

/** "Select your Goal" on Add New Goal, sent as goal_type. */
enum class GoalType(override val label: Int, override val apiValue: String) : EntryType {
    Saving(R.string.goal_type_saving, "saving"),
    Investment(R.string.goal_type_investment, "investment"),
    NewGoal(R.string.goal_type_new, "new_goal"),
}

data class Bill(
    val date: String,
    val name: String,
    val amount: Long,
    val id: Long = 0,
    /** "10 Jan, 2027", for the detail screen. */
    val longDate: String = date,
    /** True for a bill that comes back every month. */
    val monthly: Boolean = false,
    val isOverdue: Boolean = false,
    /** "2027-01-10", for the cash forecast. */
    val dueIso: String = "",
)

/** A spend added automatically every month ("Repeat every month"). */
data class RecurringSpend(
    val id: Long,
    val spendFor: String,
    val amount: Long,
    val dayOfMonth: Int,
    /** "5 Jan, 2027" */
    val nextDate: String,
    val active: Boolean,
    val category: String = "",
    /** "2027-01-05", for the cash forecast. */
    val nextIso: String = "",
)

data class Goal(
    val name: String,
    val saved: Long,
    val target: Long,
    val endDate: String = "",
    val id: Long = 0,
    val note: String = "",
    /** "31 Mar 2027", for the detail screen; blank when the goal has no end date. */
    val longEndDate: String = "",
    /** The API's goal_type ("saving", "investment", "new_goal"), or null. */
    val goalType: String? = null,
    /** "2027-03-31", or blank. */
    val endIso: String = "",
) {
    val progress: Float get() = if (target == 0L) 0f else (saved.toFloat() / target).coerceIn(0f, 1f)
}

/** One "Add money" on a goal. */
data class GoalContribution(
    val id: Long,
    val amount: Long,
    /** "29 Dec, 2026" */
    val date: String,
    /** "2026-12-29", for grouping by month. */
    val isoDate: String = "",
)

data class AppNotification(val id: Int, val message: String, val isRead: Boolean = true)

/** "Food spending is higher" card on Home. */
data class HomeInsight(
    val categoryId: Long,
    val title: String,
    val message: String,
    val impact: String,
    val action: String,
    val suggestedLimit: Long,
)

/** Everything the Home screen shows, as worked out by the API for the current month. */
data class HomeSummary(
    val greeting: String = "",
    val firstName: String = "",
    val statusText: String = "",
    val onTrack: Boolean = true,
    val income: Long = 0,
    val essentials: Long = 0,
    val spending: Long = 0,
    val savings: Long = 0,
    val saveGrowSpending: Long = 0,
    val goalSavings: Long = 0,
    /** Inside [essentials]: bills paid and loan EMIs this month, which weren't logged as spends. */
    val autoEssentials: Long = 0,
    /** Inside [savings]: SIP/RD instalments this month. */
    val autoSavings: Long = 0,
    val availableThisMonth: Long = 0,
    val insight: HomeInsight? = null,
    val upcomingBillsTotal: Long = 0,
    val unreadNotifications: Int = 0,
)

/** Where the app goes after sign-in or on launch, from the API's `next_step`. */
enum class NextStep { PERSONAL_DETAILS, FINANCIAL_PLAN, HOME }

/** One month for the Monthly report: what came in, where it went and how it compares with the plan. */
data class MonthReport(
    val month: java.time.YearMonth,
    val income: Long,
    val essentials: Long,
    val spending: Long,
    val savings: Long,
    val leftOver: Long,
    val onTrack: Boolean,
    val saveTarget: Long,
    val essentialsTarget: Long,
    val bufferTarget: Long,
    /** Up to three (category name, amount), biggest first. */
    val topCategories: List<Pair<String, Long>>,
    /** Essentials + everyday spending in the month before; null when it couldn't be loaded. */
    val previousSpent: Long?,
    val previousSaved: Long?,
) {
    val spent: Long get() = essentials + spending
    val hasData: Boolean get() = spent > 0 || savings > 0
}
