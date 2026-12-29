package com.developer.yunay.moneyrewise.ui.screens.onboarding

import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import com.developer.yunay.moneyrewise.ui.components.BackButton
import com.developer.yunay.moneyrewise.ui.components.FieldStyle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.developer.yunay.moneyrewise.R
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

/**
 * Figma "05 Personal Details". Also reused from Profile ▸ Personal information
 * ([isEditing] = true shows a back button and a "Save" action).
 */
@Composable
fun PersonalDetailsScreen(
    onContinue: () -> Unit,
    onBack: (() -> Unit)? = null,
    isEditing: Boolean = false,
    viewModel: PersonalDetailsViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    PersonalDetailsContent(
        state = state,
        isEditing = isEditing,
        genders = viewModel.genders,
        onFirstName = viewModel::onFirstName,
        onLastName = viewModel::onLastName,
        onGender = viewModel::onGender,
        onDateOfBirth = viewModel::onDateOfBirth,
        onSave = { viewModel.save(onContinue) },
        onBack = onBack,
    )
}

/** What the Personal Details screen draws for a given [state]; used by the screen and its previews. */
@Composable
fun PersonalDetailsContent(
    state: PersonalDetailsUiState,
    isEditing: Boolean,
    genders: List<String>,
    onFirstName: (String) -> Unit,
    onLastName: (String) -> Unit,
    onGender: (String) -> Unit,
    onDateOfBirth: (String) -> Unit,
    onSave: () -> Unit,
    onBack: (() -> Unit)?,
) {
    var genderMenu by remember { mutableStateOf(false) }
    var datePicker by remember { mutableStateOf(false) }

    FormScreenLayout(
        bottomAction = {
            PrimaryButton(
                text = stringResource(if (isEditing) R.string.action_save else R.string.action_continue),
                enabled = state.isValid && !state.isBusy,
                onClick = onSave
            )
        }
    ) {
        if (onBack != null) BackButton(onClick = onBack)
        Text(stringResource(R.string.personal_title), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(stringResource(R.string.personal_subtitle), fontSize = 15.sp, color = TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        LabeledTextField(label = stringResource(R.string.field_first_name), value = state.firstName, onValueChange = onFirstName, placeholder = stringResource(R.string.field_first_name_placeholder), style = FieldStyle.Compact)
        LabeledTextField(label = stringResource(R.string.field_last_name), value = state.lastName, onValueChange = onLastName, placeholder = stringResource(R.string.field_last_name_placeholder), style = FieldStyle.Compact)
        Box {
            LabeledTextField(
                label = stringResource(R.string.field_gender),
                value = genderLabel(state.gender),
                onValueChange = {},
                placeholder = stringResource(R.string.field_select),
                style = FieldStyle.Compact,
                onClick = { genderMenu = true },
                trailing = { Image(painterResource(R.drawable.img_chevron), contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            DropdownMenu(expanded = genderMenu, onDismissRequest = { genderMenu = false }) {
                genders.forEach { g ->
                    DropdownMenuItem(text = { Text(genderLabel(g)) }, onClick = { onGender(g); genderMenu = false })
                }
            }
        }
        LabeledTextField(
            label = stringResource(R.string.field_date_of_birth),
            value = state.dateOfBirth,
            onValueChange = {},
            placeholder = stringResource(R.string.date_of_birth_placeholder),
            style = FieldStyle.Compact,
            onClick = { datePicker = true },
        )
    }

    if (datePicker) {
        AppDatePickerDialog(
            onDismiss = { datePicker = false },
            onDateSelected = onDateOfBirth,
            pattern = "dd / MM / yyyy"
        )
    }
}

/** "Prefer not to say" (as sent to the API) in the user's language. */
@Composable
private fun genderLabel(value: String): String = when (value.lowercase()) {
    "male" -> stringResource(R.string.gender_male)
    "female" -> stringResource(R.string.gender_female)
    "other" -> stringResource(R.string.gender_other)
    "prefer not to say" -> stringResource(R.string.gender_prefer_not)
    else -> value
}

private val previewGenders = listOf("Male", "Female", "Other", "Prefer not to say")

@PhonePreview
@Composable
private fun PersonalDetailsEmptyPreview() = PreviewTheme {
    PersonalDetailsContent(PersonalDetailsUiState(), false, previewGenders, {}, {}, {}, {}, {}, null)
}

@PhonePreview
@Composable
private fun PersonalDetailsEditPreview() = PreviewTheme {
    PersonalDetailsContent(PersonalDetailsUiState("Rahul", "Sharma", "Male", "12/08/1996"), true, previewGenders, {}, {}, {}, {}, {}, {})
}
