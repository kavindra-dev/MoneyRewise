package com.developer.yunay.moneyrewise.ui.components

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.developer.yunay.moneyrewise.R
import com.developer.yunay.moneyrewise.ui.preview.ComponentPreview
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import com.developer.yunay.moneyrewise.ui.theme.ShadowTint
import com.developer.yunay.moneyrewise.ui.theme.SurfaceWhite
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary

/**
 * A card field that opens in place, as in Figma "Select Spending Type · Expanded" (34:46):
 * the card grows downward over the fields below it, the chevron flips, and under a 1dp divider
 * each option is a 48dp row in 15sp regular text.
 */
@Composable
fun <T> DropdownField(
    label: String,
    selected: T?,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.field_select),
    style: FieldStyle = FieldStyle.CardLarge,
) {
    val density = LocalDensity.current
    var width by remember { mutableStateOf(0.dp) }
    val value = selected?.let(optionLabel).orEmpty()

    Box(modifier.onSizeChanged { width = with(density) { it.width.toDp() } }) {
        // Closed: the ordinary card field
        LabeledTextField(
            label = label,
            value = value,
            onValueChange = {},
            placeholder = placeholder,
            style = style,
            onClick = { onExpandedChange(true) },
            trailing = { Chevron(up = false) },
        )
        if (expanded && width > 0.dp) {
            // Open: drawn exactly on top of the closed card, so the header stays in place
            Popup(
                onDismissRequest = { onExpandedChange(false) },
                properties = PopupProperties(focusable = true),
            ) {
                val shape = RoundedCornerShape(style.radius)
                Surface(
                    shape = shape,
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier
                        .width(width)
                        .shadow(8.dp, shape, ambientColor = ShadowTint, spotColor = ShadowTint),
                ) {
                    Column {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = style.minHeight - 1.dp)
                                .clickable { onExpandedChange(false) }
                                .padding(horizontal = 16.dp, vertical = style.verticalPadding),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(style.gap)) {
                                Text(label, fontSize = style.labelSize, lineHeight = style.labelSize * 1.21f, color = TextSecondary)
                                Text(
                                    value.ifEmpty { placeholder },
                                    fontSize = style.valueSize,
                                    lineHeight = style.valueSize * 1.21f,
                                    fontWeight = FontWeight.Bold,
                                    color = if (value.isEmpty()) style.placeholderColor else TextPrimary,
                                )
                            }
                            Chevron(up = true)
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(BorderLight))
                        options.forEach { option ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .height(OptionHeight)
                                    .clickable { onSelect(option); onExpandedChange(false) }
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(optionLabel(option), fontSize = 15.sp, lineHeight = 18.sp, color = TextPrimary)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}

private val OptionHeight: Dp = 48.dp

@Composable
private fun Chevron(up: Boolean) {
    Image(
        painterResource(R.drawable.img_chevron),
        contentDescription = stringResource(if (up) R.string.action_close else R.string.action_open),
        modifier = Modifier.size(20.dp).rotate(if (up) 180f else 0f),
    )
}

@ComponentPreview
@Composable
private fun DropdownFieldPreview() = PreviewTheme {
    Column(Modifier.padding(28.dp)) {
        DropdownField(
            label = "Select Spending Type",
            selected = null,
            options = listOf("Essentials", "Expense", "Other"),
            optionLabel = { it },
            onSelect = {},
            expanded = false,
            onExpandedChange = {},
        )
    }
}
