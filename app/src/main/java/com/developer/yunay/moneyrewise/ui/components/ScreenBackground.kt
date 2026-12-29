package com.developer.yunay.moneyrewise.ui.components

import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.PhonePreview
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.ui.theme.AppBackground
import com.developer.yunay.moneyrewise.ui.theme.BrandOrange

/**
 * Base screen surface (#F4F7FB). With [brandGlow] it adds the 8% brand accent wash and the three
 * soft glow circles used on the Start and Splash screens.
 */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    brandGlow: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        if (brandGlow) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(BrandOrange.copy(alpha = 0.08f))
            )
            Image(
                painter = painterResource(R.drawable.bg_glow_large),
                contentDescription = null,
                modifier = Modifier.offset((-72).dp, (-72).dp).size(220.dp)
            )
            Image(
                painter = painterResource(R.drawable.bg_glow_medium),
                contentDescription = null,
                modifier = Modifier.offset(248.dp, (-40).dp).size(180.dp)
            )
            Image(
                painter = painterResource(R.drawable.bg_glow_small),
                contentDescription = null,
                modifier = Modifier.offset((-40).dp, 560.dp).size(160.dp)
            )
        }
        content()
    }
}

@PhonePreview
@Composable
private fun ScreenBackgroundPreview() = PreviewTheme { ScreenBackground {} }

@PhonePreview
@Composable
private fun ScreenBackgroundGlowPreview() = PreviewTheme { ScreenBackground(brandGlow = true) {} }
