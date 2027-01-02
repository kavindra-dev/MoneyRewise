package com.developer.yunay.moneyrewise.ui.screens.simulator

import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import androidx.annotation.StringRes
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import androidx.compose.ui.unit.sp
import com.developer.yunay.moneyrewise.ui.components.CenteredHeader
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import androidx.compose.ui.unit.dp
import com.developer.yunay.moneyrewise.ui.components.BottomTab
import com.developer.yunay.moneyrewise.ui.components.ChevronRow
import com.developer.yunay.moneyrewise.ui.components.MainTabScaffold
import kotlinx.coroutines.launch

enum class Scenario(@StringRes val title: Int) {
    SalaryChange(R.string.scenario_salary),
    NoIncome(R.string.scenario_no_income),
    ExpensesIncrease(R.string.scenario_expenses),
    SaveExtra(R.string.scenario_save_extra),
    CanIBuy(R.string.scenario_can_i_buy),
    LoanCheck(R.string.scenario_loan),
}

/** Figma "14 What-If Simulator". */
@Composable
fun SimulatorScreen(
    onTabSelected: (BottomTab) -> Unit,
    onScenario: (Scenario) -> Boolean,
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    MainTabScaffold(selectedTab = BottomTab.Simulator, onTabSelected = onTabSelected, horizontalPadding = 28.dp, spacing = 16.dp) {
        CenteredHeader(stringResource(R.string.simulator_title), stringResource(R.string.simulator_subtitle))
        Spacer(Modifier.height(2.dp))
        Scenario.entries.forEach { scenario ->
            val title = stringResource(scenario.title)
            val soon = stringResource(R.string.coming_soon, title)
            ChevronRow(title, fontSize = 16.sp, cornerRadius = 16.dp, height = 52.dp, onClick = {
                // Scenarios without a design yet report back so we can tell the user.
                if (!onScenario(scenario)) scope.launch { snackbar.showSnackbar(soon) }
            })
        }
        SnackbarHost(snackbar)
    }
}

@PhonePreview
@Composable
private fun SimulatorPreview() = PreviewTheme { SimulatorScreen(onTabSelected = {}, onScenario = { true }) }
