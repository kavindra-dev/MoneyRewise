package com.developer.yunay.moneyrewise.data.money

import java.time.LocalDate

/** A bank account, cash or wallet and what it held when the user last entered balances. */
data class MoneyAccount(val id: Long, val name: String, val kind: String, val balance: Long)

data class IncomeSource(
    val id: Long,
    val name: String,
    /** salary, freelance, business, rent, interest, other */
    val kind: String,
    val amount: Long,
    val dayOfMonth: Int,
    val active: Boolean = true,
)

data class Investment(
    val id: Long,
    val name: String,
    /** sip, mutual_fund, stocks, fd, rd, ppf, gold, other */
    val kind: String,
    val invested: Long,
    /** The value the user entered on [valueDate]. */
    val currentValue: Long,
    /** SIP / RD instalment, 0 for a one-time investment. */
    val monthlyAmount: Long = 0,
    val debitDay: Int? = null,
    val maturityDate: LocalDate? = null,
    val valueDate: LocalDate,
)

data class Loan(
    val id: Long,
    val name: String,
    /** home, car, bike, personal, education, credit_card, other */
    val kind: String,
    /** What was left to repay on [balanceDate]. */
    val outstanding: Long,
    val emi: Long,
    val emiDay: Int,
    /** Yearly %, when the user knows it. */
    val interestRate: Double? = null,
    val monthsLeft: Int? = null,
    val balanceDate: LocalDate,
)

data class GoalSetting(val priority: Int = PRIORITY_MEDIUM, val isSafetyFund: Boolean = false)

const val PRIORITY_HIGH = 1
const val PRIORITY_MEDIUM = 2
const val PRIORITY_LOW = 3

/** GET /money, in the app's units (whole rupees, dates). */
data class MoneyData(
    val today: LocalDate,
    /** "accounts" once the user entered balances, else "plan" (the balance from the financial plan). */
    val balanceSource: String,
    /** Balances were entered at the end of this day; everything after it changes cash. */
    val balanceDay: LocalDate,
    val openingBalance: Long,
    /** The least cash the user wants to keep, or null for the default. */
    val cushion: Long?,
    val spentSince: Long,
    val goalSavedSince: Long,
    val billsPaidSince: Long,
    val salary: Long,
    val salaryDay: Int,
    val accounts: List<MoneyAccount> = emptyList(),
    val incomes: List<IncomeSource> = emptyList(),
    val investments: List<Investment> = emptyList(),
    val loans: List<Loan> = emptyList(),
    val goalSettings: Map<Long, GoalSetting> = emptyMap(),
    /** Money added to each goal in the last 90 days. */
    val goalPace90: Map<Long, Long> = emptyMap(),
)

/** An unpaid bill, for the forecast. */
data class BillDue(val name: String, val amount: Long, val dueDate: LocalDate, val monthly: Boolean)

/** An active repeating spend, for the forecast. */
data class RepeatSpend(val name: String, val amount: Long, val dayOfMonth: Int, val nextDate: LocalDate)

/** A goal as the planner sees it. */
data class GoalInput(
    val id: Long,
    val name: String,
    val saved: Long,
    val target: Long,
    val endDate: LocalDate?,
)

/** The plan and this month's figures from Home. */
data class PlanInput(
    val essentialsTarget: Long,
    val bufferTarget: Long,
    val saveTarget: Long,
    val existingSavings: Long,
    val existingDebt: Long,
    /** Essentials + everyday spending logged this month. */
    val spentThisMonth: Long,
    /** Goal contributions + Save & Grow spends this month. */
    val savedThisMonth: Long,
    val goalSavedThisMonth: Long,
)

/** The three lists on "My money" that have their own API paths. */
enum class WealthKind(val path: String) { Income("income-sources"), Investment("investments"), Loan("loans") }
