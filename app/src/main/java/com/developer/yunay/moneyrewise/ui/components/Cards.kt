package com.developer.yunay.moneyrewise.ui.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.ComponentPreview
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import com.developer.yunay.moneyrewise.ui.theme.ShadowTint
import com.developer.yunay.moneyrewise.ui.theme.SurfaceWhite
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary

/** White card with 1dp #E2E8F0 border and the design's soft shadow. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    containerColor: Color = SurfaceWhite,
    borderColor: Color = BorderLight,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .shadow(8.dp, shape, ambientColor = ShadowTint, spotColor = ShadowTint)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

/** Single-line navigation row with a trailing "›" (Profile: 14sp, radius 18; What-if list: 16sp, radius 16). */
@Composable
fun ChevronRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 14.sp,
    cornerRadius: Dp = 18.dp,
    height: Dp = 50.dp,
) {
    AppCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = cornerRadius,
        contentPadding = PaddingValues(start = 18.dp, end = 16.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = height),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(text = "›", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
        }
    }
}

@ComponentPreview
@Composable
private fun CardsPreview() = PreviewTheme {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AppCard(Modifier.fillMaxWidth()) {
            Text("Bills before next salary", fontSize = 14.sp, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            Text("₹27,899", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
        ChevronRow("Personal information", onClick = {})
        ChevronRow("No income for certain months", onClick = {}, fontSize = 16.sp, cornerRadius = 16.dp, height = 52.dp)
    }
}
