package com.developer.yunay.moneyrewise.ui.screens.profile

import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import androidx.annotation.StringRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.developer.yunay.moneyrewise.ui.components.LanguageDialog
import com.developer.yunay.moneyrewise.ui.theme.SurfaceWhite
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import com.developer.yunay.moneyrewise.ui.components.CenteredHeader
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.ui.components.BottomTab
import com.developer.yunay.moneyrewise.ui.components.ChevronRow
import com.developer.yunay.moneyrewise.ui.components.MainTabScaffold
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import kotlinx.coroutines.launch

enum class ProfileItem(@StringRes val title: Int) {
    PersonalInfo(R.string.profile_personal_info),
    MyMoney(R.string.mymoney_title),
    Forecast(R.string.forecast_title),
    MoneyScore(R.string.score_title),
    FinancialPlan(R.string.profile_financial_plan),
    UpcomingBills(R.string.profile_bills),
    MonthlyReport(R.string.report_title),
    Recurring(R.string.recurring_title),
    Notifications(R.string.profile_notifications),
    Language(R.string.profile_language),
    Privacy(R.string.profile_privacy),
    Help(R.string.profile_help),
}

/** Figma "17 Profile", plus a "Sign out →" link at the bottom. */
@Composable
fun ProfileScreen(
    onTabSelected: (BottomTab) -> Unit,
    onItem: (ProfileItem) -> Boolean,
    onSignedOut: () -> Unit,
    viewModel: ProfileViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }
    ProfileContent(
        isSigningOut = state.isSigningOut,
        onTabSelected = onTabSelected,
        onItem = onItem,
        onSignOut = viewModel::signOut,
        onEnable = viewModel::reactivate,
    )
}

@Composable
private fun ProfileContent(
    isSigningOut: Boolean,
    onTabSelected: (BottomTab) -> Unit,
    onItem: (ProfileItem) -> Boolean,
    onSignOut: () -> Unit,
    onEnable: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var languageOpen by rememberSaveable { mutableStateOf(false) }
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    MainTabScaffold(selectedTab = BottomTab.Profile, onTabSelected = onTabSelected, horizontalPadding = 28.dp, spacing = 16.dp) {
        CenteredHeader(stringResource(R.string.profile_title), stringResource(R.string.profile_subtitle))
        // The tab scaffold already shows the suspended banner; here it gets an "Enable account" button
        val suspended by com.developer.yunay.moneyrewise.data.remote.ApiClient.suspended.collectAsState()
        if (suspended) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = onEnable) {
                    Text(stringResource(R.string.account_enable), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = com.developer.yunay.moneyrewise.ui.theme.SuccessGreen)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        ProfileItem.entries.forEach { item ->
            val title = stringResource(item.title)
            val soon = stringResource(R.string.coming_soon, title)
            ChevronRow(title, onClick = {
                when {
                    item == ProfileItem.Language -> languageOpen = true
                    !onItem(item) -> scope.launch { snackbar.showSnackbar(soon) }
                }
            })
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SignOutLink(isSigningOut = isSigningOut, onClick = { confirmSignOut = true })
        }
        SnackbarHost(snackbar)
    }
    if (languageOpen) LanguageDialog(onDismiss = { languageOpen = false })
    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(18.dp),
            title = { Text(stringResource(R.string.sign_out_confirm_title), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = { Text(stringResource(R.string.sign_out_confirm_message), fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { confirmSignOut = false; onSignOut() }) {
                    Text(stringResource(R.string.sign_out), fontWeight = FontWeight.Bold, color = PrimaryNavy)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text(stringResource(R.string.action_cancel), color = TextSecondary) }
            },
        )
    }
}

/** Underlined navy "Sign out" with a right arrow; shows a small spinner while the API call runs. */
@Composable
private fun SignOutLink(isSigningOut: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = !isSigningOut, role = Role.Button, onClickLabel = stringResource(R.string.sign_out), onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            stringResource(R.string.sign_out),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = PrimaryNavy,
            textDecoration = TextDecoration.Underline,
        )
        if (isSigningOut) {
            CircularProgressIndicator(color = PrimaryNavy, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
        } else {
            Text("→", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
        }
    }
}

@PhonePreview
@Composable
private fun ProfilePreview() = PreviewTheme {
    ProfileContent(isSigningOut = false, onTabSelected = {}, onItem = { true }, onSignOut = {})
}
