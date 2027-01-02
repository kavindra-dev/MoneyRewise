package com.developer.yunay.moneyrewise.ui.screens.addentry

import com.developer.yunay.moneyrewise.ui.components.ToggleRow
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalContext
import com.developer.yunay.moneyrewise.data.model.GoalType
import com.developer.yunay.moneyrewise.data.model.EntryType
import com.developer.yunay.moneyrewise.ui.components.DropdownField
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Image
import com.developer.yunay.moneyrewise.data.model.SpendType
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import androidx.compose.ui.text.style.TextAlign
import com.developer.yunay.moneyrewise.ui.components.FieldStyle
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.developer.yunay.moneyrewise.R
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.ui.components.AppDatePickerDialog
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.LabeledTextField
import com.developer.yunay.moneyrewise.ui.components.PrimaryButton
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary

/** Texts and styling that differ between the three "Add new …" screens. */
data class EntryFormSpec(
    @StringRes val title: Int,
    @StringRes val subtitle: Int,
    @StringRes val dateLabel: Int,
    @StringRes val nameLabel: Int,
    @StringRes val namePlaceholder: Int,
    val dateFirst: Boolean,
    val fieldStyle: FieldStyle = FieldStyle.Card,
    val spacing: Dp = 16.dp,
    val titleSize: TextUnit = 23.sp,
    /** Label of the dropdown at the top, on screens that have one. */
    @StringRes val typeLabel: Int = R.string.field_select,
    /** "Repeat every month" switch text, on screens whose state allows repeating. */
    @StringRes val repeatLabel: Int = R.string.field_repeat_spend,
    @StringRes val repeatHint: Int = R.string.field_repeat_spend_hint,
)

/** Figma "AddNewBill". */
val AddBillSpec = EntryFormSpec(
    title = R.string.add_bill_title,
    subtitle = R.string.add_bill_subtitle,
    dateLabel = R.string.field_date,
    nameLabel = R.string.field_bill_name,
    namePlaceholder = R.string.field_bill_name_placeholder,
    dateFirst = true,
    spacing = 4.dp,
    repeatLabel = R.string.bill_repeats_monthly,
    repeatHint = R.string.field_repeat_bill_hint,
)

/** Figma "AddNewSpend". */
val AddSpendSpec = EntryFormSpec(
    title = R.string.add_spend_title,
    subtitle = R.string.add_spend_subtitle,
    dateLabel = R.string.field_date,
    nameLabel = R.string.field_spend_for,
    namePlaceholder = R.string.field_spend_for_placeholder,
    dateFirst = true,
    fieldStyle = FieldStyle.CardLarge,
    spacing = 10.dp,
    titleSize = 24.sp,
    typeLabel = R.string.field_spend_type,
)

/** Figma "AddNewGoal". */
val AddGoalSpec = EntryFormSpec(
    title = R.string.add_goal_title,
    subtitle = R.string.add_goal_subtitle,
    dateLabel = R.string.field_goal_end_date,
    nameLabel = R.string.field_goal_name,
    namePlaceholder = R.string.field_goal_name_placeholder,
    dateFirst = false,
    fieldStyle = FieldStyle.CardMedium,
    spacing = 10.dp,
    titleSize = 24.sp,
    typeLabel = R.string.field_goal_type,
)

/** "Edit spending": the Add New Spending form without the type dropdown (the spend keeps its category). */
val EditSpendSpec = AddSpendSpec.copy(
    title = R.string.edit_spend_title, subtitle = R.string.edit_spend_subtitle, repeatHint = R.string.field_repeat_spend_edit_hint,
)

/** "Edit goal": the Add New Goal form, prefilled. */
val EditGoalSpec = AddGoalSpec.copy(title = R.string.edit_goal_title, subtitle = R.string.edit_goal_subtitle)

@Composable
fun EditSpendScreen(id: Long, onBack: () -> Unit, onSaved: () -> Unit) =
    EntryForm(EditSpendSpec, viewModel<EditSpendViewModel>(key = "edit_spend/$id", factory = EditSpendViewModel.factory(id)), onBack, onSaved)

@Composable
fun EditGoalScreen(id: Long, onBack: () -> Unit, onSaved: () -> Unit) =
    EntryForm(EditGoalSpec, viewModel<EditGoalViewModel>(key = "edit_goal/$id", factory = EditGoalViewModel.factory(id)), onBack, onSaved)

@Composable
fun AddBillScreen(onBack: () -> Unit, onSaved: () -> Unit, viewModel: AddBillViewModel = viewModel()) =
    EntryForm(AddBillSpec, viewModel, onBack, onSaved)

@Composable
fun AddSpendScreen(onBack: () -> Unit, onSaved: () -> Unit, viewModel: AddSpendViewModel = viewModel()) =
    EntryForm(AddSpendSpec, viewModel, onBack, onSaved)

@Composable
fun AddGoalScreen(onBack: () -> Unit, onSaved: () -> Unit, viewModel: AddGoalViewModel = viewModel()) =
    EntryForm(AddGoalSpec, viewModel, onBack, onSaved)

