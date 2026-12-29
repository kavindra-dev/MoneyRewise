package com.developer.yunay.moneyrewise.ui.components

import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.ComponentPreview
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.SurfaceWhite
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary

/** Tab icons are the Figma icon images: a navy one for the selected tab, a grey one otherwise. */
enum class BottomTab(@StringRes val label: Int, @DrawableRes val iconOn: Int, @DrawableRes val iconOff: Int) {
    Home(R.string.tab_home, R.drawable.ic_nav_home_filled, R.drawable.img_nav_home_off),
    Spending(R.string.tab_spending, R.drawable.ic_nav_spending_filled, R.drawable.img_nav_spending_off),
    Goals(R.string.tab_goals, R.drawable.ic_nav_goals_filled, R.drawable.img_nav_goals_off),
    Simulator(R.string.tab_simulator, R.drawable.ic_nav_simulator_filled, R.drawable.img_nav_simulator_off),
    Profile(R.string.tab_profile, R.drawable.ic_nav_profile_filled, R.drawable.img_nav_profile_off),
}

/** Figma "bottom-nav": white bar, 70dp, 32dp icon over an 11sp Bold label; selected label is navy. */
@Composable
fun BottomNavBar(selected: BottomTab, onSelect: (BottomTab) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceWhite)
            .navigationBarsPadding()
            .height(70.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BottomTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val label = stringResource(tab.label)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { if (!isSelected) onSelect(tab) },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Image(
                    painterResource(if (isSelected) tab.iconOn else tab.iconOff),
                    contentDescription = null, // the label below says it
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) PrimaryNavy else TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@ComponentPreview
@Composable
private fun BottomNavBarPreview() = PreviewTheme {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BottomNavBar(selected = BottomTab.Home, onSelect = {})
        BottomNavBar(selected = BottomTab.Goals, onSelect = {})
    }
}
