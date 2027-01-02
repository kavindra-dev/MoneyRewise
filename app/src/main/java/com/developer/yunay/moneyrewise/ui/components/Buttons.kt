package com.developer.yunay.moneyrewise.ui.components

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.ComponentPreview
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import com.developer.yunay.moneyrewise.ui.theme.NavyShadow
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.ShadowTint
import com.developer.yunay.moneyrewise.ui.theme.SurfaceWhite
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary

private val ButtonShape = RoundedCornerShape(18.dp)

/** Navy primary CTA: radius 18, height 56, white Bold 20 label (16 on Welcome / simulator screens). */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showArrow: Boolean = false,
    fontSize: TextUnit = 20.sp,
    height: Dp = 56.dp,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = PrimaryNavy,
            contentColor = Color.White,
            disabledContainerColor = PrimaryNavy.copy(alpha = 0.4f),
            disabledContentColor = Color.White,
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = ButtonShape,
                ambientColor = NavyShadow,
                spotColor = NavyShadow
            )
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = text, color = Color.White, fontSize = fontSize, fontWeight = FontWeight.Bold)
            if (showArrow) Text(text = "→", color = Color.White, fontSize = fontSize, fontWeight = FontWeight.Bold)
        }
    }
}

/** Plain text action, e.g. "I’ll create mine" (grey Bold 20). */
@Composable
fun SecondaryTextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier) {
        Text(text = text, color = TextSecondary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

/** The three back buttons used in the design. */
/**
 * The one back button used on every screen: a plain navy arrow, no background. The arrow is
 * 24dp; the 40dp round tap area (with ripple) keeps it easy to hit.
 */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Image(
            painterResource(R.drawable.img_back_arrow),
            contentDescription = stringResource(R.string.action_back),
            colorFilter = ColorFilter.tint(PrimaryNavy),
            modifier = Modifier.size(24.dp).graphicsLayer { if (rtl) scaleX = -1f },
        )
    }
}

/** 75dp navy round "+" button (Spending, Goals, Upcoming Bills). */
@Composable
fun AddFab(onClick: () -> Unit, modifier: Modifier = Modifier, contentDescription: String = stringResource(R.string.action_add)) {
    // A suspended account is view-only, so there is nothing to add
    val suspended by com.developer.yunay.moneyrewise.data.remote.ApiClient.suspended.collectAsState()
    if (suspended) return
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = PrimaryNavy,
        contentColor = Color.White,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
        // Figma "add-fab": navy circle 75dp with a 48dp Plus Math icon
        modifier = modifier.size(75.dp)
    ) {
        Image(painterResource(R.drawable.img_plus), contentDescription = contentDescription, modifier = Modifier.size(48.dp))
    }
}

@ComponentPreview
@Composable
private fun ButtonsPreview() = PreviewTheme {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PrimaryButton(text = "Continue", onClick = {})
        PrimaryButton(text = "Continue", onClick = {}, enabled = false)
        PrimaryButton(text = "Let’s Start", onClick = {}, showArrow = true, fontSize = 16.sp, height = 51.dp, modifier = Modifier.width(220.dp))
        SecondaryTextButton(text = "I’ll create mine", onClick = {})
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onClick = {})
            AddFab(onClick = {})
        }
    }
}