@Composable
private fun EntryForm(spec: EntryFormSpec, viewModel: EntryFormViewModel, onBack: () -> Unit, onSaved: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    EntryFormContent(
        spec = spec,
        state = state,
        onName = viewModel::onName,
        onType = viewModel::onType,
        onNotes = viewModel::onNotes,
        onRepeat = viewModel::onRepeat,
        onAmount = viewModel::onAmount,
        onDate = viewModel::onDate,
        onSave = { viewModel.save(onSaved) },
        onBack = onBack,
    )
}

/** What an "Add new …" screen draws for a given [state]; used by the screens and their previews. */
@Composable
fun EntryFormContent(
    spec: EntryFormSpec,
    state: EntryFormState,
    onName: (String) -> Unit,
    onAmount: (String) -> Unit,
    onDate: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    onType: (EntryType) -> Unit = {},
    onNotes: (String) -> Unit = {},
    onRepeat: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    var picker by remember { mutableStateOf(false) }
    // Closed until the user taps it
    var typeMenu by remember { mutableStateOf(false) }

    FormScreenLayout(
        spacing = spec.spacing,
        bottomPadding = 96.dp,
        bottomAction = {
            PrimaryButton(text = stringResource(R.string.action_save), enabled = state.isValid, onClick = onSave)
        }
    ) {
        ScreenHeader(title = stringResource(spec.title), subtitle = stringResource(spec.subtitle), onBack = onBack, titleSize = spec.titleSize, titleAlign = TextAlign.End, gap = 19.dp)
        // Figma: ~26 from the subtitle to the first card (an empty Spacer would add a second gap)
        if (spec.spacing < 8.dp) Spacer(Modifier.height(16.dp - spec.spacing * 2))
        // Add New Spending: choose Essentials / Spending / Others before anything else
        if (state.needsType) {
            DropdownField(
                label = stringResource(spec.typeLabel),
                selected = state.type,
                options = state.typeOptions,
                optionLabel = { context.getString(it.label) },
                onSelect = onType,
                expanded = typeMenu,
                onExpandedChange = { typeMenu = it },
                // Figma: the dropdown and Notes keep the larger 17sp card on both screens
                style = FieldStyle.CardLarge,
            )
        }
        val dateField: @Composable () -> Unit = {
            LabeledTextField(
                label = stringResource(spec.dateLabel),
                value = state.date,
                onValueChange = {},
                placeholder = stringResource(R.string.date_placeholder),
                style = spec.fieldStyle,
                onClick = { picker = true },
            )
        }
        val nameField: @Composable () -> Unit = {
            LabeledTextField(label = stringResource(spec.nameLabel), value = state.name, onValueChange = onName, placeholder = stringResource(spec.namePlaceholder), style = spec.fieldStyle)
        }
        if (spec.dateFirst) { dateField(); nameField() } else { nameField(); dateField() }
        LabeledTextField(
            label = stringResource(R.string.field_amount),
            value = state.amount,
            onValueChange = onAmount,
            placeholder = "₹ 1000",
            prefix = "₹ ",
            keyboardType = KeyboardType.Number,
            style = spec.fieldStyle,
            groupDigits = true,
        )
        if (state.canRepeat) {
            ToggleRow(stringResource(spec.repeatLabel), checked = state.repeat, onCheckedChange = onRepeat, hint = stringResource(spec.repeatHint))
        }
        // Add/Edit spending and goals: optional free-text notes (Figma "notes", 150 tall)
        if (state.hasNotes) {
            LabeledTextField(
                label = stringResource(R.string.field_notes),
                value = state.notes,
                onValueChange = onNotes,
                placeholder = stringResource(R.string.field_notes_placeholder),
                style = FieldStyle.CardLarge,
                singleLine = false,
                minHeight = 150.dp,
            )
        }
    }

    if (picker) AppDatePickerDialog(onDismiss = { picker = false }, onDateSelected = onDate)
}

@PhonePreview
@Composable
private fun AddBillPreview() = PreviewTheme {
    EntryFormContent(AddBillSpec, EntryFormState("10/01/2027", "Electricity Bill", "1000"), {}, {}, {}, {}, {})
}

@PhonePreview
@Composable
private fun AddSpendPreview() = PreviewTheme {
    EntryFormContent(AddSpendSpec, EntryFormState(typeOptions = SpendType.entries), {}, {}, {}, {}, {})
}

@PhonePreview
@Composable
private fun AddSpendFilledPreview() = PreviewTheme {
    EntryFormContent(AddSpendSpec, EntryFormState("24/12/2026", "Swiggy dinner", "1200", typeOptions = SpendType.entries, type = SpendType.Spending), {}, {}, {}, {}, {})
}

@PhonePreview
@Composable
private fun AddGoalPreview() = PreviewTheme {
    EntryFormContent(AddGoalSpec, EntryFormState("31/03/2027", "Trip to GOA", "40000", typeOptions = GoalType.entries, type = GoalType.Saving), {}, {}, {}, {}, {})
}
