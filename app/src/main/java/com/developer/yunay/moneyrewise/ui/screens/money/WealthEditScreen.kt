package com.developer.yunay.moneyrewise.ui.screens.money

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.data.money.MoneyData
import com.developer.yunay.moneyrewise.data.money.WealthKind
import com.developer.yunay.moneyrewise.ui.components.AppDatePickerDialog
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.LabeledTextField
import com.developer.yunay.moneyrewise.ui.components.PrimaryButton
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.components.ToggleRow
import com.developer.yunay.moneyrewise.ui.theme.BrandOrange
import com.developer.yunay.moneyrewise.ui.theme.DangerRed
import com.developer.yunay.moneyrewise.ui.theme.SurfaceWhite
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.util.parseAmount
import java.time.format.DateTimeFormatter

/** The form's fields as text, so one screen serves income sources, investments and loans. */
private data class Form(
    val name: String = "",
    val kind: String = "",
    val amount: String = "",
    val day: String = "",
    val active: Boolean = true,
    val invested: String = "",
    val monthly: String = "",
    val maturity: String = "",
    val emi: String = "",
    val rate: String = "",
    val months: String = "",
)

/** Keeps a half-filled form across rotation and process death. */
private val FormSaver = androidx.compose.runtime.saveable.Saver<Form?, ArrayList<String>>(
    save = { f -> f?.let { arrayListOf(it.name, it.kind, it.amount, it.day, it.active.toString(), it.invested, it.monthly, it.maturity, it.emi, it.rate, it.months) } ?: arrayListOf() },
    restore = { l -> if (l.size < 11) null else Form(l[0], l[1], l[2], l[3], l[4].toBoolean(), l[5], l[6], l[7], l[8], l[9], l[10]) },
)

private fun Long.field() = if (this > 0) toString() else ""

/** The saved item as a form, or a new form (a first income source starts from the plan's salary). */
private fun formFor(kind: WealthKind, id: Long, m: MoneyData): Form {
    val ddMMyyyy = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    return when (kind) {
        WealthKind.Income -> m.incomes.firstOrNull { it.id == id }?.let {
            Form(it.name, it.kind, it.amount.field(), it.dayOfMonth.toString(), it.active)
        } ?: if (m.incomes.isEmpty() && m.salary > 0) Form("", "salary", m.salary.field(), m.salaryDay.toString()) else Form(kind = "salary")
        WealthKind.Investment -> m.investments.firstOrNull { it.id == id }?.let {
            Form(it.name, it.kind, it.currentValue.field(), it.debitDay?.toString().orEmpty(), invested = it.invested.field(),
                monthly = it.monthlyAmount.field(), maturity = it.maturityDate?.format(ddMMyyyy).orEmpty())
        } ?: Form(kind = "sip")
        WealthKind.Loan -> m.loans.firstOrNull { it.id == id }?.let {
            Form(it.name, it.kind, it.outstanding.field(), it.emiDay.toString(), emi = it.emi.field(),
                rate = it.interestRate?.let { r -> if (r % 1.0 == 0.0) r.toLong().toString() else r.toString() }.orEmpty(),
                months = it.monthsLeft?.toString().orEmpty())
        } ?: Form(kind = "personal")
    }
}

private fun Form.dayOk(required: Boolean) = day.toIntOrNull()?.let { it in 1..31 } ?: !required

private fun Form.isValid(kind: WealthKind): Boolean = name.isNotBlank() && when (kind) {
    WealthKind.Income -> amount.parseAmount() > 0 && dayOk(true)
    WealthKind.Investment -> amount.isNotBlank() && dayOk(monthly.parseAmount() > 0)
    WealthKind.Loan -> amount.parseAmount() > 0 && emi.parseAmount() > 0 && dayOk(true) &&
        (rate.isBlank() || rate.toDoubleOrNull()?.let { it in 0.0..60.0 } == true)
}

private fun Form.body(kind: WealthKind): Map<String, Any> = buildMap {
    put("name", name.trim())
    put("kind", this@body.kind)
    when (kind) {
        WealthKind.Income -> {
            put("amount", amount.parseAmount()); put("day_of_month", day.toInt()); put("active", active)
        }
        WealthKind.Investment -> {
            put("current_value", amount.parseAmount())
            put("invested", invested.parseAmount().takeIf { it > 0 } ?: amount.parseAmount())
            put("monthly_amount", monthly.parseAmount())
            day.toIntOrNull()?.let { put("debit_day", it) }
            if (maturity.isNotBlank()) put("maturity_date", maturity)
        }
        WealthKind.Loan -> {
            put("outstanding", amount.parseAmount()); put("emi", emi.parseAmount()); put("emi_day", day.toInt())
            rate.toDoubleOrNull()?.let { put("interest_rate", it) }
            months.toIntOrNull()?.let { put("months_left", it) }
        }
    }
}

