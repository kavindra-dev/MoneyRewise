package com.developer.yunay.moneyrewise.ui.screens.recurring

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.model.RecurringSpend
import com.developer.yunay.moneyrewise.data.repository.FinanceRepository
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.PrimaryButton
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import com.developer.yunay.moneyrewise.ui.theme.BrandOrange
import com.developer.yunay.moneyrewise.ui.theme.DangerRed
import com.developer.yunay.moneyrewise.ui.theme.SurfaceWhite
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.util.toRupees
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RecurringUiState(
    /** null while loading. */
    val items: List<RecurringSpend>? = null,
    /** Id of the item being paused, resumed or stopped. */
    val busyId: Long? = null,
    val error: String? = null,
)

/** Profile > Recurring spends: GET /recurring, pause/resume (PUT) and stop (DELETE). */
class RecurringViewModel(private val repository: FinanceRepository = FinanceRepository) : ViewModel() {
    private val busy = MutableStateFlow<Long?>(null)
    private val error = MutableStateFlow<String?>(null)
    val uiState: StateFlow<RecurringUiState> = combine(repository.recurring, busy, error, ::RecurringUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecurringUiState())

    init { run(null) { repository.refreshRecurring() } }

    fun errorShown() { error.value = null }
    fun setActive(item: RecurringSpend, active: Boolean) = run(item.id) { repository.setRecurringActive(item.id, active) }
    fun stop(item: RecurringSpend, onDone: () -> Unit) = run(item.id) { repository.deleteRecurring(item.id); onDone() }

    private fun run(id: Long?, block: suspend () -> Unit) {
        if (busy.value != null) return
        busy.value = id
        viewModelScope.launch {
            try { block() } catch (e: Exception) { error.value = e.message }
            busy.value = null
        }
    }
}

@Composable
fun RecurringScreen(onBack: () -> Unit, onAdd: () -> Unit, viewModel: RecurringViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    RecurringContent(state, onBack, onAdd, viewModel::setActive, viewModel::stop)
}

@Composable
fun RecurringContent(
    state: RecurringUiState,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onSetActive: (RecurringSpend, Boolean) -> Unit,
    onStop: (RecurringSpend, () -> Unit) -> Unit,
) {
    var toStop by remember { mutableStateOf<RecurringSpend?>(null) }
    FormScreenLayout(
        spacing = 12.dp,
        bottomAction = { PrimaryButton(text = stringResource(R.string.recurring_add), onClick = onAdd) },
    ) {
        ScreenHeader(title = stringResource(R.string.recurring_title), subtitle = stringResource(R.string.recurring_subtitle), onBack = onBack)
        Spacer(Modifier.height(4.dp))
        val items = state.items
        when {
            items == null -> Text(stringResource(R.string.loading), fontSize = 14.sp, color = TextSecondary)
            items.isEmpty() -> Text(stringResource(R.string.recurring_empty), fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary)
            else -> items.forEach { r ->
                RecurringRow(r, busy = state.busyId == r.id, onSetActive = { onSetActive(r, it) }, onStop = { toStop = r })
            }
        }
    }
    toStop?.let { r ->
        val busy = state.busyId == r.id
        AlertDialog(
            onDismissRequest = { if (!busy) toStop = null },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(18.dp),
            title = { Text(stringResource(R.string.recurring_delete_title, r.spendFor), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = { Text(stringResource(R.string.recurring_delete_message), fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { onStop(r) { toStop = null } }, enabled = !busy) {
                    Text(stringResource(R.string.recurring_stop), fontWeight = FontWeight.Bold, color = if (busy) TextSecondary else DangerRed)
                }
            },
            dismissButton = { TextButton(onClick = { toStop = null }, enabled = !busy) { Text(stringResource(R.string.action_cancel), color = TextSecondary) } },
        )
    }
}

@Composable
private fun RecurringRow(r: RecurringSpend, busy: Boolean, onSetActive: (Boolean) -> Unit, onStop: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = PaddingValues(start = 18.dp, end = 6.dp, top = 14.dp, bottom = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(r.spendFor, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(r.amount.toRupees(), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
                Text(
                    if (r.active) stringResource(R.string.recurring_every_month, r.dayOfMonth) + " · " + stringResource(R.string.recurring_next, r.nextDate)
                    else stringResource(R.string.recurring_paused),
                    fontSize = 12.sp, color = TextSecondary,
                )
            }
            Switch(
                checked = r.active,
                onCheckedChange = onSetActive,
                enabled = !busy,
                colors = SwitchDefaults.colors(checkedTrackColor = BrandOrange),
                modifier = Modifier,
            )
            IconButton(onClick = onStop, enabled = !busy) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.recurring_delete_title, r.spendFor), tint = TextSecondary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@PhonePreview
@Composable
private fun RecurringPreview() = PreviewTheme {
    RecurringContent(
        RecurringUiState(listOf(
            RecurringSpend(1, "House rent", 15_000, 1, "1 Jan, 2027", true, "House Rent"),
            RecurringSpend(2, "Netflix", 649, 5, "5 Jan, 2027", false),
        )),
        {}, {}, { _, _ -> }, { _, _ -> },
    )
}
