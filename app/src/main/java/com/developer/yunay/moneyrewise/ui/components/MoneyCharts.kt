package com.developer.yunay.moneyrewise.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developer.yunay.moneyrewise.ui.theme.BorderLight
import com.developer.yunay.moneyrewise.ui.theme.BrandOrange
import com.developer.yunay.moneyrewise.ui.theme.DangerRed
import com.developer.yunay.moneyrewise.ui.theme.PrimaryNavy
import com.developer.yunay.moneyrewise.ui.theme.SuccessGreen
import com.developer.yunay.moneyrewise.ui.theme.TextPrimary
import com.developer.yunay.moneyrewise.ui.theme.TextSecondary
import com.developer.yunay.moneyrewise.ui.theme.WarningAmber
import com.developer.yunay.moneyrewise.util.toRupees
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Sweeps from 0 to 1 once, and again when [key] changes. */
@Composable
private fun rememberSweep(key: Any?, millis: Int = 900): Float {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(key) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(millis))
    }
    return progress.value
}

/** A ring of coloured segments with something in the middle (the money circle). */
@Composable
fun RingChart(
    slices: List<DonutSlice>,
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    stroke: Dp = 18.dp,
    description: String = "",
    center: @Composable () -> Unit = {},
) {
    val sweep = rememberSweep(slices)
    val total = slices.sumOf { it.value.toDouble() }.toFloat().takeIf { it > 0f } ?: 1f
    Box(modifier.size(size).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = stroke.toPx()
            val arcSize = Size(this.size.width - w, this.size.height - w)
            val topLeft = Offset(w / 2, w / 2)
            drawArc(BorderLight, 0f, 360f, false, topLeft, arcSize, style = Stroke(w))
            var start = -90f
            slices.filter { it.value > 0f }.forEach { s ->
                val angle = 360f * (s.value / total) * sweep
                // A hairline gap between segments
                drawArc(s.color, start, (angle - 1.2f).coerceAtLeast(0.5f), false, topLeft, arcSize, style = Stroke(w, cap = StrokeCap.Butt))
                start += angle
            }
        }
        center()
    }
}

/** One coloured dot, label and amount, for chart legends. */
@Composable
fun LegendRow(label: String, amount: String, color: Color, modifier: Modifier = Modifier, bold: Boolean = false) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).background(color, RoundedCornerShape(3.dp)))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 13.sp, color = TextSecondary, modifier = Modifier.weight(1f), maxLines = 1)
        Text(amount, fontSize = 13.sp, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Bold, color = TextPrimary)
    }
}

/** One point of the cash forecast line. */
data class ChartPoint(val date: LocalDate, val value: Long, val marked: Boolean = false)

/**
 * The cash forecast: a line of the balance each day with a soft fill, the cushion as a dashed line,
 * red below zero, the lowest day marked, and a finger drag that reads out any day.
 */