/** Add or edit an income source, investment or loan; [id] 0 adds. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WealthEditScreen(kind: WealthKind, id: Long, onBack: () -> Unit, viewModel: MoneyViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    var form by rememberSaveable(stateSaver = FormSaver) { mutableStateOf<Form?>(null) }
    val money = state.money
    LaunchedEffect(money != null) { if (form == null && money != null) form = formFor(kind, id, money) }
    var pickDate by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val f = form
    val editing = id > 0

    FormScreenLayout(
        spacing = 14.dp,
        bottomAction = {
            PrimaryButton(
                text = stringResource(if (state.isSaving) R.string.saving else R.string.action_save),
                enabled = f != null && f.isValid(kind) && !state.isSaving,
                onClick = { f?.let { viewModel.saveItem(kind, id, it.body(kind), onBack) } },
            )
        },
    ) {
        val title = when (kind) {
            WealthKind.Income -> if (editing) R.string.income_edit else R.string.income_add
            WealthKind.Investment -> if (editing) R.string.inv_edit else R.string.inv_add
            WealthKind.Loan -> if (editing) R.string.loan_edit else R.string.loan_add
        }
        val hint = when (kind) {
            WealthKind.Income -> R.string.income_hint
            WealthKind.Investment -> R.string.inv_hint
            WealthKind.Loan -> R.string.loan_hint
        }
        ScreenHeader(title = stringResource(title), subtitle = stringResource(hint), onBack = onBack)
        if (f == null) {
            Text(stringResource(R.string.loading), fontSize = 14.sp, color = TextSecondary)
            return@FormScreenLayout
        }
        fun set(update: Form.() -> Form) { form = f.update() }

        val kinds = when (kind) {
            WealthKind.Income -> incomeKinds
            WealthKind.Investment -> investmentKinds
            WealthKind.Loan -> loanKinds
        }
        Text(stringResource(R.string.field_type), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            kinds.forEach { (value, label) ->
                FilterChip(
                    selected = f.kind == value,
                    onClick = { set { copy(kind = value) } },
                    label = { Text(stringResource(label), fontSize = 14.sp) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrandOrange, selectedLabelColor = Color.White),
                )
            }
        }
        LabeledTextField(label = stringResource(R.string.field_name), value = f.name, onValueChange = { v -> set { copy(name = v.take(60)) } },
            placeholder = stringResource(when (kind) { WealthKind.Income -> R.string.income_name_hint; WealthKind.Investment -> R.string.inv_name_hint; WealthKind.Loan -> R.string.loan_name_hint }))
        val amountLabel = when (kind) {
            WealthKind.Income -> R.string.income_amount
            WealthKind.Investment -> R.string.inv_value
            WealthKind.Loan -> R.string.loan_outstanding
        }
        AmountField(stringResource(amountLabel), f.amount) { v -> set { copy(amount = v) } }
        when (kind) {
            WealthKind.Income -> {
                DayField(stringResource(R.string.income_day), f.day) { v -> set { copy(day = v) } }
                if (editing) ToggleRow(stringResource(R.string.income_active), f.active, { v -> set { copy(active = v) } }, hint = stringResource(R.string.income_active_hint))
            }
            WealthKind.Investment -> {
                AmountField(stringResource(R.string.inv_invested), f.invested, optional = true) { v -> set { copy(invested = v) } }
                AmountField(stringResource(R.string.inv_monthly), f.monthly, optional = true) { v -> set { copy(monthly = v) } }
                if (f.monthly.parseAmount() > 0) DayField(stringResource(R.string.inv_day), f.day) { v -> set { copy(day = v) } }
                LabeledTextField(
                    label = stringResource(R.string.inv_maturity), value = f.maturity, onValueChange = {},
                    placeholder = stringResource(R.string.field_optional), onClick = { pickDate = true },
                )
            }
            WealthKind.Loan -> {
                AmountField(stringResource(R.string.loan_emi), f.emi) { v -> set { copy(emi = v) } }
                DayField(stringResource(R.string.loan_emi_day), f.day) { v -> set { copy(day = v) } }
                LabeledTextField(label = stringResource(R.string.loan_rate), value = f.rate, keyboardType = KeyboardType.Decimal,
                    placeholder = stringResource(R.string.field_optional),
                    onValueChange = { v -> set { copy(rate = v.filter { it.isDigit() || it == '.' }.take(5)) } })
                LabeledTextField(label = stringResource(R.string.loan_months), value = f.months, keyboardType = KeyboardType.Number,
                    placeholder = stringResource(R.string.field_optional),
                    onValueChange = { v -> set { copy(months = v.filter(Char::isDigit).take(3)) } })
            }
        }
        if (editing) {
            TextButton(onClick = { confirmDelete = true }) {
                Text(stringResource(R.string.action_delete), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = DangerRed)
            }
        }
    }

    if (pickDate) {
        AppDatePickerDialog(onDismiss = { pickDate = false }, onDateSelected = { d -> form = form?.copy(maturity = d) })
    }
    if (confirmDelete && f != null) {
        AlertDialog(
            onDismissRequest = { if (!state.isSaving) confirmDelete = false },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(18.dp),
            title = { Text(stringResource(R.string.wealth_delete_title, f.name), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = { Text(stringResource(R.string.wealth_delete_message), fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteItem(kind, id) { confirmDelete = false; onBack() } }, enabled = !state.isSaving) {
                    Text(stringResource(R.string.action_delete), fontWeight = FontWeight.Bold, color = DangerRed)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel), color = TextSecondary) } },
        )
    }
}

@Composable
private fun AmountField(label: String, value: String, optional: Boolean = false, onChange: (String) -> Unit) {
    LabeledTextField(
        label = label, value = value, keyboardType = KeyboardType.Number, prefix = "₹", groupDigits = true,
        placeholder = if (optional) stringResource(R.string.field_optional) else "0",
        onValueChange = { onChange(it.filter(Char::isDigit).take(10)) },
    )
}

@Composable
private fun DayField(label: String, value: String, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LabeledTextField(
            label = label, value = value, keyboardType = KeyboardType.Number, placeholder = stringResource(R.string.day_hint),
            onValueChange = { v -> onChange(v.filter(Char::isDigit).take(2)) },
        )
        if (value.isNotBlank() && value.toIntOrNull()?.let { it in 1..31 } != true) {
            Text(stringResource(R.string.day_invalid), fontSize = 12.sp, color = DangerRed, modifier = Modifier)
        }
    }
}
