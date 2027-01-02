package com.developer.yunay.moneyrewise.navigation

import com.developer.yunay.moneyrewise.ui.screens.recurring.RecurringScreen
import com.developer.yunay.moneyrewise.ui.screens.report.MonthlyReportScreen
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.compose.currentBackStackEntryAsState
import com.developer.yunay.moneyrewise.ui.screens.detail.DetailSource
import com.developer.yunay.moneyrewise.ui.screens.detail.ItemDetailScreen
import com.developer.yunay.moneyrewise.ui.screens.spending.SpendingDetailScreen
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.developer.yunay.moneyrewise.data.model.NextStep
import com.developer.yunay.moneyrewise.data.remote.ApiClient
import com.developer.yunay.moneyrewise.ui.components.BottomTab
import com.developer.yunay.moneyrewise.ui.screens.addentry.AddBillScreen
import com.developer.yunay.moneyrewise.ui.screens.addentry.AddGoalScreen
import com.developer.yunay.moneyrewise.ui.screens.addentry.AddSpendScreen
import com.developer.yunay.moneyrewise.ui.screens.addentry.EditGoalScreen
import com.developer.yunay.moneyrewise.ui.screens.addentry.EditSpendScreen
import com.developer.yunay.moneyrewise.ui.screens.auth.OtpScreen
import com.developer.yunay.moneyrewise.ui.screens.auth.SignInScreen
import com.developer.yunay.moneyrewise.ui.screens.bills.UpcomingBillsScreen
import com.developer.yunay.moneyrewise.ui.screens.canibuy.CanIBuyScreen
import com.developer.yunay.moneyrewise.ui.screens.goals.GoalsScreen
import com.developer.yunay.moneyrewise.ui.screens.home.HomeScreen
import com.developer.yunay.moneyrewise.ui.screens.incomeloss.IncomeLossScreen
import com.developer.yunay.moneyrewise.ui.screens.notifications.NotificationsScreen
import com.developer.yunay.moneyrewise.ui.screens.onboarding.FinancialSetupScreen
import com.developer.yunay.moneyrewise.ui.screens.onboarding.PersonalDetailsScreen
import com.developer.yunay.moneyrewise.ui.screens.onboarding.PlanScreen
import com.developer.yunay.moneyrewise.ui.screens.profile.ProfileItem
import com.developer.yunay.moneyrewise.ui.screens.profile.ProfileScreen
import com.developer.yunay.moneyrewise.ui.screens.simulator.Scenario
import com.developer.yunay.moneyrewise.ui.screens.simulator.SimulatorScreen
import com.developer.yunay.moneyrewise.ui.screens.whatif.WhatIfKind
import com.developer.yunay.moneyrewise.ui.screens.whatif.WhatIfScreen
import com.developer.yunay.moneyrewise.ui.screens.spending.SpendingScreen
import com.developer.yunay.moneyrewise.ui.screens.splash.LaunchTarget
import com.developer.yunay.moneyrewise.ui.screens.splash.SplashScreen
import com.developer.yunay.moneyrewise.ui.screens.start.StartScreen
import com.developer.yunay.moneyrewise.ui.screens.welcome.WelcomeScreen

import com.developer.yunay.moneyrewise.data.money.WealthKind
import com.developer.yunay.moneyrewise.ui.screens.money.AccountsScreen
import com.developer.yunay.moneyrewise.ui.screens.money.EmiCheckScreen
import com.developer.yunay.moneyrewise.ui.screens.money.ForecastScreen
import com.developer.yunay.moneyrewise.ui.screens.money.MoneyScoreScreen
import com.developer.yunay.moneyrewise.ui.screens.money.MyMoneyScreen
import com.developer.yunay.moneyrewise.ui.screens.money.WealthEditScreen

private const val ANIM_MS = 350

/** Screens before the app proper: a notification's screen waits until these are past. */
private val PRE_SIGN_IN_ROUTES = setOf(
    Routes.START, Routes.SPLASH, Routes.WELCOME, Routes.SIGN_IN, Routes.OTP, Routes.PERSONAL_DETAILS, Routes.PLAN, Routes.SETUP,
)

/** The route a tapped notification asked for (set by MainActivity). */
object PendingOpen {
    val route = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
}
private val tabRoutes = setOf(Routes.HOME, Routes.SPENDING, Routes.GOALS, Routes.SIMULATOR, Routes.PROFILE)

