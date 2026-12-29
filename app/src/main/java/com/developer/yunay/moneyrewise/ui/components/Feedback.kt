package com.developer.yunay.moneyrewise.ui.components

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext

/**
 * Shows an API / connection error as a toast once, then tells the ViewModel it was shown.
 * Used by every screen that talks to the API, so failures are never silent.
 */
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
