package com.developer.yunay.moneyrewise.ui.components

import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import androidx.compose.material3.Surface
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.ComponentPreview
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Material date picker dialog returning the date as "DD/MM/YYYY". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit,
    pattern: String = "dd/MM/yyyy",
) {
    val state = rememberDatePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { millis ->
                    val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    onDateSelected(date.format(DateTimeFormatter.ofPattern(pattern)))
                }
                onDismiss()
            }) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    ) {
        DatePicker(state = state)
    }
}

/** The dialog itself does not render in a static preview, so this shows the calendar it contains. */
@OptIn(ExperimentalMaterial3Api::class)
@ComponentPreview
@Composable
private fun DatePickerPreview() = PreviewTheme {
    Surface { DatePicker(state = rememberDatePickerState()) }
}
