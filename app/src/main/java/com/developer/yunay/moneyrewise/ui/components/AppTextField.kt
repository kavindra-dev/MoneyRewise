package com.developer.yunay.moneyrewise.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.tooling.preview.Preview
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.ComponentPreview
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developer.yunay.moneyrewise.ui.theme.AccentOrange
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import com.developer.yunay.moneyrewise.ui.theme.HintGray
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.ShadowTint
import com.developer.yunay.moneyrewise.ui.theme.SurfaceWhite
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary

/** Visual styles of the stacked label/value fields in the design. */
enum class FieldStyle(
    val radius: Dp,
    val labelSize: TextUnit,
    val valueSize: TextUnit,
    val gap: Dp,
    val minHeight: Dp,
    val shadow: Boolean,
    val verticalPadding: Dp,
    /** Placeholder (hint) colour. */
    val placeholderColor: Color,
) {
    /** 05 Personal Details: radius 16, label 11, no shadow, 58 tall. */
    Compact(16.dp, 11.sp, 15.sp, 4.dp, 58.dp, false, 10.dp, TextSecondary.copy(alpha = 0.6f)),
    /** Add bill / Add goal / Can I buy: radius 18, label 13, value 14 Bold, 70 tall, soft shadow. */
    Card(18.dp, 13.sp, 14.sp, 4.dp, 70.dp, true, 10.dp, TextPrimary.copy(alpha = 0.55f)),
    /** Figma 2:428 Add New Goal (name / date / amount): 72 tall, padding 16, label 13 / value 15 Bold, hints #A7A2A2. */
    CardMedium(18.dp, 13.sp, 15.sp, 6.dp, 72.dp, true, 16.dp, HintGray),
    /** Figma 2:412 Add New Spending: 75 tall, padding 16, label 13 / value 17 Bold, hints #A7A2A2. */
    CardLarge(18.dp, 13.sp, 17.sp, 6.dp, 75.dp, true, 16.dp, HintGray),
}

/**
 * White bordered field with a grey label above a Bold value. When [onClick] is set the field is
 * read-only and acts as a picker (date, gender).
 */
@Composable
fun LabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    prefix: String? = null,
    style: FieldStyle = FieldStyle.Card,
    valueColor: Color = TextPrimary,
    groupDigits: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    /** Multi-line field (Notes): wraps text and grows from [minHeight] instead of the style's height. */
    singleLine: Boolean = true,
    minHeight: Dp = style.minHeight,
) {
    val shape = RoundedCornerShape(style.radius)
    Surface(
        shape = shape,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier
            .fillMaxWidth()
            .then(if (style.shadow) Modifier.shadow(8.dp, shape, ambientColor = ShadowTint, spotColor = ShadowTint) else Modifier)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                ) else Modifier
            )
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = minHeight)
                .padding(horizontal = 16.dp, vertical = style.verticalPadding),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(style.gap)) {
                // Line heights as Inter's "auto" in Figma (≈1.21 × size): 13 → 16, 17 → 21
                Text(text = label, fontSize = style.labelSize, lineHeight = style.labelSize * 1.21f, color = TextSecondary)
                val textStyle = TextStyle(fontSize = style.valueSize, lineHeight = style.valueSize * 1.21f, fontWeight = FontWeight.Bold, color = valueColor)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (prefix != null && value.isNotEmpty()) Text(prefix, style = textStyle)
                    FieldInput(
                        value = value,
                        onValueChange = onValueChange,
                        placeholder = placeholder,
                        keyboardType = keyboardType,
                        readOnly = onClick != null,
                        textStyle = textStyle,
                        placeholderColor = style.placeholderColor,
                        singleLine = singleLine,
                        transformation = if (groupDigits) IndianDigitsTransformation else VisualTransformation.None,
                    )
                }
            }
            trailing?.invoke()
        }
    }
}

/**
 * Label on the left, orange Bold amount on the right (financial setup fields, Income loss "Months").
 * [prefix] defaults to "₹"; pass null for plain numbers.
 */
