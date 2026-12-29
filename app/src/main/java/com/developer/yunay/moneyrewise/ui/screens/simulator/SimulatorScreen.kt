package com.developer.yunay.moneyrewise.ui.screens.simulator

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

enum class Scenario(val title: String) {
    SalaryChange("Salary Increases / Decreases"),
    NoIncome("No income for certain months"),
    ExpensesIncrease("Expenses increases"),
    SaveExtra("Save extra"),
    CanIBuy("I buy this ?"),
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
        CenteredHeader("What if…", "Explore how one change could affect your financial future.")
        Spacer(Modifier.height(2.dp))
        Scenario.entries.forEach { scenario ->
            ChevronRow(scenario.title, fontSize = 16.sp, cornerRadius = 16.dp, height = 52.dp, onClick = {
                // Scenarios without a design yet report back so we can tell the user.
                if (!onScenario(scenario)) scope.launch { snackbar.showSnackbar("${scenario.title} – coming soon") }
            })
        }
        SnackbarHost(snackbar)
    }
}

@PhonePreview
@Composable
private fun SimulatorPreview() = PreviewTheme { SimulatorScreen(onTabSelected = {}, onScenario = { true }) }
