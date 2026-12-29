package com.developer.yunay.moneyrewise.ui.screens.onboarding

import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.util.asString
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.navigation.SetupMode
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.InlineAmountField
import com.developer.yunay.moneyrewise.ui.components.PrimaryButton
import com.developer.yunay.moneyrewise.ui.components.ScreenHeader
import com.developer.yunay.moneyrewise.ui.theme.WarningAmber

/**
 * Figma "07 Recommended Setup" (both states) and "07-01 Edit Flow".
 */
@Composable
fun FinancialSetupScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: FinancialSetupViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    FinancialSetupContent(
        state = state,
        onValueChange = viewModel::onValueChange,
        onPrimaryAction = { viewModel.onPrimaryAction(onSaved) },
        onBack = onBack,
    )
}

/** What the setup screen draws for a given [state]; used by the screen and its previews. */
@Composable
fun FinancialSetupContent(
    state: FinancialSetupUiState,
    onValueChange: (SetupField, String) -> Unit,
    onPrimaryAction: () -> Unit,
    onBack: () -> Unit,
) {
    FormScreenLayout(
        spacing = 16.dp,
        bottomAction = {
            PrimaryButton(
                text = stringResource(state.primaryLabel),
                enabled = state.canSubmit,
                onClick = onPrimaryAction
            )
        }
    ) {
        ScreenHeader(
            title = stringResource(R.string.setup_title),
            subtitle = stringResource(R.string.setup_subtitle),
            onBack = onBack,
            titleAlign = TextAlign.End,
            subtitleAlign = TextAlign.Center,
            gap = 32.dp,
        )
        Spacer(Modifier.height(8.dp))
        SetupField.entries.forEach { field ->
            AnimatedVisibility(
                visible = field in state.visibleFields,
                enter = fadeIn() + expandVertically(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    InlineAmountField(
                        label = stringResource(field.label),
                        value = state.values[field].orEmpty(),
                        onValueChange = { onValueChange(field, it) },
                    )
                }
            }
        }
        state.allocationHint?.let { Text(it.asString(), fontSize = 13.sp, color = WarningAmber) }
    }
}

private val previewValues = mapOf(
    SetupField.MonthlySalary to "65000",
    SetupField.CurrentBalance to "32450",
    SetupField.SaveGrowTarget to "26000",
    SetupField.EssentialTarget to "19500",
    SetupField.BufferTarget to "19500",
    SetupField.ExistingSavings to "75000",
    SetupField.ExistingDebt to "185000",
)

@PhonePreview
@Composable
private fun SetupFirstStepPreview() = PreviewTheme {
    FinancialSetupContent(FinancialSetupUiState(SetupMode.RECOMMENDED, previewValues.filterKeys { it == SetupField.MonthlySalary || it == SetupField.CurrentBalance }), { _, _ -> }, {}, {})
}

@PhonePreview
@Composable
private fun SetupTargetsPreview() = PreviewTheme {
    FinancialSetupContent(FinancialSetupUiState(SetupMode.RECOMMENDED, previewValues, targetsRevealed = true), { _, _ -> }, {}, {})
}

@PhonePreview
@Composable
private fun SetupEditPreview() = PreviewTheme {
    FinancialSetupContent(FinancialSetupUiState(SetupMode.EDIT, previewValues + mapOf(SetupField.ExistingSavings to "0", SetupField.ExistingDebt to "0")), { _, _ -> }, {}, {})
}
