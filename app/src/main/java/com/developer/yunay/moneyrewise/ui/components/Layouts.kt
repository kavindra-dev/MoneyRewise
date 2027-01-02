package com.developer.yunay.moneyrewise.ui.components

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import androidx.compose.material3.Text
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.developer.yunay.moneyrewise.ui.theme.AppBackground

/**
 * Standard single-column screen: scrollable content with 28dp side margins and an optional
 * action pinned to the bottom (Continue / Save / Verify …).
 */
@Composable
fun FormScreenLayout(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 28.dp,
    spacing: Dp = 16.dp,
    /** Space under the bottom button. The "Add new …" designs keep Save higher (about 96). */
    bottomPadding: Dp = 40.dp,
    bottomAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    ScreenBackground(modifier) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = horizontalPadding)
                    .padding(top = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(spacing),
                content = content
            )
            if (bottomAction != null) {
                Box(Modifier.padding(horizontal = horizontalPadding).padding(top = 8.dp, bottom = bottomPadding)) { bottomAction() }
            }
        }
    }
}

/** Scaffold for the five bottom-navigation tabs. */
@Composable
fun MainTabScaffold(
    selectedTab: BottomTab,
    onTabSelected: (BottomTab) -> Unit,
    floatingAction: (@Composable () -> Unit)? = null,
    horizontalPadding: Dp = 20.dp,
    spacing: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        containerColor = AppBackground,
        contentWindowInsets = WindowInsets(0),
        bottomBar = { BottomNavBar(selected = selectedTab, onSelect = onTabSelected) },
        floatingActionButton = { floatingAction?.invoke() },
    ) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(PaddingValues(horizontal = horizontalPadding, vertical = 24.dp)),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            val suspended by com.developer.yunay.moneyrewise.data.remote.ApiClient.suspended.collectAsState()
            if (suspended) SuspendedBanner(onClick = { onTabSelected(BottomTab.Profile) })
            content()
            Spacer(Modifier.height(if (floatingAction != null) 72.dp else 0.dp))
        }
    }
}

@PhonePreview
@Composable
private fun FormScreenLayoutPreview() = PreviewTheme {
    FormScreenLayout(bottomAction = { PrimaryButton(text = "Save", onClick = {}) }) {
        ScreenHeader(title = "Form screen", subtitle = "Scrollable content with a button pinned to the bottom.", onBack = {})
        LabeledTextField(label = "Field", value = "Value", onValueChange = {})
    }
}

/** "Your account is suspended": shown on every tab while the account is view-only; tapping opens Profile. */
@Composable
fun SuspendedBanner(onClick: (() -> Unit)? = null) {
    AppCard(
        Modifier.fillMaxWidth(), cornerRadius = 16.dp, containerColor = com.developer.yunay.moneyrewise.ui.theme.WarningContainer,
        contentPadding = PaddingValues(14.dp), onClick = onClick,
    ) {
        Text(stringResource(R.string.account_suspended_title), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.account_suspended_banner), fontSize = 13.sp, lineHeight = 18.sp, color = TextSecondary)
    }
}

@PhonePreview
@Composable
private fun MainTabScaffoldPreview() = PreviewTheme {
    MainTabScaffold(selectedTab = BottomTab.Spending, onTabSelected = {}, floatingAction = { AddFab(onClick = {}) }) {
        Text("Tab screen content")
    }
}
