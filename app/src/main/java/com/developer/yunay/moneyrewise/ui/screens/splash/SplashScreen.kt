package com.developer.yunay.moneyrewise.ui.screens.splash

import androidx.compose.ui.res.stringResource
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.yunay.moneyrewise.ui.components.BrandMark
import com.developer.yunay.moneyrewise.ui.components.ScreenBackground
import com.developer.yunay.moneyrewise.ui.theme.MoneyRewiseTheme
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * Figma "01 Splash". Picks up exactly where the Start screen left off (a single 50dp "MR" mark)
 * and animates it into the full lockup:
 *  1. the MR mark shrinks to 40dp and splits into an "M" and an "R" mark,
 *  2. "oney" and "ewise" expand out of each mark,
 *  3. the tagline fades / slides in.
 */
@Composable
fun SplashScreen(onFinished: (LaunchTarget) -> Unit, viewModel: SplashViewModel = viewModel()) {
    val target by viewModel.target.collectAsStateWithLifecycle()
    LaunchedEffect(target) { target?.let(onFinished) }

    val split = remember { Animatable(0f) }
    val expand = remember { Animatable(0f) }
    val tagline = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        split.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        launch { expand.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
        kotlinx.coroutines.delay(350)
        tagline.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        viewModel.onAnimationFinished()
    }

    SplashContent(split = split.value, expand = expand.value, tagline = tagline.value)
}

/**
 * @param split 0 = single "MR" mark (Start state), 1 = separate "M" and "R" marks.
 * @param expand 0 = word suffixes hidden, 1 = "Money Rewise" fully written out.
 * @param tagline 0 = hidden, 1 = visible.
 */
@Composable
fun SplashContent(split: Float, expand: Float, tagline: Float) {
    ScreenBackground(brandGlow = true) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.Center) {
                    // Expanded lockup: [M]oney  [R]ewise
                    val markSize = lerp(50.dp, 40.dp, split)
                    // While not yet split, both marks sit on top of each other in the centre.
                    val overlap = (markSize / 2) * (1f - split)
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.graphicsLayer { alpha = if (split > 0f) 1f else 0f }
                    ) {
                        Lockup(letter = "M", suffix = "oney", markSize = markSize, expand = expand, shift = overlap, letterAlpha = split)
                        Spacer(Modifier.width(12.dp * expand))
                        Lockup(letter = "R", suffix = "ewise", markSize = markSize, expand = expand, shift = -overlap, letterAlpha = split)
                    }
                    // Start-state "MR" mark that fades out as the marks split apart.
                    if (split < 1f) {
                        BrandMark(
                            size = markSize,
                            modifier = Modifier.graphicsLayer { alpha = 1f - split }
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    text = stringResource(R.string.splash_tagline),
                    color = PrimaryNavy,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .graphicsLayer {
                            alpha = tagline
                            translationY = (1f - tagline) * 16.dp.toPx()
                        }
                )
            }
        }
    }
}

@Composable
private fun Lockup(letter: String, suffix: String, markSize: Dp, expand: Float, shift: Dp, letterAlpha: Float) {
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.graphicsLayer { translationX = shift.toPx() }
    ) {
        BrandMark(
            text = letter,
            size = markSize,
            textColor = androidx.compose.ui.graphics.Color.White.copy(alpha = letterAlpha),
        )
        // The suffix is measured at full width and revealed by animating the width it occupies.
        Text(
            text = suffix,
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .padding(start = 2.dp * expand)
                .clipToBounds()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Int.MAX_VALUE))
                    val width = (placeable.width * expand).toInt()
                    layout(width, placeable.height) { placeable.place(0, 0) }
                }
                .graphicsLayer { alpha = expand }
        )
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun SplashPreview() = MoneyRewiseTheme { SplashContent(1f, 1f, 1f) }
