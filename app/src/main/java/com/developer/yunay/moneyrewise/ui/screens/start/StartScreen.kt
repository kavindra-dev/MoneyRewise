package com.developer.yunay.moneyrewise.ui.screens.start

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.ui.components.BrandMark
import com.developer.yunay.moneyrewise.ui.components.ScreenBackground
import com.developer.yunay.moneyrewise.ui.theme.MoneyRewiseTheme

/** Figma "Start": the MR mark centred on the brand glow background. */
@Composable
fun StartScreen(onFinished: () -> Unit, viewModel: StartViewModel = viewModel()) {
    val ready by viewModel.readyToContinue.collectAsStateWithLifecycle()
    LaunchedEffect(ready) { if (ready) onFinished() }
    StartContent()
}

@Composable
fun StartContent() {
    ScreenBackground(brandGlow = true) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            BrandMark()
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun StartPreview() = MoneyRewiseTheme { StartContent() }
