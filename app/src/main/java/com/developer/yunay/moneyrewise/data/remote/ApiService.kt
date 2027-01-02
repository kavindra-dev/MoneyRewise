package com.developer.yunay.moneyrewise.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * The PHP API's endpoints used by the app. Paths are relative to BuildConfig.API_BASE_URL
 * (https://moneyrewise.yunayinnovation.com/api/ by default). Request bodies are sent as JSON maps whose keys
 * match the API's field names; see README.md in the ServerAsset project for every field.
 */
interface ApiService {

    // 03 Mobile Sign In / 04 OTP
    @POST("auth/send-otp")
    suspend fun sendOtp(@Body body: Map<String, String>): ApiEnvelope<SendOtpDto>

    @POST("auth/verify-otp")
    suspend fun verifyOtp(@Body body: Map<String, String>): ApiEnvelope<AuthDto>

    @GET("auth/me")
    suspend fun me(): ApiEnvelope<UserDto>

    @POST("auth/logout")
    suspend fun logout(): ApiEnvelope<Any?>

    // 05 Personal Details
    @PUT("profile")
    suspend fun updateProfile(@Body body: Map<String, String>): ApiEnvelope<UserDto>

    /** Makes the account view-only until [reactivateAccount]. */
    @POST("profile/suspend")
    suspend fun suspendAccount(): ApiEnvelope<UserDto>

    @POST("profile/reactivate")
    suspend fun reactivateAccount(): ApiEnvelope<UserDto>

    /** Permanently deletes the account and all its data: {confirm: "DELETE"}. */
    @HTTP(method = "DELETE", path = "profile", hasBody = true)
    suspend fun deleteAccount(@Body body: Map<String, String>): ApiEnvelope<Any?>

    // 06 Plan / 07 Recommended Setup / Profile > Financial plan
    @GET("plan")
    suspend fun plan(): ApiEnvelope<PlanDto>

    @PUT("plan")
    suspend fun savePlan(@Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<PlanDto>

    // 08 Home / 09 Spending
    @GET("home")
    suspend fun home(@Query("month") month: String? = null): ApiEnvelope<HomeDto>

    @GET("spending")
    suspend fun spending(@Query("month") month: String? = null): ApiEnvelope<SpendingDto>

    @GET("expenses")
    suspend fun expenses(@Query("month") month: String? = null, @Query("per_page") perPage: Int = 100): ApiEnvelope<ExpensesDto>

    @POST("expenses")
    suspend fun addExpense(@Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<ExpenseDto>

    /** Edit a spend: any of {spent_on: "DD/MM/YYYY", spend_for, amount, note}. */
    @PUT("expenses/{id}")
    suspend fun updateExpense(@Path("id") id: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<ExpenseDto>

    @DELETE("expenses/{id}")
    suspend fun deleteExpense(@Path("id") id: Long): ApiEnvelope<Any?>

    @PUT("categories/{id}/limit")
    suspend fun setCategoryLimit(@Path("id") categoryId: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<Any?>

    // 10 Upcoming Bills
    @GET("bills")
    suspend fun bills(@Query("status") status: String = "upcoming"): ApiEnvelope<BillsDto>

    @POST("bills")
    suspend fun addBill(@Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<BillDto>

    /** Marks a bill paid; a monthly bill gets next month's copy. */
    @POST("bills/{id}/pay")
    suspend fun payBill(@Path("id") id: Long): ApiEnvelope<Any?>

    // Recurring spends ("Repeat every month")
    @GET("recurring")
    suspend fun recurring(): ApiEnvelope<RecurringListDto>

    /** {spend_for, amount, start_date: "DD/MM/YYYY", spend_type?, note?} */
    @POST("recurring")
    suspend fun addRecurring(@Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<RecurringDto>

    /** {active?: Boolean, amount?, spend_for?, note?} */
    @PUT("recurring/{id}")
    suspend fun updateRecurring(@Path("id") id: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<RecurringDto>

    @DELETE("recurring/{id}")
    suspend fun deleteRecurring(@Path("id") id: Long): ApiEnvelope<Any?>

    // 11 Goals
    @GET("goals")
    suspend fun goals(@Query("status") status: String = "all"): ApiEnvelope<GoalsDto>

    @POST("goals")
    suspend fun addGoal(@Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<GoalDto>

    /** Edit a goal: any of {name, target_amount, end_date: "DD/MM/YYYY", goal_type, note}. */
    @PUT("goals/{id}")
    suspend fun updateGoal(@Path("id") goalId: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<GoalDto>

    /** One goal with its contributions (newest first). */
    @GET("goals/{id}")
    suspend fun goal(@Path("id") goalId: Long): ApiEnvelope<GoalDto>

    /** Adds money to a goal at any time: {amount, contributed_on?: "DD/MM/YYYY"}. Returns the updated goal. */
    @POST("goals/{id}/contributions")
    suspend fun addGoalContribution(@Path("id") goalId: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<GoalDto>

    /** Removes one contribution; the server takes its amount off the goal's saved total. */
    @DELETE("goals/{id}/contributions/{contributionId}")
    suspend fun removeGoalContribution(@Path("id") goalId: Long, @Path("contributionId") contributionId: Long): ApiEnvelope<GoalDto>

    // 13 Can I Buy / 15 Income Loss
    @POST("simulator/can-i-buy")
    suspend fun canIBuy(@Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<CanIBuyDto>

    @POST("simulator/income-loss")
    suspend fun incomeLoss(@Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<IncomeLossDto>

    // 14 What-If Simulator: the other three scenarios
    @POST("simulator/salary-change")
    suspend fun salaryChange(@Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<SalaryChangeDto>

    @POST("simulator/expenses-increase")
    suspend fun expensesIncrease(@Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<ExpensesIncreaseDto>

    @POST("simulator/save-extra")
    suspend fun saveExtra(@Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<SaveExtraDto>

    // Notifications
    @GET("notifications")
    suspend fun notifications(): ApiEnvelope<NotificationsDto>

    @POST("notifications/read-all")
    suspend fun markAllNotificationsRead(): ApiEnvelope<Any?>

    // My money: balances, income sources, investments, loans and goal priority
    @GET("money")
    suspend fun money(): ApiEnvelope<MoneyDto>

    /** Replaces the list of accounts with what each holds now: {accounts: [{id?, name, kind, balance}]}. */
    @PUT("money/accounts")
    suspend fun saveAccounts(@Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<AccountsDto>

    /** {cushion}: the least cash to keep; null for the app's default. */
    @PUT("money/settings")
    suspend fun saveMoneySettings(@Body body: Map<String, @JvmSuppressWildcards Any?>): ApiEnvelope<Any?>

    /** [kind] is "income-sources", "investments" or "loans". */
    @POST("{kind}")
    suspend fun addWealthItem(@Path("kind") kind: String, @Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<Any?>

    @PUT("{kind}/{id}")
    suspend fun updateWealthItem(@Path("kind") kind: String, @Path("id") id: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<Any?>

    @DELETE("{kind}/{id}")
    suspend fun deleteWealthItem(@Path("kind") kind: String, @Path("id") id: Long): ApiEnvelope<Any?>

    /** {priority?: 1 high | 2 medium | 3 low, is_safety_fund?: bool} */
    @PUT("goals/{id}/settings")
    suspend fun saveGoalSettings(@Path("id") goalId: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): ApiEnvelope<GoalSettingDto>
}
