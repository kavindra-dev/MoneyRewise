package com.developer.yunay.moneyrewise.navigation

import com.developer.yunay.moneyrewise.ui.screens.detail.DetailSource

/** All destinations in the app, grouped in the order of the Figma flow. */
object Routes {
    // Launch / onboarding
    const val START = "start"
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val SIGN_IN = "sign_in"
    const val OTP = "otp"
    const val PERSONAL_DETAILS = "personal_details"
    const val PLAN = "plan_40_30_30"
    const val SETUP = "financial_setup?mode={mode}"
    fun setup(mode: SetupMode) = "financial_setup?mode=${mode.name}"

    // Main tabs
    const val HOME = "home"
    const val SPENDING = "spending"
    const val GOALS = "goals"
    const val SIMULATOR = "simulator"
    const val PROFILE = "profile"

    // Secondary screens
    const val UPCOMING_BILLS = "upcoming_bills"
    const val NOTIFICATIONS = "notifications"
    const val ADD_BILL = "add_bill"
    const val ADD_SPEND = "add_spend"
    const val SPENDING_DETAIL = "spending/{categoryId}"
    fun spendingDetail(categoryId: Long) = "spending/$categoryId"
    /** One detail screen for a spend, a goal or a bill; {source} is a DetailSource name. */
    const val ITEM_DETAIL = "detail/{source}/{id}"
    fun itemDetail(source: DetailSource, id: Long) = "detail/${source.name}/$id"
    const val ADD_GOAL = "add_goal"
    const val EDIT_SPEND = "edit_spend/{id}"
    fun editSpend(id: Long) = "edit_spend/$id"
    const val EDIT_GOAL = "edit_goal/{id}"
    fun editGoal(id: Long) = "edit_goal/$id"
    const val CAN_I_BUY = "can_i_buy"
    const val INCOME_LOSS = "income_loss"
    /** Salary change / Expenses increase / Save extra; {kind} is a WhatIfKind.routeKey. */
    const val WHAT_IF = "what_if/{kind}"
    fun whatIf(kind: com.developer.yunay.moneyrewise.ui.screens.whatif.WhatIfKind) = "what_if/${kind.routeKey}"
    const val EDIT_PROFILE = "edit_profile"
    const val RECURRING = "recurring"
    /** Monthly report; month is "2026-12" (this month when left out). */
    const val REPORT = "report?month={month}"
    fun report(month: String? = null) = if (month == null) "report" else "report?month=$month"

    // My money
    const val FORECAST = "forecast"
    const val MONEY_SCORE = "money_score"
    const val MY_MONEY = "my_money"
    const val ACCOUNTS = "accounts"
    /** Add ({id} 0) or edit an income source, investment or loan; {kind} is a WealthKind name. */
    const val WEALTH_EDIT = "wealth/{kind}/{id}"
    fun wealthEdit(kind: com.developer.yunay.moneyrewise.data.money.WealthKind, id: Long) = "wealth/${kind.name}/$id"
    const val EMI_CHECK = "emi_check"
}

/**
 * RECOMMENDED – "Continue" on the 40-30-30 plan: enter salary + balance, targets are calculated.
 * CUSTOM – "I'll create mine": every value is entered by the user (07-01 Edit Flow).
 * EDIT – opened from Profile ▸ Financial plan with the saved values.
 */
enum class SetupMode { RECOMMENDED, CUSTOM, EDIT }
