package com.developer.yunay.moneyrewise.ui.screens.auth

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.developer.yunay.moneyrewise.ui.theme.SubtleSurface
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
    LaunchedEffect(Unit) { viewModel.suggestCountry(Countries.guess(context)) }
    SignInContent(
        state = state,
        onPhoneChange = viewModel::onPhoneChange,
        onCountryChange = viewModel::onCountryChange,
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
    onPhoneChange: (String) -> Unit,
    onCountryChange: (Country) -> Unit,
    onContinue: () -> Unit,
) {
    var showCodes by remember { mutableStateOf(false) }
    if (showCodes) {
        CountryPickerSheet(
            selected = state.country,
            onSelect = { onCountryChange(it); showCodes = false },
            onDismiss = { showCodes = false },
        )
    }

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
                val pickCd = stringResource(R.string.signin_country_code_cd)
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showCodes = true }
                        .semantics(mergeDescendants = true) { contentDescription = "$pickCd: ${state.country.name()} ${state.countryCode}" }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(state.country.flag, fontSize = 20.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(state.countryCode, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
                    Image(painterResource(R.drawable.img_chevron), contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(4.dp))
                Box(Modifier.width(1.dp).height(24.dp).background(BorderLight))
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
                        if (state.phoneNumber.isEmpty()) Text(state.country.example, style = style.copy(color = TextSecondary.copy(alpha = 0.6f)))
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
    SignInContent(SignInUiState(phoneNumber = "9876543210"), {}, {}, {})
}

/** Searchable list of every country: flag, name in the app's language and calling code. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountryPickerSheet(selected: Country, onSelect: (Country) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val locale = LocalConfiguration.current.locales[0]
    val sorted = remember(locale) { Countries.sorted(locale) }
    // The current country first, then everything else by name
    val shown = remember(query, sorted, selected) {
        val found = Countries.search(sorted, query, locale)
        if (query.isBlank()) listOf(selected) + found.filterNot { it == selected } else found
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = SurfaceWhite) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.signin_choose_country), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.height(12.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = SubtleSurface, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                val style = TextStyle(fontSize = 15.sp, color = TextPrimary)
                BasicTextField(
                    value = query,
                    onValueChange = { query = it.take(40) },
                    singleLine = true,
                    textStyle = style,
                    cursorBrush = SolidColor(PrimaryNavy),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) Text(stringResource(R.string.signin_search_country), style = style.copy(color = TextSecondary.copy(alpha = 0.6f)))
                            inner()
                        }
                    },
                )
            }
            Spacer(Modifier.height(8.dp))
            if (shown.isEmpty()) {
                Text(stringResource(R.string.signin_no_country), fontSize = 14.sp, color = TextSecondary, modifier = Modifier.padding(vertical = 24.dp))
            }
            LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(0.75f)) {
                items(shown, key = { it.iso }) { c ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (c == selected) SubtleSurface else SurfaceWhite)
                            .clickable { onSelect(c) }
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(c.flag, fontSize = 22.sp)
                        Spacer(Modifier.width(12.dp))
                        Text(c.name(locale), fontSize = 15.sp, color = TextPrimary, fontWeight = if (c == selected) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
                        Text(c.dialCode, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                    }
                }
            }
        }
    }
}
