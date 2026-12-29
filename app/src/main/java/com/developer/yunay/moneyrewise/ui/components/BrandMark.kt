package com.developer.yunay.moneyrewise.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.ComponentPreview
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developer.yunay.moneyrewise.ui.theme.BrandOrange

/** The orange "MR" brand circle. */
@Composable
fun BrandMark(
    modifier: Modifier = Modifier,
    text: String = "MR",
    size: Dp = 50.dp,
    fontSize: TextUnit = 20.sp,
    textColor: Color = Color.White,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(BrandOrange, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = textColor, fontSize = fontSize, fontWeight = FontWeight.Bold)
    }
}

@ComponentPreview
@Composable
private fun BrandMarkPreview() = PreviewTheme {
    Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        BrandMark()
        BrandMark(text = "M", size = 40.dp)
        BrandMark(text = "R", size = 40.dp)
    }
}
