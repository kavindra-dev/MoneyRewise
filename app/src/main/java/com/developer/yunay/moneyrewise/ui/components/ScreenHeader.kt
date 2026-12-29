package com.developer.yunay.moneyrewise.ui.components

import androidx.compose.foundation.layout.padding
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.ComponentPreview
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary

/**
 * Title row (optional back button + Bold title) and a grey Regular 15 subtitle.
 * The design aligns titles differently per screen, so alignment and colour are parameters.
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    titleSize: TextUnit = 24.sp,
    titleColor: Color = TextPrimary,
    titleAlign: TextAlign = TextAlign.Start,
    subtitleAlign: TextAlign = TextAlign.Start,
    gap: Dp = 20.dp,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (onBack != null) BackButton(onClick = onBack)
            Text(
                text = title,
                fontSize = titleSize,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                textAlign = titleAlign,
                modifier = Modifier.weight(1f),
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                fontSize = 15.sp,
                lineHeight = 18.sp,
                color = TextSecondary,
                textAlign = subtitleAlign,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Centered title + subtitle used on the tab screens (Goals, Simulator, Profile) and onboarding. */
@Composable
fun CenteredHeader(title: String, subtitle: String, modifier: Modifier = Modifier, subtitleAlign: TextAlign = TextAlign.Start) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(subtitle, fontSize = 15.sp, lineHeight = 18.sp, color = TextSecondary, textAlign = subtitleAlign, modifier = Modifier.fillMaxWidth())
    }
}

@ComponentPreview
@Composable
private fun ScreenHeaderPreview() = PreviewTheme {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(32.dp)) {
        ScreenHeader(title = "Upcoming Bills", subtitle = "Money you need to keep aside before your next salary.", onBack = {})
        ScreenHeader(title = "Add New Goal", subtitle = "This will help you to start saving for your next upcoming goals", onBack = {}, titleAlign = TextAlign.End)
        ScreenHeader(title = "I buy this?", subtitle = "We'll check the purchase against your real commitments.", onBack = {}, titleAlign = TextAlign.End, subtitleAlign = TextAlign.End)
        CenteredHeader("Your goals", "Small, consistent contributions make big goals easier.")
    }
}