@Composable
fun AppNavHost(modifier: Modifier = Modifier, navController: NavHostController = rememberNavController()) {
    // The server rejected the saved token (expired / signed out elsewhere): back to sign-in.
    LaunchedEffect(navController) {
        ApiClient.sessionExpired.collect {
            navController.navigate(Routes.SIGN_IN) { popUpTo(navController.graph.id) { inclusive = true } }
        }
    }
    // A reminder was tapped (bill, monthly report): open its screen once the user is signed in
    // and past the launch screens.
    val pending by PendingOpen.route.collectAsState()
    val current by navController.currentBackStackEntryAsState()
    LaunchedEffect(pending, current?.destination?.route) {
        val route = pending ?: return@LaunchedEffect
        val at = current?.destination?.route ?: return@LaunchedEffect
        if (ApiClient.isSignedIn && at !in PRE_SIGN_IN_ROUTES) {
            PendingOpen.route.value = null
            navController.navigate(route) { launchSingleTop = true }
        }
    }
    NavHost(
        navController = navController,
        startDestination = Routes.START,
        modifier = modifier,
        // Default: push screens in from the right, pop back to the right.
        enterTransition = {
            if (isTabSwitch()) fadeIn(tween(200))
            else slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(ANIM_MS))
        },
        exitTransition = {
            if (isTabSwitch()) fadeOut(tween(200))
            else slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(ANIM_MS))
        },
        popEnterTransition = {
            if (isTabSwitch()) fadeIn(tween(200))
            else slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(ANIM_MS))
        },
        popExitTransition = {
            if (isTabSwitch()) fadeOut(tween(200))
            else slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(ANIM_MS))
        },
    ) {
        // ---- Launch ---------------------------------------------------------------------------
        // Start -> Splash has no screen transition: the Splash screen begins in the exact Start
        // state (single MR mark) and animates the mark into the full "Money Rewise" name.
        composable(Routes.START, exitTransition = { ExitTransition.None }) {
            StartScreen(onFinished = {
                navController.navigate(Routes.SPLASH) { popUpTo(Routes.START) { inclusive = true } }
            })
        }
        composable(
            Routes.SPLASH,
            enterTransition = { EnterTransition.None },
            exitTransition = { fadeOut(tween(400)) },
        ) {
            SplashScreen(onFinished = { target ->
                val route = when (target) {
                    LaunchTarget.Welcome -> Routes.WELCOME
                    is LaunchTarget.SignedIn -> target.next.route()
                }
                navController.navigate(route) { popUpTo(Routes.SPLASH) { inclusive = true } }
            })
        }
        composable(Routes.WELCOME, enterTransition = { fadeIn(tween(400)) }) {
            WelcomeScreen(onStart = { navController.go(Routes.SIGN_IN) })
        }

        // ---- Onboarding -----------------------------------------------------------------------
        composable(Routes.SIGN_IN) {
            SignInScreen(onContinue = { navController.go(Routes.OTP) })
        }
        composable(Routes.OTP) {
            OtpScreen(
                onBack = { navController.back() },
                onVerified = { next ->
                    // Signed in: the auth screens should not be reachable with Back any more.
                    // A returning user skips the onboarding steps they already completed.
                    navController.navigate(next.route()) { popUpTo(navController.graph.id) { inclusive = true } }
                }
            )
        }
        composable(Routes.PERSONAL_DETAILS) {
            PersonalDetailsScreen(onContinue = { navController.go(Routes.PLAN) })
        }
        composable(Routes.PLAN) {
            PlanScreen(
                onContinue = { navController.go(Routes.setup(SetupMode.RECOMMENDED)) },
                onCreateOwn = { navController.go(Routes.setup(SetupMode.CUSTOM)) },
            )
        }
        composable(
            Routes.SETUP,
            arguments = listOf(navArgument("mode") { type = NavType.StringType; defaultValue = SetupMode.RECOMMENDED.name })
        ) { entry ->
            val mode = entry.arguments?.getString("mode")
            FinancialSetupScreen(
                onBack = { navController.back() },
                onSaved = {
                    if (mode == SetupMode.EDIT.name) navController.back()
                    else navController.navigate(Routes.HOME) {
                        // Onboarding is complete – Home becomes the root of the back stack.
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            )
        }

        // ---- Main tabs ------------------------------------------------------------------------
        composable(Routes.HOME) {
            HomeScreen(
                onTabSelected = navController::navigateToTab,
                onOpenNotifications = { navController.go(Routes.NOTIFICATIONS) },
                onOpenSpending = { navController.navigateToTab(BottomTab.Spending) },
                onOpenForecast = { navController.go(Routes.FORECAST) },
                onOpenScore = { navController.go(Routes.MONEY_SCORE) },
                onOpenMyMoney = { navController.go(Routes.MY_MONEY) },
            )
        }
        composable(Routes.SPENDING) {
            SpendingScreen(
                onTabSelected = navController::navigateToTab,
                onAddSpend = { navController.go(Routes.ADD_SPEND) },
                onOpenCategory = { id -> navController.go(Routes.spendingDetail(id)) },
                onOpenSpend = { id -> navController.go(Routes.itemDetail(DetailSource.Spending, id)) },
                onOpenForecast = { navController.go(Routes.FORECAST) },
                onOpenRecurring = { navController.go(Routes.RECURRING) },
            )
        }
        composable(
            Routes.SPENDING_DETAIL,
            arguments = listOf(navArgument("categoryId") { type = NavType.LongType }),
        ) { entry ->
            SpendingDetailScreen(
                categoryId = entry.arguments?.getLong("categoryId") ?: 0L,
                onBack = { navController.back() },
                onAddSpend = { navController.go(Routes.ADD_SPEND) },
                onOpenSpend = { id -> navController.go(Routes.itemDetail(DetailSource.Spending, id)) },
            )
        }
        composable(
            Routes.ITEM_DETAIL,
            arguments = listOf(
                navArgument("source") { type = NavType.StringType },
                navArgument("id") { type = NavType.LongType },
            ),
        ) { entry ->
            val source = entry.arguments?.getString("source")
                ?.let { name -> DetailSource.entries.firstOrNull { it.name == name } } ?: DetailSource.Spending
            val id = entry.arguments?.getLong("id") ?: 0L
            ItemDetailScreen(
                source = source,
                id = id,
                onBack = { navController.back() },
                onEdit = when (source) {
                    DetailSource.Spending -> ({ navController.go(Routes.editSpend(id)) })
                    DetailSource.Goal -> ({ navController.go(Routes.editGoal(id)) })
                    DetailSource.Bill -> null
                },
            )
        }
        composable(Routes.EDIT_SPEND, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            EditSpendScreen(id = entry.arguments?.getLong("id") ?: 0L, onBack = { navController.back() }, onSaved = { navController.back() })
        }
        composable(Routes.EDIT_GOAL, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            EditGoalScreen(id = entry.arguments?.getLong("id") ?: 0L, onBack = { navController.back() }, onSaved = { navController.back() })
        }
        composable(Routes.GOALS) {
            GoalsScreen(
                onTabSelected = navController::navigateToTab,
                onAddGoal = { navController.go(Routes.ADD_GOAL) },
                onOpenGoal = { id -> navController.go(Routes.itemDetail(DetailSource.Goal, id)) },
            )
        }
        composable(Routes.SIMULATOR) {
            SimulatorScreen(
                onTabSelected = navController::navigateToTab,
                onScenario = { scenario ->
                    when (scenario) {
                        Scenario.NoIncome -> { navController.go(Routes.INCOME_LOSS); true }
                        Scenario.CanIBuy -> { navController.go(Routes.CAN_I_BUY); true }
                        Scenario.SalaryChange -> { navController.go(Routes.whatIf(WhatIfKind.SalaryChange)); true }
                        Scenario.ExpensesIncrease -> { navController.go(Routes.whatIf(WhatIfKind.ExpensesIncrease)); true }
                        Scenario.SaveExtra -> { navController.go(Routes.whatIf(WhatIfKind.SaveExtra)); true }
                        Scenario.LoanCheck -> { navController.go(Routes.EMI_CHECK); true }
                    }
                }
            )
        }
        composable(Routes.PROFILE) {
            ProfileScreen(
                onTabSelected = navController::navigateToTab,
                onItem = { item ->
                    when (item) {
                        ProfileItem.PersonalInfo -> { navController.go(Routes.EDIT_PROFILE); true }
                        ProfileItem.FinancialPlan -> { navController.go(Routes.setup(SetupMode.EDIT)); true }
                        ProfileItem.UpcomingBills -> { navController.go(Routes.UPCOMING_BILLS); true }
                        ProfileItem.Notifications -> { navController.go(Routes.NOTIFICATIONS); true }
                        ProfileItem.MonthlyReport -> { navController.go(Routes.report()); true }
                        ProfileItem.Recurring -> { navController.go(Routes.RECURRING); true }
                        ProfileItem.MyMoney -> { navController.go(Routes.MY_MONEY); true }
                        ProfileItem.Forecast -> { navController.go(Routes.FORECAST); true }
                        ProfileItem.MoneyScore -> { navController.go(Routes.MONEY_SCORE); true }
                        else -> false
                    }
                },
                // Session cleared: go to Sign In with nothing left to go back to.
                onSignedOut = {
                    navController.navigate(Routes.SIGN_IN) { popUpTo(navController.graph.id) { inclusive = true } }
                },
            )
        }

        // ---- Secondary screens ----------------------------------------------------------------
        composable(Routes.UPCOMING_BILLS) {
            UpcomingBillsScreen(
                onBack = { navController.back() },
                onAddBill = { navController.go(Routes.ADD_BILL) },
                onOpenBill = { id -> navController.go(Routes.itemDetail(DetailSource.Bill, id)) },
            )
        }
        composable(Routes.RECURRING) {
            RecurringScreen(onBack = { navController.back() }, onAdd = { navController.go(Routes.ADD_SPEND) })
        }
        composable(
            Routes.REPORT,
            arguments = listOf(navArgument("month") { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) {
            MonthlyReportScreen(onBack = { navController.back() })
        }
        composable(Routes.FORECAST) {
            ForecastScreen(onBack = { navController.back() }, onOpenAccounts = { navController.go(Routes.ACCOUNTS) })
        }
        composable(Routes.MONEY_SCORE) {
            MoneyScoreScreen(onBack = { navController.back() })
        }
        composable(Routes.MY_MONEY) {
            MyMoneyScreen(
                onBack = { navController.back() },
                onOpenAccounts = { navController.go(Routes.ACCOUNTS) },
                onEdit = { kind, id -> navController.go(Routes.wealthEdit(kind, id)) },
            )
        }
        composable(Routes.ACCOUNTS) {
            AccountsScreen(onBack = { navController.back() })
        }
        composable(
            Routes.WEALTH_EDIT,
            arguments = listOf(navArgument("kind") { type = NavType.StringType }, navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val kind = entry.arguments?.getString("kind")?.let { k -> WealthKind.entries.firstOrNull { it.name == k } } ?: WealthKind.Income
            WealthEditScreen(kind = kind, id = entry.arguments?.getLong("id") ?: 0L, onBack = { navController.back() })
        }
        composable(Routes.EMI_CHECK) {
            EmiCheckScreen(onBack = { navController.back() })
        }
        composable(Routes.NOTIFICATIONS) {
            NotificationsScreen(onBack = { navController.back() })
        }
        composable(Routes.ADD_BILL) {
            AddBillScreen(onBack = { navController.back() }, onSaved = { navController.back() })
        }
        composable(Routes.ADD_SPEND) {
            AddSpendScreen(onBack = { navController.back() }, onSaved = { navController.back() })
        }
        composable(Routes.ADD_GOAL) {
            AddGoalScreen(onBack = { navController.back() }, onSaved = { navController.back() })
        }
        composable(Routes.CAN_I_BUY) {
            CanIBuyScreen(onBack = { navController.back() })
        }
        composable(Routes.INCOME_LOSS) {
            IncomeLossScreen(onBack = { navController.back() })
        }
        composable(
            Routes.WHAT_IF,
            arguments = listOf(navArgument("kind") { type = NavType.StringType }),
        ) {
            WhatIfScreen(onBack = { navController.back() })
        }
        composable(Routes.EDIT_PROFILE) {
            PersonalDetailsScreen(
                isEditing = true,
                onBack = { navController.back() },
                onContinue = { navController.back() },
                onAccountDeleted = {
                    navController.navigate(Routes.WELCOME) { popUpTo(navController.graph.id) { inclusive = true } }
                },
            )
        }
    }
}

/** API `next_step` -> the screen that continues the user's onboarding. */
private fun NextStep.route(): String = when (this) {
    NextStep.PERSONAL_DETAILS -> Routes.PERSONAL_DETAILS
    NextStep.FINANCIAL_PLAN -> Routes.PLAN
    NextStep.HOME -> Routes.HOME
}

private fun AnimatedContentTransitionScope<androidx.navigation.NavBackStackEntry>.isTabSwitch(): Boolean =
    initialState.destination.route in tabRoutes && targetState.destination.route in tabRoutes

/** Standard bottom-navigation behaviour: one copy per tab, state saved, Back returns to Home. */
fun NavHostController.navigateToTab(tab: BottomTab) {
    val route = when (tab) {
        BottomTab.Home -> Routes.HOME
        BottomTab.Spending -> Routes.SPENDING
        BottomTab.Goals -> Routes.GOALS
        BottomTab.Simulator -> Routes.SIMULATOR
        BottomTab.Profile -> Routes.PROFILE
    }
    navigate(route) {
        // Home is the root of the main back stack once onboarding is done.
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** True while the visible screen is fully shown, so a second quick tap (or a tap during a transition) is ignored. */
private val NavHostController.isIdle: Boolean
    get() = currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED

/** Opens [route] once: ignores double taps and never stacks the same screen twice. */
fun NavHostController.go(route: String) {
    if (isIdle) navigate(route) { launchSingleTop = true }
}

/** Back arrow / "after save" back: pops one screen only, even if tapped twice quickly. */
fun NavHostController.back() {
    if (isIdle && previousBackStackEntry != null) popBackStack()
}
