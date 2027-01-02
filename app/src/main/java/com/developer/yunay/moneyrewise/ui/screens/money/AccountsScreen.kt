package com.developer.yunay.moneyrewise.ui.screens.money

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.money.MoneyAccount
import com.developer.yunay.moneyrewise.ui.components.AmountRow
import com.developer.yunay.moneyrewise.ui.components.AppCard
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.LabeledTextField
import com.developer.yunay.moneyrewise.ui.components.PrimaryButton
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.theme.BrandOrange
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.util.parseAmount
import com.developer.yunay.moneyrewise.util.toRupees

private data class Draft(val id: Long, val name: String, val kind: String, val balance: String)

private val RowsSaver = Saver<List<Draft>?, ArrayList<String>>(
    save = { rows -> rows?.flatMapTo(arrayListOf()) { listOf(it.id.toString(), it.name, it.kind, it.balance) } ?: arrayListOf() },
    restore = { l -> if (l.isEmpty()) null else l.chunked(4).map { Draft(it[0].toLong(), it[1], it[2], it[3]) } },
)

/** "Update balances": what each bank account, cash and wallet holds right now. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountsScreen(onBack: () -> Unit, viewModel: MoneyViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    var rows by rememberSaveable(stateSaver = RowsSaver) { mutableStateOf<List<Draft>?>(null) }
    val money = state.money
    val bankName = stringResource(R.string.account_bank)
    LaunchedEffect(money != null) {
        if (rows == null && money != null) {
            rows = money.accounts.map { Draft(it.id, it.name, it.kind, it.balance.toString()) }.ifEmpty {
                // First time: one bank account holding today's worked-out cash
                listOf(Draft(0, bankName, "bank", (state.overview?.cashNow ?: money.openingBalance).coerceAtLeast(0).toString()))
            }
        }
    }
    val list = rows
    val valid = list != null && list.isNotEmpty() && list.all { it.name.isNotBlank() && it.balance.isNotBlank() }

    FormScreenLayout(
        spacing = 14.dp,
        bottomAction = {
            PrimaryButton(
                text = stringResource(if (state.isSaving) R.string.saving else R.string.action_save),
                enabled = valid && !state.isSaving,
                onClick = {
                    list?.let { l -> viewModel.saveAccounts(l.map { MoneyAccount(it.id, it.name.trim(), it.kind, it.balance.parseAmount()) }, onBack) }
                },
            )
        },
    ) {
        ScreenHeader(title = stringResource(R.string.accounts_title), subtitle = stringResource(R.string.accounts_subtitle), onBack = onBack)
        if (list == null) {
            Text(stringResource(R.string.loading), fontSize = 14.sp, color = TextSecondary)
            return@FormScreenLayout
        }
        list.forEachIndexed { i, r ->
            fun update(n: Draft) { rows = list.toMutableList().also { it[i] = n } }
            AppCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        accountKinds.forEach { (value, label) ->
                            FilterChip(
                                selected = r.kind == value, onClick = { update(r.copy(kind = value)) },
                                label = { Text(stringResource(label), fontSize = 13.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrandOrange, selectedLabelColor = Color.White),
                            )
                        }
                    }
                    if (list.size > 1) {
                        IconButton(onClick = { rows = list.toMutableList().also { it.removeAt(i) } }) {
                            Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.accounts_remove, r.name), tint = TextSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                LabeledTextField(label = stringResource(R.string.field_name), value = r.name, onValueChange = { update(r.copy(name = it.take(60))) })
                Spacer(Modifier.height(10.dp))
                LabeledTextField(
                    label = stringResource(R.string.accounts_balance), value = r.balance, keyboardType = KeyboardType.Number, prefix = "₹", groupDigits = true,
                    placeholder = "0", onValueChange = { v -> update(r.copy(balance = v.filter(Char::isDigit).take(10))) },
                )
            }
        }
        if (list.size < 20) {
            TextButton(onClick = { rows = list + Draft(0, "", "cash", "") }) {
                Text(stringResource(R.string.accounts_add), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
            }
        }
        AmountRow(stringResource(R.string.accounts_total), list.sumOf { it.balance.parseAmount() }.toRupees(), bold = true, color = TextPrimary)
    }
}
