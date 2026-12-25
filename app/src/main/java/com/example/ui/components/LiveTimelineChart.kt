package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AlertEvent
import com.example.data.SamplePoint
import com.example.data.ZoneType
import com.example.data.formatDbOneDecimal
import com.example.data.formatTimeShort
import com.example.data.getZoneMeta
import com.example.ui.theme.AvgSkyBlue
import com.example.ui.theme.ConsoleBackground
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextBody
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextSubtle
import com.example.ui.theme.ZoneHighRed
import com.example.ui.theme.ZoneIdealGreen
import com.example.ui.theme.ZoneLowAmber
import kotlin.math.roundToInt

private const val CHART_MIN_DB = 30f
private const val CHART_MAX_DB = 105f

@Composable
fun LiveTimelineChart(
    samples: List<SamplePoint>,
    alerts: List<AlertEvent>,
    lowThresholdDb: Int,
    highThresholdDb: Int,
    avgWindowSec: Int,
    title: String,
    compact: Boolean = false,
    emptyMessage: String = stringResource(R.string.meter_chart_empty),
    modifier: Modifier = Modifier
) {
    var hoverIdx by remember(samples.size) { mutableStateOf<Int?>(null) }
    val activeHover = hoverIdx?.takeIf { it in samples.indices }?.let { samples[it] }
    val density = LocalDensity.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_timeline_chart"),
        shape = RoundedCornerShape(18.dp),
        color = ConsoleSurface,
        border = BorderStroke(1.dp, ConsoleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                        color = TextBody
                    )
                    Text(
                        text = "(${samples.size})",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }

                if (activeHover != null) {
                    val hoverMeta = getZoneMeta(activeHover.zone)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = formatTimeShort(activeHover.timestamp),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = TextSecondary
                        )
                        Text("·", color = TextSubtle, fontSize = 10.sp)
                        Text(
                            text = formatDbOneDecimal(activeHover.db),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                        Text("/", color = TextSubtle, fontSize = 10.sp)
                        Text(
                            text = "${formatDbOneDecimal(activeHover.avgDb)} dB",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = AvgSkyBlue
                        )
                        Text(
                            text = hoverMeta.shortLabel,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = hoverMeta.textColor
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .height(2.dp)
                                    .background(TextMuted)
                            )
                            Text(
                                text = stringResource(R.string.meter_legend_inst),
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .height(2.5.dp)
                                    .background(AvgSkyBlue)
                            )
                            Text(
                                text = stringResource(R.string.meter_legend_avg, avgWindowSec),
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            if (samples.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (compact) Modifier.weight(1f, fill = true) else Modifier.height(190.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(ConsoleBackground.copy(alpha = 0.45f))
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = emptyMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val padLeftPx = with(density) { 28.dp.toPx() }
                val padTopPx = with(density) { 8.dp.toPx() }
                val padBottomPx = with(density) { 18.dp.toPx() }
                val padRightPx = with(density) { 6.dp.toPx() }
                val labelTextSize = with(density) { 9.5.sp.toPx() }

                val labelPaint = remember(labelTextSize) {
                    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.parseColor("#64748B")
                        textSize = labelTextSize
                        typeface = android.graphics.Typeface.MONOSPACE
                    }
                }

                val yTicks = if (compact) listOf(40, 60, 80, 100) else listOf(40, 55, 70, 85, 100)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (compact) Modifier.weight(1f, fill = true) else Modifier.height(210.dp))
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(samples) {
                                detectTapGestures { offset ->
                                    if (samples.size < 2) return@detectTapGestures
                                    val plotW = (size.width - padLeftPx - padRightPx).coerceAtLeast(1f)
                                    val ratio = ((offset.x - padLeftPx) / plotW).coerceIn(0f, 1f)
                                    hoverIdx = (ratio * (samples.size - 1)).roundToInt()
                                }
                            }
                            .pointerInput(samples) {
                                detectHorizontalDragGestures(
                                    onDragEnd = { hoverIdx = null },
                                    onDragCancel = { hoverIdx = null },
                                    onHorizontalDrag = { change, _ ->
                                        if (samples.size < 2) return@detectHorizontalDragGestures
                                        change.consume()
                                        val plotW = (size.width - padLeftPx - padRightPx).coerceAtLeast(1f)
                                        val ratio = ((change.position.x - padLeftPx) / plotW).coerceIn(0f, 1f)
                                        hoverIdx = (ratio * (samples.size - 1)).roundToInt()
                                    }
                                )
                            }
                    ) {
                        val plotW = (size.width - padLeftPx - padRightPx).coerceAtLeast(1f)
                        val plotH = (size.height - padTopPx - padBottomPx).coerceAtLeast(1f)

                        fun yForDb(db: Double): Float {
                            val clamped = db.toFloat().coerceIn(CHART_MIN_DB, CHART_MAX_DB)
                            val frac = (clamped - CHART_MIN_DB) / (CHART_MAX_DB - CHART_MIN_DB)
                            return padTopPx + (1f - frac) * plotH
                        }

                        fun xForIndex(i: Int): Float {
                            if (samples.size <= 1) return padLeftPx
                            return padLeftPx + (i.toFloat() / (samples.size - 1)) * plotW
                        }

                        val yHigh = yForDb(highThresholdDb.toDouble())
                        val yLow = yForDb(lowThresholdDb.toDouble())

                        // Semantic zone bands
                        drawRect(
                            color = ZoneHighRed.copy(alpha = 0.09f),
                            topLeft = Offset(padLeftPx, padTopPx),
                            size = Size(plotW, (yHigh - padTopPx).coerceAtLeast(0f))
                        )
                        drawRect(
                            color = ZoneIdealGreen.copy(alpha = 0.11f),
                            topLeft = Offset(padLeftPx, yHigh),
                            size = Size(plotW, (yLow - yHigh).coerceAtLeast(0f))
                        )
                        drawRect(
                            color = ZoneLowAmber.copy(alpha = 0.09f),
                            topLeft = Offset(padLeftPx, yLow),
                            size = Size(plotW, (padTopPx + plotH - yLow).coerceAtLeast(0f))
                        )

                        // Y Gridlines + labels
                        labelPaint.textAlign = android.graphics.Paint.Align.RIGHT
                        for (tick in yTicks) {
                            val y = yForDb(tick.toDouble())
                            drawLine(
                                color = ConsoleBorder,
                                start = Offset(padLeftPx, y),
                                end = Offset(padLeftPx + plotW, y),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawContext.canvas.nativeCanvas.drawText(
                                tick.toString(),
                                padLeftPx - 6.dp.toPx(),
                                y + labelTextSize * 0.35f,
                                labelPaint
                            )
                        }

                        // Dashed threshold lines
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        drawLine(
                            color = ZoneHighRed.copy(alpha = 0.72f),
                            start = Offset(padLeftPx, yHigh),
                            end = Offset(padLeftPx + plotW, yHigh),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = dash
                        )
                        drawLine(
                            color = ZoneLowAmber.copy(alpha = 0.72f),
                            start = Offset(padLeftPx, yLow),
                            end = Offset(padLeftPx + plotW, yLow),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = dash
                        )

                        // Instantaneous & rolling average paths
                        if (samples.size >= 2) {
                            val instPath = Path()
                            val avgPath = Path()
                            for (i in samples.indices) {
                                val x = xForIndex(i)
                                val yInst = yForDb(samples[i].db)
                                val yAvg = yForDb(samples[i].avgDb)
                                if (i == 0) {
                                    instPath.moveTo(x, yInst)
                                    avgPath.moveTo(x, yAvg)
                                } else {
                                    instPath.lineTo(x, yInst)
                                    avgPath.lineTo(x, yAvg)
                                }
                            }
                            drawPath(
                                path = instPath,
                                color = TextMuted.copy(alpha = 0.55f),
                                style = Stroke(
                                    width = 1.5.dp.toPx(),
                                    join = StrokeJoin.Round,
                                    cap = StrokeCap.Round
                                )
                            )
                            drawPath(
                                path = avgPath,
                                color = AvgSkyBlue,
                                style = Stroke(
                                    width = 2.5.dp.toPx(),
                                    join = StrokeJoin.Round,
                                    cap = StrokeCap.Round
                                )
                            )

                            // Alert dots along timeline
                            val startT = samples.first().timestamp
                            val endT = samples.last().timestamp
                            if (endT > startT) {
                                for (al in alerts) {
                                    if (al.timestamp < startT || al.timestamp > endT) continue
                                    val ratio = (al.timestamp - startT).toFloat() / (endT - startT).toFloat()
                                    val cx = padLeftPx + ratio * plotW
                                    val cy = yForDb(al.avgDb)
                                    val dotColor = if (al.zone == ZoneType.HIGH) ZoneHighRed else ZoneLowAmber
                                    drawCircle(color = ConsoleBackground, radius = 5.5.dp.toPx(), center = Offset(cx, cy))
                                    drawCircle(color = dotColor, radius = 4.dp.toPx(), center = Offset(cx, cy))
                                }
                            }
                        }

                        // Interactive crosshair
                        val idx = hoverIdx
                        if (idx != null && idx in samples.indices) {
                            val cx = xForIndex(idx)
                            val cy = yForDb(samples[idx].avgDb)
                            drawLine(
                                color = TextSecondary,
                                start = Offset(cx, padTopPx),
                                end = Offset(cx, padTopPx + plotH),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            )
                            drawCircle(color = ConsoleBackground, radius = 6.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(color = AvgSkyBlue, radius = 4.5.dp.toPx(), center = Offset(cx, cy))
                        }

                        // Start / End timestamps
                        val bottomY = size.height - 3.dp.toPx()
                        labelPaint.textAlign = android.graphics.Paint.Align.LEFT
                        drawContext.canvas.nativeCanvas.drawText(
                            formatTimeShort(samples.first().timestamp),
                            padLeftPx,
                            bottomY,
                            labelPaint
                        )
                        labelPaint.textAlign = android.graphics.Paint.Align.RIGHT
                        drawContext.canvas.nativeCanvas.drawText(
                            formatTimeShort(samples.last().timestamp),
                            padLeftPx + plotW,
                            bottomY,
                            labelPaint
                        )
                    }
                }
            }
        }
    }
}
