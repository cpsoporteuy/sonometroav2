package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ZoneType
import com.example.data.formatDbOneDecimal
import com.example.data.formatDuration
import com.example.data.getZoneMeta
import com.example.ui.theme.AvgSkyBlue
import com.example.ui.theme.ConsoleBackground
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleSurface
import com.example.ui.theme.ConsoleSurfaceVariant
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextDisabled
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZoneHighRed
import com.example.ui.theme.ZoneHighRedLight
import com.example.ui.theme.ZoneIdealGreen
import com.example.ui.theme.ZoneIdealGreenLight
import com.example.ui.theme.ZoneLowAmber
import com.example.ui.theme.ZoneLowAmberLight
import kotlin.math.roundToInt

private const val METER_MIN_SCALE = 30f
private const val METER_MAX_SCALE = 105f

internal fun dbToFraction(db: Double): Float {
    return ((db.toFloat() - METER_MIN_SCALE) / (METER_MAX_SCALE - METER_MIN_SCALE))
        .coerceIn(0f, 1f)
}

@Composable
fun RectangularMeter(
    isActive: Boolean,
    currentDb: Double,
    rollingAvgDb: Double,
    elapsedSec: Int,
    avgWindowSec: Int,
    lowThresholdDb: Int,
    highThresholdDb: Int,
    currentZone: ZoneType,
    avgZone: ZoneType,
    modifier: Modifier = Modifier
) {
    val meta = getZoneMeta(currentZone)
    val avgMeta = getZoneMeta(avgZone)

    val borderColor by animateColorAsState(
        targetValue = if (isActive) meta.borderColor else ConsoleBorder,
        animationSpec = tween(160),
        label = "meterBorder"
    )
    val barColor by animateColorAsState(
        targetValue = if (isActive) meta.color else Color.Transparent,
        animationSpec = tween(120),
        label = "meterFill"
    )
    val fillFraction by animateFloatAsState(
        targetValue = if (isActive) dbToFraction(currentDb) else 0f,
        animationSpec = tween(110),
        label = "meterLevel"
    )
    val avgFraction by animateFloatAsState(
        targetValue = if (isActive) dbToFraction(rollingAvgDb) else 0f,
        animationSpec = tween(150),
        label = "meterAvg"
    )

    val lowFraction = dbToFraction(lowThresholdDb.toDouble())
    val highFraction = dbToFraction(highThresholdDb.toDouble())

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rectangular_meter_card"),
        shape = RoundedCornerShape(18.dp),
        color = ConsoleSurface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Readout Header: Big dB + Zone Status + Rolling Average
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (isActive) formatDbOneDecimal(currentDb) else "--.-",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 44.sp,
                                lineHeight = 46.sp
                            ),
                            color = if (isActive) TextPrimary else TextDisabled,
                            modifier = Modifier.testTag("current_db_readout")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "dB",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val statusIcon = when (if (isActive) currentZone else ZoneType.IDEAL) {
                            ZoneType.LOW -> Icons.AutoMirrored.Filled.VolumeDown
                            ZoneType.HIGH -> Icons.Filled.Warning
                            ZoneType.IDEAL -> Icons.Filled.CheckCircle
                        }
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = if (isActive) meta.textColor else TextDisabled,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isActive) meta.label else stringResource(R.string.meter_waiting),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            color = if (isActive) meta.textColor else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("zone_status_label")
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(start = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.meter_avg_label, avgWindowSec),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = TextSecondary
                    )
                    Text(
                        text = if (isActive) "${formatDbOneDecimal(rollingAvgDb)} dB" else "--.- dB",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isActive) avgMeta.textColor else TextDisabled,
                        modifier = Modifier.testTag("rolling_avg_readout")
                    )
                    if (isActive) {
                        Text(
                            text = formatDuration(elapsedSec),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Horizontal LED-segmented Meter Bar
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ConsoleSurfaceVariant)
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp))
            ) {
                val w = size.width
                val h = size.height
                val lowX = w * lowFraction
                val highX = w * highFraction

                // Subtle semantic background zone bands
                drawRect(
                    color = ZoneLowAmber.copy(alpha = 0.12f),
                    topLeft = Offset.Zero,
                    size = Size(lowX, h)
                )
                drawRect(
                    color = ZoneIdealGreen.copy(alpha = 0.14f),
                    topLeft = Offset(lowX, 0f),
                    size = Size((highX - lowX).coerceAtLeast(2f), h)
                )
                drawRect(
                    color = ZoneHighRed.copy(alpha = 0.12f),
                    topLeft = Offset(highX, 0f),
                    size = Size((w - highX).coerceAtLeast(0f), h)
                )

                // Active level fill bar
                val pad = 4.dp.toPx()
                val fillW = ((w - pad * 2) * fillFraction).coerceAtLeast(0f)
                if (fillW > 2f && isActive) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(pad, pad),
                        size = Size(fillW, h - pad * 2),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }

                // LED segment divider mask
                val segStep = 14.dp.toPx()
                val gapW = 3.dp.toPx()
                var x = segStep
                while (x < w) {
                    drawRect(
                        color = ConsoleBackground.copy(alpha = 0.58f),
                        topLeft = Offset(x - gapW / 2f, 0f),
                        size = Size(gapW, h)
                    )
                    x += segStep
                }

                // Threshold Divider Lines
                val dividerW = 2.dp.toPx()
                drawRect(
                    color = ZoneLowAmberLight.copy(alpha = 0.85f),
                    topLeft = Offset(lowX - dividerW / 2f, 0f),
                    size = Size(dividerW, h)
                )
                drawRect(
                    color = ZoneHighRedLight.copy(alpha = 0.85f),
                    topLeft = Offset(highX - dividerW / 2f, 0f),
                    size = Size(dividerW, h)
                )

                // Rolling average vertical blue needle
                if (isActive) {
                    val avgX = (w * avgFraction).coerceIn(2.dp.toPx(), w - 2.dp.toPx())
                    drawRect(
                        color = AvgSkyBlue.copy(alpha = 0.35f),
                        topLeft = Offset(avgX - 5.dp.toPx(), 0f),
                        size = Size(10.dp.toPx(), h)
                    )
                    drawRect(
                        color = AvgSkyBlue,
                        topLeft = Offset(avgX - 2.dp.toPx(), 0f),
                        size = Size(4.dp.toPx(), h)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Scale & Threshold Labels positioned precisely under dividers
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
            ) {
                val maxW = maxWidth
                Text(
                    text = METER_MIN_SCALE.toInt().toString(),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
                Text(
                    text = "$lowThresholdDb dB",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = ZoneLowAmberLight,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset {
                            val px = (maxW.toPx() * lowFraction - 18.dp.toPx())
                                .coerceIn(18.dp.toPx(), maxW.toPx() - 56.dp.toPx())
                            IntOffset(px.roundToInt(), 0)
                        }
                )
                Text(
                    text = "$highThresholdDb dB",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = ZoneHighRedLight,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset {
                            val px = (maxW.toPx() * highFraction - 18.dp.toPx())
                                .coerceIn(48.dp.toPx(), maxW.toPx() - 54.dp.toPx())
                            IntOffset(px.roundToInt(), 0)
                        }
                )
                Text(
                    text = METER_MAX_SCALE.toInt().toString(),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Concise Single-Line Color Key
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bajo <$lowThresholdDb",
                        fontSize = 11.sp,
                        color = ZoneLowAmberLight
                    )
                    Text(text = "·", fontSize = 11.sp, color = TextDisabled)
                    Text(
                        text = "Ideal $lowThresholdDb–$highThresholdDb",
                        fontSize = 11.sp,
                        color = ZoneIdealGreenLight
                    )
                    Text(text = "·", fontSize = 11.sp, color = TextDisabled)
                    Text(
                        text = "Alto >$highThresholdDb",
                        fontSize = 11.sp,
                        color = ZoneHighRedLight
                    )
                }
                if (isActive) {
                    Text(
                        text = stringResource(R.string.meter_key_blue, avgWindowSec),
                        fontSize = 10.sp,
                        color = AvgSkyBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
