package com.developer.yunay.moneyrewise.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.SurfaceWhite
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.util.AppLanguage

/** Lists every language in its own script; choosing one switches the app straight away. */
@Composable
fun LanguageDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val current = remember { AppLanguage.current(context) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        title = { Text(stringResource(R.string.language_title), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                AppLanguage.options.forEach { option ->
                    val selected = option == current
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(selected = selected, role = Role.RadioButton) {
                                onDismiss()
                                if (!selected) AppLanguage.set(context, option)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = PrimaryNavy))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            option.tag?.let { option.nativeName } ?: stringResource(R.string.language_device),
                            fontSize = 16.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = TextPrimary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = TextSecondary) }
        },
    )
}

/** Small pill showing the current language ("🌐 English"); opens [LanguageDialog]. */
@Composable
fun LanguageButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    val label = stringResource(R.string.language_change_cd)
    Surface(
        shape = RoundedCornerShape(50),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier.clickable(role = Role.Button, onClickLabel = label) { open = true },
    ) {
        Text(
            "🌐  " + AppLanguage.shown(context).nativeName,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryNavy,
            modifier = Modifier.padding(PaddingValues(horizontal = 14.dp, vertical = 8.dp)),
        )
    }
    if (open) LanguageDialog(onDismiss = { open = false })
}
