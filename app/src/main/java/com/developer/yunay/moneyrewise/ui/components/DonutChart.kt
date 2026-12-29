package com.developer.yunay.moneyrewise.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import com.developer.yunay.moneyrewise.ui.preview.PreviewTheme
import com.developer.yunay.moneyrewise.ui.preview.ComponentPreview
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.developer.yunay.moneyrewise.ui.theme.BorderLight

data class DonutSlice(val value: Float, val color: Color)

/**
 * Animated pie chart used for the dashboard allocation summary (Figma "allocation-chart").
 * A light grey disc is always drawn underneath, so the chart is visible even when every value is 0.
 */
@Composable
fun DonutChart(
    slices: List<DonutSlice>,
    modifier: Modifier = Modifier,
    size: Dp = 150.dp,
    trackColor: Color = BorderLight,
) {
    val progress = remember { Animatable(0f) }
    // Replay the sweep whenever the numbers change (e.g. when Home's data arrives from the API).
    LaunchedEffect(slices) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(900))
    }
    val total = slices.sumOf { it.value.toDouble() }.toFloat().takeIf { it > 0f } ?: 1f
    Canvas(modifier.size(size)) {
        drawCircle(color = trackColor)
        var start = -90f
        slices.filter { it.value > 0f }.forEach { slice ->
            val sweep = 360f * (slice.value / total) * progress.value
            drawArc(color = slice.color, startAngle = start, sweepAngle = sweep, useCenter = true)
            start += sweep
        }
    }
}

@ComponentPreview
@Composable
private fun DonutChartPreview() = PreviewTheme {
    Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        DonutChart(
            slices = listOf(
                DonutSlice(14_550f, Color(0xFF8B5CF6)),
                DonutSlice(5_000f, Color(0xFFF3C744)),
                DonutSlice(3_000f, Color(0xFFC40707)),
                DonutSlice(24_000f, Color(0xFF85E3EC)),
            )
        )
        // No spending yet: only the grey disc.
        DonutChart(slices = emptyList())
    }
}
