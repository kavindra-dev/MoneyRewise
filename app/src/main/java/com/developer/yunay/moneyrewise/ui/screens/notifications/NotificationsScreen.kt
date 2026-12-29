package com.developer.yunay.moneyrewise.ui.screens.notifications

import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.model.AppNotification
import com.developer.yunay.moneyrewise.ui.preview.PreviewData
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary

/** Figma "Notification". */
@Composable
fun NotificationsScreen(onBack: () -> Unit, viewModel: NotificationsViewModel = viewModel()) {
    val items by viewModel.notifications.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    ErrorToast(error, viewModel::errorShown)
    NotificationsContent(items, onBack)
}

/** What the Notification screen draws for [items]; used by the screen and its previews. */
@Composable
fun NotificationsContent(items: List<AppNotification>, onBack: () -> Unit) {
    FormScreenLayout(horizontalPadding = 20.dp, spacing = 12.dp) {
        ScreenHeader(
            title = stringResource(R.string.notifications_title),
            subtitle = stringResource(R.string.notifications_subtitle),
            onBack = onBack,
            titleAlign = TextAlign.End,
            gap = 16.dp,
        )
        Spacer(Modifier.height(4.dp))
        if (items.isEmpty()) Text(stringResource(R.string.notifications_empty), fontSize = 13.sp, color = TextSecondary)
        items.forEach { n ->
            AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
                Text(n.message, fontSize = 13.sp, color = if (n.isRead) TextSecondary else TextPrimary)
            }
        }
    }
}

@PhonePreview
@Composable
private fun NotificationsPreview() = PreviewTheme { NotificationsContent(PreviewData.notifications, {}) }
