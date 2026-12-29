package com.developer.yunay.moneyrewise.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developer.yunay.moneyrewise.ui.preview.ComponentPreview
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.theme.BrandOrange
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary

/** A card with a title, an optional hint and a switch; the whole card toggles it. */
@Composable
fun ToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, hint: String? = null) {
    AppCard(modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
        Row(
            Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                if (hint != null) Text(hint, fontSize = 12.sp, lineHeight = 16.sp, color = TextSecondary)
            }
            Spacer(Modifier.width(12.dp))
            // The row handles the click, so the switch itself only shows the state.
            Switch(checked = checked, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = BrandOrange))
        }
    }
}

@ComponentPreview
@Composable
private fun ToggleRowPreview() = PreviewTheme {
    ToggleRow("Repeat every month", checked = true, onCheckedChange = {}, hint = "We’ll add this spend on the same day every month.")
}
