package com.developer.yunay.moneyrewise.ui.screens.onboarding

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
                text = if (isEditing) "Save" else "Continue",
                enabled = state.isValid && !state.isBusy,
                onClick = onSave
            )
        }
    ) {
        if (onBack != null) BackButton(onClick = onBack)
        Text("Tell us a little\nabout you", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text("This helps us personalize your\nfinancial guidance.", fontSize = 15.sp, color = TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        LabeledTextField(label = "First name", value = state.firstName, onValueChange = onFirstName, placeholder = "Rahul", style = FieldStyle.Compact)
        LabeledTextField(label = "Last name", value = state.lastName, onValueChange = onLastName, placeholder = "Sharma", style = FieldStyle.Compact)
        Box {
            LabeledTextField(
                label = "Gender",
                value = state.gender,
                onValueChange = {},
                placeholder = "Select",
                style = FieldStyle.Compact,
                onClick = { genderMenu = true },
                trailing = { Image(painterResource(R.drawable.img_chevron), contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            DropdownMenu(expanded = genderMenu, onDismissRequest = { genderMenu = false }) {
                genders.forEach { g ->
                    DropdownMenuItem(text = { Text(g) }, onClick = { onGender(g); genderMenu = false })
                }
            }
        }
        LabeledTextField(
            label = "Date of birth",
            value = state.dateOfBirth,
            onValueChange = {},
            placeholder = "DD / MM / YYYY",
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
