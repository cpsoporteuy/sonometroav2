package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ZoneType
import com.example.data.formatDbOneDecimal
import com.example.data.getZoneMeta
import com.example.ui.theme.AvgSkyBlue
import com.example.ui.theme.ConsoleBackground
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleBorderStrong
import com.example.ui.theme.ConsoleSurface
import com.example.ui.theme.ConsoleSurfaceVariant
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * Compact view rendered inside native Android Picture-in-Picture mode.
 */
@Composable
fun PipMeterView(
    isActive: Boolean,
    currentDb: Double,
    rollingAvgDb: Double,
    avgWindowSec: Int,
    currentZone: ZoneType,
    modifier: Modifier = Modifier
) {
    val meta = getZoneMeta(if (isActive) currentZone else ZoneType.IDEAL)
    val fillFrac = if (isActive) dbToFraction(currentDb).coerceAtLeast(0.04f) else 0f

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ConsoleBackground)
            .padding(12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = if (isActive) formatDbOneDecimal(currentDb) else "--.-",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "dB",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isActive) "${meta.statusTag.uppercase()} · ${meta.shortLabel}" else "ESPERA",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) meta.textColor else TextSecondary
                )
                Text(
                    text = "Prom ${avgWindowSec}s: ${if (isActive) formatDbOneDecimal(rollingAvgDb) else "--"}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = AvgSkyBlue
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(ConsoleSurfaceVariant)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(6.dp))
                .padding(2.dp)
        ) {
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fillFrac)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(meta.color)
                )
            }
        }
    }
}

/**
 * Draggable in-app mini-monitor fallback when OS Picture-in-Picture is unavailable.
 */
@Composable
fun FloatingMiniBar(
    isActive: Boolean,
    currentDb: Double,
    currentZone: ZoneType,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val meta = getZoneMeta(if (isActive) currentZone else ZoneType.IDEAL)
    val fillFrac = if (isActive) dbToFraction(currentDb).coerceAtLeast(0.04f) else 0f
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            }
            .width(248.dp)
            .testTag("floating_mini_bar"),
        shape = RoundedCornerShape(16.dp),
        color = ConsoleSurface.copy(alpha = 0.96f),
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, if (isActive) meta.borderColor else ConsoleBorderStrong)
    ) {
        Column(modifier = Modifier.padding(start = 12.dp, top = 4.dp, end = 4.dp, bottom = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (isActive) formatDbOneDecimal(currentDb) else "--.-",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "dB",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isActive) "${meta.statusTag.uppercase()} · ${meta.shortLabel}" else "ESPERA",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) meta.textColor else TextSecondary
                    )
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close_mini_monitor),
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(ConsoleSurfaceVariant)
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(5.dp))
                    .padding(2.dp)
            ) {
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillFrac)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(meta.color)
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Color.Transparent))
                }
            }
        }
    }
}
