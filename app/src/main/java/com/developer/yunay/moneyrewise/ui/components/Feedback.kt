package com.developer.yunay.moneyrewise.ui.components

import com.developer.yunay.moneyrewise.util.UiText
import com.developer.yunay.moneyrewise.util.asString
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext

/**
 * Shows an API / connection error as a toast once, then tells the ViewModel it was shown.
 * Used by every screen that talks to the API, so failures are never silent.
 */
/** Same as the String version, for a message a ViewModel keeps as [UiText]. */
@Composable
fun MessageToast(message: UiText?, onShown: () -> Unit) {
    ErrorToast(message?.asString(), onShown)
}

@Composable
fun ErrorToast(message: String?, onShown: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(message) {
        if (message != null) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            onShown()
        }
    }
}
