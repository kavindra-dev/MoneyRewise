package com.developer.yunay.moneyrewise.ui.screens.auth

import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.padding
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developer.yunay.moneyrewise.ui.components.ErrorToast
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.data.model.NextStep
import com.developer.yunay.moneyrewise.ui.components.BackButton
import com.developer.yunay.moneyrewise.ui.components.BrandMark
import com.developer.yunay.moneyrewise.ui.components.FormScreenLayout
import com.developer.yunay.moneyrewise.ui.components.PrimaryButton
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.SurfaceWhite
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary

/** Figma "04 OTP". */
@Composable
fun OtpScreen(onBack: () -> Unit, onVerified: (NextStep) -> Unit, viewModel: OtpViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ErrorToast(state.error, viewModel::errorShown)
    OtpContent(
        state = state,
        onCodeChange = viewModel::onCodeChange,
        onVerify = { viewModel.verify(onVerified) },
        onResend = viewModel::resend,
        onChangeNumber = onBack,
    )
}

/** What the OTP screen draws for a given [state]; used by the screen and its previews. */
@Composable
fun OtpContent(
    state: OtpUiState,
    onCodeChange: (String) -> Unit,
    onVerify: () -> Unit,
    onResend: () -> Unit,
    onChangeNumber: () -> Unit = {},
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    FormScreenLayout(
        bottomAction = {
            PrimaryButton(text = stringResource(R.string.action_verify), enabled = state.isComplete && !state.isBusy, onClick = onVerify)
        }
    ) {
        // 04 OTP: brand mark top-left (Back is the system back gesture / button).
        BrandMark()
        Spacer(Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.otp_title), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(stringResource(R.string.otp_sent_to, state.phone), fontSize = 15.sp, color = TextSecondary)
        }
        Spacer(Modifier.height(80.dp))
        // One hidden text field drives the six visible digit boxes.
        BasicTextField(
            value = state.code,
            onValueChange = onCodeChange,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.focusRequester(focus),
            decorationBox = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(OtpViewModel.CODE_LENGTH) { index ->
                        val digit = state.code.getOrNull(index)?.toString() ?: ""
                        val active = index == state.code.length
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(if (active) 2.dp else 1.dp, if (active) PrimaryNavy else BorderLight),
                            modifier = Modifier.weight(1f).height(58.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(digit, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
                            }
                        }
                    }
                }
            }
        )
        Text(
            text = if (state.canResend) stringResource(R.string.otp_resend) else stringResource(R.string.otp_resend_in, state.secondsLeft),
            fontSize = 14.sp,
            fontWeight = if (state.canResend) FontWeight.Bold else FontWeight.Normal,
            color = if (state.canResend) PrimaryNavy else TextSecondary,
            modifier = Modifier.clickable(enabled = state.canResend) { onResend() }
        )
        ChangeNumberLink(onChangeNumber)
        // Normally the code comes as a notification. If notifications are off, show it here instead.
        state.codeHint?.let { code ->
            Text(
                stringResource(R.string.otp_code_hint, code),
                fontSize = 13.sp,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun ChangeNumberLink(onClick: () -> Unit) {
    Text(
        stringResource(R.string.otp_change_number),
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = PrimaryNavy,
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick).padding(vertical = 6.dp),
    )
}

@PhonePreview
@Composable
private fun OtpPreview() = PreviewTheme {
    OtpContent(OtpUiState(phone = "+91 98765 43210", code = "1234", secondsLeft = 24), {}, {}, {})
}
