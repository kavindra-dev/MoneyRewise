package com.developer.yunay.moneyrewise.ui.screens.addentry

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
    val title: String,
    val subtitle: String,
    val dateLabel: String,
    val nameLabel: String,
    val namePlaceholder: String,
    val dateFirst: Boolean,
    val fieldStyle: FieldStyle = FieldStyle.Card,
    val spacing: Dp = 16.dp,
    val titleSize: TextUnit = 23.sp,
    /** Label of the dropdown at the top, on screens that have one. */
    val typeLabel: String = "",
)

/** Figma "AddNewBill". */
val AddBillSpec = EntryFormSpec(
    title = "Add New Upcoming Bill",
    subtitle = "Money you need to keep aside before your next salary.",
    dateLabel = "Select Date",
    nameLabel = "Bill Name",
    namePlaceholder = "Electricity Bill",
    dateFirst = true,
    spacing = 4.dp,
)

/** Figma "AddNewSpend". */
val AddSpendSpec = EntryFormSpec(
    title = "Add New Spending",
    subtitle = "Money you need to keep aside before your next salary.",
    dateLabel = "Select Date",
    nameLabel = "Spend for",
    namePlaceholder = "Electricity Bill",
    dateFirst = true,
    fieldStyle = FieldStyle.CardLarge,
    spacing = 10.dp,
    titleSize = 24.sp,
    typeLabel = "Select Spending Type",
)

/** Figma "AddNewGoal". */
val AddGoalSpec = EntryFormSpec(
    title = "Add New Goal",
    subtitle = "This will help you to start saving for your next upcoming goals",
    dateLabel = "End Date of Goal",
    nameLabel = "Goal Name",
    namePlaceholder = "Trip to GOA",
    dateFirst = false,
    fieldStyle = FieldStyle.CardMedium,
    spacing = 10.dp,
    titleSize = 24.sp,
    typeLabel = "Select your Goal",
)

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
) {
    var picker by remember { mutableStateOf(false) }
    // Closed until the user taps it
    var typeMenu by remember { mutableStateOf(false) }

    FormScreenLayout(
        spacing = spec.spacing,
        bottomPadding = 96.dp,
        bottomAction = {
            PrimaryButton(text = "Save", enabled = state.isValid, onClick = onSave)
        }
    ) {
        ScreenHeader(title = spec.title, subtitle = spec.subtitle, onBack = onBack, titleSize = spec.titleSize, titleAlign = TextAlign.End, gap = 19.dp)
        // Figma: ~26 from the subtitle to the first card (an empty Spacer would add a second gap)
        if (spec.spacing < 8.dp) Spacer(Modifier.height(16.dp - spec.spacing * 2))
        // Add New Spending: choose Essentials / Spending / Others before anything else
        if (state.needsType) {
            DropdownField(
                label = spec.typeLabel,
                selected = state.type,
                options = state.typeOptions,
                optionLabel = { it.label },
                onSelect = onType,
                expanded = typeMenu,
                onExpandedChange = { typeMenu = it },
                // Figma: the dropdown and Notes keep the larger 17sp card on both screens
                style = FieldStyle.CardLarge,
            )
        }
        val dateField: @Composable () -> Unit = {
            LabeledTextField(
                label = spec.dateLabel,
                value = state.date,
                onValueChange = {},
                placeholder = "DD/MM/YYYY",
                style = spec.fieldStyle,
                onClick = { picker = true },
            )
        }
        val nameField: @Composable () -> Unit = {
            LabeledTextField(label = spec.nameLabel, value = state.name, onValueChange = onName, placeholder = spec.namePlaceholder, style = spec.fieldStyle)
        }
        if (spec.dateFirst) { dateField(); nameField() } else { nameField(); dateField() }
        LabeledTextField(
            label = "Amount",
            value = state.amount,
            onValueChange = onAmount,
            placeholder = "₹ 1000",
            prefix = "₹ ",
            keyboardType = KeyboardType.Number,
            style = spec.fieldStyle,
            groupDigits = true,
        )
        // Add New Spending and Add New Goal: optional free-text notes (Figma "notes", 150 tall)
        if (state.needsType) {
            LabeledTextField(
                label = "Notes",
                value = state.notes,
                onValueChange = onNotes,
                placeholder = "Add your detail expense notes here.",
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
