package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ActiveVisualAlert
import com.example.data.ZoneType
import com.example.data.formatDbOneDecimal
import com.example.data.formatTimeShort
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.ZoneHighBorder
import com.example.ui.theme.ZoneHighContainer
import com.example.ui.theme.ZoneHighRed
import com.example.ui.theme.ZoneHighRedLight
import com.example.ui.theme.ZoneLowAmber
import com.example.ui.theme.ZoneLowAmberLight
import com.example.ui.theme.ZoneLowBorder
import com.example.ui.theme.ZoneLowContainer

@Composable
fun AlertBanner(
    activeVisualAlert: ActiveVisualAlert?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = activeVisualAlert != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        activeVisualAlert?.let { alert ->
            val isHigh = alert.zone == ZoneType.HIGH
            val borderColor = if (isHigh) ZoneHighBorder else ZoneLowBorder
            val bgColor = if (isHigh) ZoneHighContainer else ZoneLowContainer
            val badgeColor = if (isHigh) ZoneHighRed else ZoneLowAmber
            val textColor = if (isHigh) ZoneHighRedLight else ZoneLowAmberLight

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alert_banner"),
                shape = RoundedCornerShape(12.dp),
                color = bgColor,
                border = BorderStroke(1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(badgeColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isHigh) {
                                    Icons.Filled.Warning
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeDown
                                },
                                contentDescription = null,
                                tint = OnAccentDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (isHigh) R.string.alert_too_high else R.string.alert_too_low
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    ),
                                    color = textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Prom. ${alert.windowSec}s: ${formatDbOneDecimal(alert.avgDb)} dB",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor.copy(alpha = 0.9f),
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = alert.message,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = formatTimeShort(alert.startedAt),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = textColor.copy(alpha = 0.85f),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }
}