@Composable
fun ForecastChart(
    points: List<ChartPoint>,
    cushion: Long,
    modifier: Modifier = Modifier,
    height: Dp = 190.dp,
    cushionLabel: String = "",
    description: String = "",
    selected: Int? = null,
    onSelect: (Int?) -> Unit = {},
) {
    if (points.size < 2) return
    val sweep = rememberSweep(points)
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 11.sp, color = TextSecondary)
    val fmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()) }
    val values = points.map { it.value }
    val top = maxOf(values.max(), cushion, 0L)
    val bottom = minOf(values.min(), 0L)
    val lowest = values.indexOf(values.min())

    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = description }
            .pointerInput(points) {
                detectTapGestures { o -> onSelect(((o.x / size.width) * (points.size - 1)).roundToInt().coerceIn(0, points.size - 1)) }
            }
            .pointerInput(points) {
                detectDragGestures(onDragEnd = {}) { change, _ ->
                    onSelect(((change.position.x / size.width) * (points.size - 1)).roundToInt().coerceIn(0, points.size - 1))
                }
            },
    ) {
        val padTop = 14.dp.toPx()
        val padBottom = 22.dp.toPx()
        val chartH = size.height - padTop - padBottom
        val span = (top - bottom).coerceAtLeast(1L).toFloat()
        fun y(v: Long) = padTop + chartH * (1f - (v - bottom) / span)
        fun x(i: Int) = size.width * i / (points.size - 1)

        // Zero line when the balance goes below 0
        if (bottom < 0) drawLine(DangerRed.copy(alpha = 0.35f), Offset(0f, y(0)), Offset(size.width, y(0)), 1.dp.toPx())
        // Cushion
        if (cushion > 0) {
            val cy = y(cushion)
            drawLine(WarningAmber, Offset(0f, cy), Offset(size.width, cy), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            if (cushionLabel.isNotEmpty()) {
                val t = measurer.measure(cushionLabel, labelStyle.copy(color = WarningAmber, fontWeight = FontWeight.SemiBold))
                drawText(t, topLeft = Offset(size.width - t.size.width, (cy - t.size.height - 2.dp.toPx()).coerceAtLeast(0f)))
            }
        }

        // Only draw up to the sweep, so the line grows from the left
        val shown = ((points.size - 1) * sweep).toInt().coerceAtLeast(1)
        val line = Path()
        val fill = Path()
        for (i in 0..shown) {
            val px = x(i); val py = y(points[i].value)
            if (i == 0) { line.moveTo(px, py); fill.moveTo(px, size.height - padBottom); fill.lineTo(px, py) }
            else { line.lineTo(px, py); fill.lineTo(px, py) }
        }
        fill.lineTo(x(shown), size.height - padBottom)
        fill.close()
        drawPath(fill, Brush.verticalGradient(listOf(PrimaryNavy.copy(alpha = 0.20f), PrimaryNavy.copy(alpha = 0.02f)), startY = padTop, endY = size.height - padBottom))
        drawPath(line, PrimaryNavy, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Income days
        points.forEachIndexed { i, p ->
            if (p.marked && i <= shown) drawCircle(SuccessGreen, 4.dp.toPx(), Offset(x(i), y(p.value)))
        }
        // Lowest day
        if (lowest <= shown) {
            val c = if (values[lowest] < cushion) DangerRed else PrimaryNavy
            drawCircle(Color.White, 6.dp.toPx(), Offset(x(lowest), y(values[lowest])))
            drawCircle(c, 4.5.dp.toPx(), Offset(x(lowest), y(values[lowest])))
        }

        // Dates under the chart: first, middle, last
        listOf(0, (points.size - 1) / 2, points.size - 1).distinct().forEach { i ->
            val t = measurer.measure(points[i].date.format(fmt), labelStyle)
            val tx = (x(i) - t.size.width / 2f).coerceIn(0f, size.width - t.size.width)
            drawText(t, topLeft = Offset(tx, size.height - t.size.height))
        }

        // The day under the finger
        selected?.coerceIn(0, points.size - 1)?.let { i ->
            val px = x(i); val py = y(points[i].value)
            drawLine(TextSecondary.copy(alpha = 0.5f), Offset(px, padTop), Offset(px, size.height - padBottom), 1.dp.toPx())
            drawCircle(PrimaryNavy, 5.dp.toPx(), Offset(px, py))
            val text = "${points[i].date.format(fmt)} · ${points[i].value.toRupees()}"
            val t = measurer.measure(text, TextStyle(fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold))
            val bw = t.size.width + 16.dp.toPx(); val bh = t.size.height + 8.dp.toPx()
            val bx = (px - bw / 2).coerceIn(0f, size.width - bw)
            val by = (py - bh - 10.dp.toPx()).coerceAtLeast(0f)
            drawRoundRect(TextPrimary, Offset(bx, by), Size(bw, bh), CornerRadius(8.dp.toPx()))
            drawText(t, topLeft = Offset(bx + 8.dp.toPx(), by + 4.dp.toPx()))
        }
    }
}

/**
 * A goal's path: where saving [pace] a month gets to (solid), what staying on time needs (dashed),
 * and the target as a line across. [months] is how far to draw.
 */
@Composable
fun GoalProjectionChart(
    saved: Long,
    target: Long,
    pace: Long,
    needed: Long,
    months: Int,
    startDate: LocalDate,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp,
    targetLabel: String = "",
    description: String = "",
) {
    if (target <= 0 || months <= 0) return
    val sweep = rememberSweep(listOf(saved, pace, needed, months))
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 11.sp, color = TextSecondary)
    val fmt = remember { DateTimeFormatter.ofPattern("MMM yy", Locale.getDefault()) }
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = description }) {
        val padTop = 16.dp.toPx(); val padBottom = 20.dp.toPx()
        val h = size.height - padTop - padBottom
        val maxV = target * 1.08f
        fun y(v: Float) = padTop + h * (1f - (v / maxV).coerceIn(0f, 1f))
        fun x(m: Float) = size.width * m / months

        // Target line
        val ty = y(target.toFloat())
        drawLine(SuccessGreen, Offset(0f, ty), Offset(size.width, ty), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
        if (targetLabel.isNotEmpty()) {
            val t = measurer.measure(targetLabel, labelStyle.copy(color = SuccessGreen, fontWeight = FontWeight.SemiBold))
            drawText(t, topLeft = Offset(0f, (ty - t.size.height - 2.dp.toPx()).coerceAtLeast(0f)))
        }
        fun drawPathOf(rate: Long, color: Color, dashed: Boolean) {
            if (rate <= 0) return
            val p = Path()
            val end = months * sweep
            p.moveTo(x(0f), y(saved.toFloat()))
            val steps = 24
            for (s in 1..steps) {
                val m = end * s / steps
                p.lineTo(x(m), y(minOf(target.toFloat(), saved + rate * m)))
            }
            drawPath(p, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(12f, 8f)) else null))
        }
        drawPathOf(needed, TextSecondary, dashed = true)
        drawPathOf(pace, BrandOrange, dashed = false)
        drawCircle(BrandOrange, 4.5.dp.toPx(), Offset(x(0f), y(saved.toFloat())))

        listOf(0, months).forEach { m ->
            val t = measurer.measure(startDate.plusMonths(m.toLong()).format(fmt), labelStyle)
            val tx = (x(m.toFloat()) - t.size.width / 2f).coerceIn(0f, size.width - t.size.width)
            drawText(t, topLeft = Offset(tx, size.height - t.size.height))
        }
    }
}

