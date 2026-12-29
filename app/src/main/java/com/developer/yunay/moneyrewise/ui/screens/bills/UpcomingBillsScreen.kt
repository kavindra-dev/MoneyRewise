package com.developer.yunay.moneyrewise.ui.screens.bills

import com.developer.yunay.moneyrewise.ui.theme.DangerRed
import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.ui.preview.PreviewData
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.data.model.Bill
import com.developer.yunay.moneyrewise.ui.components.AddFab
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.theme.InfoContainer
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.util.toRupees

/** Figma "10 Upcoming Bills". */
@Composable
fun UpcomingBillsScreen(
    onBack: () -> Unit,
    onAddBill: () -> Unit,
    onOpenBill: (Long) -> Unit = {},
    viewModel: UpcomingBillsViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    UpcomingBillsContent(state, onBack, onAddBill, onOpenBill)
}

/** What the Upcoming Bills screen draws for a given [state]; used by the screen and its previews. */
@Composable
fun UpcomingBillsContent(
    state: UpcomingBillsUiState,
    onBack: () -> Unit,
    onAddBill: () -> Unit,
    onOpenBill: (Long) -> Unit = {},
) {
    Box(Modifier.fillMaxSize()) {
        FormScreenLayout(spacing = 16.dp) {
            ScreenHeader(
                title = stringResource(R.string.bills_title),
                subtitle = stringResource(R.string.bills_subtitle),
                onBack = onBack,
            )
            Spacer(Modifier.height(8.dp))
            if (state.bills.isEmpty()) Text(stringResource(R.string.bills_empty), fontSize = 14.sp, color = TextSecondary)
            state.bills.forEach { b -> BillRow(b, onClick = { onOpenBill(b.id) }) }
            Spacer(Modifier.height(14.dp))
            AppCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.bills_total), fontSize = 14.sp, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Text(state.total.toRupees(), fontSize = 27.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
            }
            Spacer(Modifier.height(80.dp))
        }
        AddFab(
            onClick = onAddBill,
            contentDescription = stringResource(R.string.bills_add),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 28.dp, bottom = 75.dp)
        )
    }
}

@Composable
private fun BillRow(bill: Bill, onClick: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 21.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(bill.date, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (bill.isOverdue) DangerRed else TextPrimary, modifier = Modifier.width(70.dp))
            Text(bill.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
            Text(bill.amount.toRupees(), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AccentOrange, textAlign = TextAlign.End, modifier = Modifier.width(100.dp))
        }
    }
}

@PhonePreview
@Composable
private fun UpcomingBillsPreview() = PreviewTheme { UpcomingBillsContent(UpcomingBillsUiState(PreviewData.bills, 27_899), {}, {}) }