@Composable
fun InlineAmountField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    prefix: String? = "₹",
    placeholder: String = "0",
    minHeight: Dp = 50.dp,
    shadow: Boolean = true,
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier
            .fillMaxWidth()
            .then(if (shadow) Modifier.shadow(8.dp, shape, ambientColor = ShadowTint, spotColor = ShadowTint) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = minHeight)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 13.sp, color = TextSecondary, modifier = Modifier.weight(1f))
            val textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AccentOrange, textAlign = TextAlign.End)
            Row(Modifier.weight(0.8f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                // Empty: "₹" takes the hint colour so "₹0" reads as one hint
                if (prefix != null) Text(prefix, style = if (value.isEmpty()) textStyle.copy(color = TextSecondary.copy(alpha = 0.6f)) else textStyle)
                FieldInput(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = placeholder,
                    keyboardType = KeyboardType.Number,
                    readOnly = readOnly,
                    textStyle = textStyle,
                    transformation = if (prefix == "₹") IndianDigitsTransformation else VisualTransformation.None,
                    fillWidth = false,
                )
            }
        }
    }
}

@Composable
private fun FieldInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    readOnly: Boolean,
    placeholderColor: Color = TextSecondary.copy(alpha = 0.6f),
    singleLine: Boolean = true,
    textStyle: TextStyle,
    transformation: VisualTransformation = VisualTransformation.None,
    fillWidth: Boolean = true,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        readOnly = readOnly,
        enabled = !readOnly,
        singleLine = singleLine,
        textStyle = textStyle,
        cursorBrush = SolidColor(PrimaryNavy),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = transformation,
        modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
        decorationBox = { inner ->
            // The hint sits exactly where typed text goes: same box, same alignment
            val end = textStyle.textAlign == TextAlign.End
            Box(
                modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
                contentAlignment = if (end) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        style = textStyle.copy(color = placeholderColor),
                        maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                        modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
                    )
                }
                inner()
            }
        }
    )
}

/** Shows "6500000" as "65,00,000" (Indian grouping) while the field keeps plain digits. */
object IndianDigitsTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        if (digits.isEmpty() || !digits.all(Char::isDigit)) return TransformedText(text, OffsetMapping.Identity)
        val out = groupIndian(digits)
        // Map each original offset to its position after commas are inserted.
        val toOut = IntArray(digits.length + 1)
        var o = 0
        var d = 0
        for (i in out.indices) {
            if (out[i] != ',') { toOut[d] = i; d++ }
            o = i + 1
        }
        toOut[digits.length] = o
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = toOut[offset.coerceIn(0, digits.length)]
            override fun transformedToOriginal(offset: Int) = out.take(offset.coerceIn(0, out.length)).count { it != ',' }
        }
        return TransformedText(AnnotatedString(out), mapping)
    }

    fun groupIndian(digits: String): String {
        if (digits.length <= 3) return digits
        val last3 = digits.takeLast(3)
        val rest = digits.dropLast(3)
        return rest.reversed().chunked(2).joinToString(",").reversed() + "," + last3
    }
}

@ComponentPreview
@Composable
private fun LabeledTextFieldPreview() = PreviewTheme {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LabeledTextField(label = "First name", value = "Rahul", onValueChange = {}, style = FieldStyle.Compact)
        LabeledTextField(label = "Gender", value = "", onValueChange = {}, placeholder = "Select", style = FieldStyle.Compact, onClick = {})
        LabeledTextField(label = "Bill Name", value = "Electricity Bill", onValueChange = {}, style = FieldStyle.Card)
        LabeledTextField(label = "Amount", value = "125000", onValueChange = {}, prefix = "₹ ", style = FieldStyle.CardLarge, groupDigits = true)
        LabeledTextField(label = "Item Name", value = "Headphones", onValueChange = {}, valueColor = AccentOrange)
    }
}

@ComponentPreview
@Composable
private fun InlineAmountFieldPreview() = PreviewTheme {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        InlineAmountField(label = "Monthly salary", value = "65000", onValueChange = {})
        InlineAmountField(label = "Existing debt", value = "185000", onValueChange = {})
        InlineAmountField(label = "Months", value = "3", onValueChange = {}, prefix = null, minHeight = 60.dp)
    }
}