/** A horizontal bar split into coloured parts, e.g. what makes up net worth. */
@Composable
fun StackedBar(parts: List<DonutSlice>, modifier: Modifier = Modifier, height: Dp = 14.dp) {
    val sweep = rememberSweep(parts, 700)
    val total = parts.sumOf { it.value.toDouble() }.toFloat().takeIf { it > 0f } ?: 1f
    Canvas(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(height / 2))) {
        drawRect(BorderLight)
        var x = 0f
        parts.filter { it.value > 0 }.forEach { p ->
            val w = size.width * (p.value / total) * sweep
            drawRect(p.color, Offset(x, 0f), Size(w, size.height))
            x += w
        }
    }
}

/** A half-circle gauge for the money score (0–100). */
@Composable
fun ScoreDial(score: Int, modifier: Modifier = Modifier, size: Dp = 180.dp, label: String = "") {
    val sweep = rememberSweep(score, 1100)
    val measurer = rememberTextMeasurer()
    val color = scoreColor(score)
    Canvas(modifier.width(size).height(size * 0.62f).semantics { contentDescription = "$label $score/100" }) {
        val w = 16.dp.toPx()
        val arc = Size(this.size.width - w, this.size.width - w)
        val tl = Offset(w / 2, w / 2)
        drawArc(BorderLight, 180f, 180f, false, tl, arc, style = Stroke(w, cap = StrokeCap.Round))
        drawArc(color, 180f, 180f * score / 100f * sweep, false, tl, arc, style = Stroke(w, cap = StrokeCap.Round))
        val t = measurer.measure("${(score * sweep).roundToInt()}", TextStyle(fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary))
        drawText(t, topLeft = Offset((this.size.width - t.size.width) / 2, this.size.height - t.size.height - 4.dp.toPx()))
    }
}

fun scoreColor(score: Int): Color = when {
    score >= 75 -> SuccessGreen
    score >= 50 -> WarningAmber
    else -> DangerRed
}

/** A thin 0–100 bar for one part of the score. */
@Composable
fun ScoreBar(score: Int, modifier: Modifier = Modifier) {
    val sweep = rememberSweep(score, 700)
    Box(modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(BorderLight)) {
        Box(Modifier.fillMaxWidth((score / 100f * sweep).coerceIn(0f, 1f)).height(8.dp).clip(CircleShape).background(scoreColor(score)))
    }
}

/** "+₹65,000" / "−₹15,000" */
fun Long.signedRupees(): String = (if (this >= 0) "+" else "−") + abs(this).toRupees()

/** Helper for small key–value rows in explanation lists. */
@Composable
fun AmountRow(label: String, amount: String, modifier: Modifier = Modifier, color: Color = TextPrimary, bold: Boolean = false) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Text(label, fontSize = 14.sp, lineHeight = 19.sp, color = if (bold) TextPrimary else TextSecondary, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
        Text(amount, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = color)
    }
}
