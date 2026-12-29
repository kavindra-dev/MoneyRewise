package com.developer.yunay.moneyrewise.ui.screens.auth

import androidx.compose.ui.res.stringResource
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.developer.yunay.moneyrewise.util.OtpNotifier

import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.Image
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.developer.yunay.moneyrewise.R
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.ui.components.BrandMark
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.PrimaryButton
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.SurfaceWhite
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary

/** Figma "03 Mobile Sign In". */
@Composable
fun SignInScreen(onContinue: () -> Unit, viewModel: SignInViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // The code arrives as an app notification, so ask for that permission first (once).
    // Either answer continues: without it the OTP screen shows the code itself.
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.submit(onContinue)
    }
    ErrorToast(state.error, viewModel::errorShown)
    SignInContent(
        state = state,
        countryCodes = viewModel.countryCodes,
        onPhoneChange = viewModel::onPhoneChange,
        onCountryCodeChange = viewModel::onCountryCodeChange,
        onContinue = {
            if (!state.isValid || state.isBusy) return@SignInContent
            if (OtpNotifier.canNotify(context)) viewModel.submit(onContinue)
            else askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        },
    )
}

/** What the Sign In screen draws for a given [state]; used by the screen and its previews. */
@Composable
fun SignInContent(
    state: SignInUiState,
    countryCodes: List<String>,
    onPhoneChange: (String) -> Unit,
    onCountryCodeChange: (String) -> Unit,
    onContinue: () -> Unit,
) {
    var showCodes by remember { mutableStateOf(false) }

    FormScreenLayout(
        bottomAction = {
            PrimaryButton(text = stringResource(R.string.action_continue), enabled = state.isValid && !state.isBusy, onClick = onContinue)
        }
    ) {
        BrandMark()
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.signin_title), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(stringResource(R.string.signin_subtitle), fontSize = 15.sp, color = TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(48.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth().height(58.dp)
        ) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    Row(Modifier.clickable { showCodes = true }, verticalAlignment = Alignment.CenterVertically) {
                        Text(state.countryCode, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
                        Image(painterResource(R.drawable.img_chevron), contentDescription = stringResource(R.string.signin_country_code_cd), modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(expanded = showCodes, onDismissRequest = { showCodes = false }) {
                        countryCodes.forEach { code ->
                            DropdownMenuItem(text = { Text(code) }, onClick = {
                                onCountryCodeChange(code); showCodes = false
                            })
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                val style = TextStyle(fontSize = 16.sp, color = TextPrimary)
                BasicTextField(
                    value = state.phoneNumber,
                    onValueChange = onPhoneChange,
                    singleLine = true,
                    textStyle = style,
                    cursorBrush = SolidColor(PrimaryNavy),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (state.phoneNumber.isEmpty()) Text(stringResource(R.string.signin_phone_placeholder), style = style.copy(color = TextSecondary.copy(alpha = 0.6f)))
                        inner()
                    }
                )
            }
        }
    }
}

@PhonePreview
@Composable
private fun SignInPreview() = PreviewTheme {
    SignInContent(SignInUiState(phoneNumber = "9876543210"), listOf("+91"), {}, {}, {})
}
