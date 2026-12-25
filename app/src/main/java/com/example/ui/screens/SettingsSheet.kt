package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AUDITORIUM_PRESETS
import com.example.data.AVG_WINDOW_OPTIONS
import com.example.data.AudioSourceMode
import com.example.data.ResponseMode
import com.example.data.SimulatorScenario
import com.example.data.SonometerConfig
import com.example.ui.FloatingMode
import com.example.ui.theme.AvgSkyBlue
import com.example.ui.theme.AvgSkyBorder
import com.example.ui.theme.AvgSkyContainer
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleBorderStrong
import com.example.ui.theme.ConsoleSurface
import com.example.ui.theme.ConsoleSurfaceVariant
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.TextBody
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZoneHighRedLight
import com.example.ui.theme.ZoneIdealBorder
import com.example.ui.theme.ZoneIdealContainer
import com.example.ui.theme.ZoneIdealGreen
import com.example.ui.theme.ZoneIdealGreenLight
import com.example.ui.theme.ZoneLowAmberLight
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    config: SonometerConfig,
    sourceMode: AudioSourceMode,
    simulatorScenario: SimulatorScenario,
    micPermissionGranted: Boolean,
    micPermissionDenied: Boolean,
    notificationPermissionGranted: Boolean,
    floatingMode: FloatingMode,
    onDismiss: () -> Unit,
    onUpdateConfig: ((SonometerConfig) -> SonometerConfig) -> Unit,
    onApplyPreset: (String) -> Unit,
    onRequestMicPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onToggleFloating: () -> Unit,
    onSelectSimulator: (SimulatorScenario) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ConsoleSurface,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close_settings),
                        tint = TextSecondary
                    )
                }
            }
            HorizontalDivider(color = ConsoleBorder)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Permisos y ventana flotante
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.settings_sec_permissions))

                    // Micrófono
                    SettingActionRow(
                        icon = { Icon(Icons.Filled.Mic, null, tint = TextBody, modifier = Modifier.size(18.dp)) },
                        title = stringResource(R.string.settings_mic_perm),
                        statusText = stringResource(
                            when {
                                micPermissionGranted -> R.string.perm_status_granted
                                micPermissionDenied -> R.string.perm_status_denied
                                else -> R.string.perm_status_pending
                            }
                        ),
                        statusColor = when {
                            micPermissionGranted -> ZoneIdealGreenLight
                            micPermissionDenied -> ZoneHighRedLight
                            else -> ZoneLowAmberLight
                        },
                        buttonLabel = stringResource(
                            if (micPermissionGranted) R.string.action_verify else R.string.action_allow_mic
                        ),
                        onClick = onRequestMicPermission,
                        testTag = "settings_mic_button"
                    )

                    // Notificaciones
                    SettingActionRow(
                        icon = { Icon(Icons.Filled.Notifications, null, tint = TextBody, modifier = Modifier.size(18.dp)) },
                        title = stringResource(R.string.settings_notif_perm),
                        statusText = stringResource(
                            if (notificationPermissionGranted) R.string.perm_status_granted else R.string.perm_status_pending
                        ),
                        statusColor = if (notificationPermissionGranted) ZoneIdealGreenLight else ZoneLowAmberLight,
                        buttonLabel = if (!notificationPermissionGranted) {
                            stringResource(R.string.action_allow_alerts)
                        } else if (config.persistentNotificationEnabled) {
                            stringResource(R.string.action_notif_active)
                        } else {
                            stringResource(R.string.action_notif_paused)
                        },
                        isHighlighted = notificationPermissionGranted && config.persistentNotificationEnabled,
                        onClick = {
                            if (!notificationPermissionGranted) {
                                onRequestNotificationPermission()
                            } else {
                                onUpdateConfig {
                                    it.copy(persistentNotificationEnabled = !it.persistentNotificationEnabled)
                                }
                            }
                        },
                        testTag = "settings_notif_button"
                    )

                    // Ventana flotante PiP
                    SettingActionRow(
                        icon = { Icon(Icons.Filled.PictureInPictureAlt, null, tint = TextBody, modifier = Modifier.size(18.dp)) },
                        title = stringResource(R.string.settings_pip_title),
                        statusText = stringResource(R.string.settings_pip_desc),
                        statusColor = TextSecondary,
                        buttonLabel = stringResource(
                            if (floatingMode != FloatingMode.NONE) R.string.action_close_pip else R.string.action_open_pip
                        ),
                        isHighlighted = floatingMode != FloatingMode.NONE,
                        onClick = {
                            onDismiss()
                            onToggleFloating()
                        },
                        testTag = "settings_pip_button"
                    )
                }

                HorizontalDivider(color = ConsoleBorder)

                // 2. Perfiles de auditorio
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.settings_sec_presets))
                    for (preset in AUDITORIUM_PRESETS) {
                        val isActive = config.lowThresholdDb == preset.lowThresholdDb &&
                            config.highThresholdDb == preset.highThresholdDb
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onApplyPreset(preset.id) }
                                .testTag("preset_${preset.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isActive) ZoneIdealContainer else ConsoleSurfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isActive) ZoneIdealBorder else ConsoleBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = preset.description,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${preset.lowThresholdDb}–${preset.highThresholdDb} dB",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isActive) ZoneIdealGreenLight else TextSecondary
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = ConsoleBorder)

                // 3. Umbrales y ventana de promedio
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SectionLabel(stringResource(R.string.settings_sec_thresholds))

                    ThresholdControl(
                        label = stringResource(R.string.settings_low_threshold),
                        value = config.lowThresholdDb,
                        valueRange = 30f..85f,
                        accentColor = ZoneLowAmberLight,
                        onDecrement = {
                            onUpdateConfig { it.copy(lowThresholdDb = (it.lowThresholdDb - 1).coerceAtLeast(30)) }
                        },
                        onIncrement = {
                            onUpdateConfig { it.copy(lowThresholdDb = (it.lowThresholdDb + 1).coerceAtMost(85)) }
                        },
                        onSlide = { newVal ->
                            onUpdateConfig { it.copy(lowThresholdDb = newVal) }
                        },
                        decContentDescription = stringResource(R.string.cd_decrease_low_threshold),
                        incContentDescription = stringResource(R.string.cd_increase_low_threshold)
                    )

                    ThresholdControl(
                        label = stringResource(R.string.settings_high_threshold),
                        value = config.highThresholdDb,
                        valueRange = 50f..100f,
                        accentColor = ZoneHighRedLight,
                        onDecrement = {
                            onUpdateConfig { it.copy(highThresholdDb = (it.highThresholdDb - 1).coerceAtLeast(50)) }
                        },
                        onIncrement = {
                            onUpdateConfig { it.copy(highThresholdDb = (it.highThresholdDb + 1).coerceAtMost(100)) }
                        },
                        onSlide = { newVal ->
                            onUpdateConfig { it.copy(highThresholdDb = newVal) }
                        },
                        decContentDescription = stringResource(R.string.cd_decrease_high_threshold),
                        incContentDescription = stringResource(R.string.cd_increase_high_threshold)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_avg_window),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextBody
                            )
                            Text(
                                text = "${config.avgWindowSec} s",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AvgSkyBlue
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ConsoleSurfaceVariant)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (sec in AVG_WINDOW_OPTIONS) {
                                val selected = config.avgWindowSec == sec
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) TextPrimary else androidx.compose.ui.graphics.Color.Transparent)
                                        .clickable { onUpdateConfig { it.copy(avgWindowSec = sec) } },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${sec}s",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) OnAccentDark else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = ConsoleBorder)

                // 4. Calibración y sistema
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionLabel(stringResource(R.string.settings_sec_calibration))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(ConsoleSurfaceVariant)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            ResponseModeChip(
                                label = stringResource(R.string.settings_response_fast),
                                selected = config.responseMode == ResponseMode.FAST,
                                onClick = { onUpdateConfig { it.copy(responseMode = ResponseMode.FAST) } }
                            )
                            ResponseModeChip(
                                label = stringResource(R.string.settings_response_slow),
                                selected = config.responseMode == ResponseMode.SLOW,
                                onClick = { onUpdateConfig { it.copy(responseMode = ResponseMode.SLOW) } }
                            )
                        }
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_cal_trim),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextBody
                            )
                            val sign = if (config.calibrationTrimDb >= 0) "+" else ""
                            Text(
                                text = "$sign${config.calibrationTrimDb} dB",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }
                        Slider(
                            value = config.calibrationTrimDb.toFloat(),
                            onValueChange = { value ->
                                onUpdateConfig { it.copy(calibrationTrimDb = value.roundToInt()) }
                            },
                            valueRange = -25f..25f,
                            colors = SliderDefaults.colors(
                                thumbColor = TextPrimary,
                                activeTrackColor = ZoneIdealGreen,
                                inactiveTrackColor = ConsoleBorder
                            )
                        )
                    }

                    ToggleSettingRow(
                        icon = { Icon(Icons.Filled.Smartphone, null, tint = TextSecondary, modifier = Modifier.size(18.dp)) },
                        label = stringResource(R.string.settings_vibrate),
                        enabled = config.vibrateOnAlert,
                        onToggle = { onUpdateConfig { it.copy(vibrateOnAlert = !it.vibrateOnAlert) } }
                    )

                    ToggleSettingRow(
                        icon = null,
                        label = stringResource(R.string.settings_keep_awake),
                        enabled = config.keepScreenAwake,
                        onToggle = { onUpdateConfig { it.copy(keepScreenAwake = !it.keepScreenAwake) } }
                    )
                }

                HorizontalDivider(color = ConsoleBorder)

                // 5. Simulador de prueba sin micrófono
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.settings_sec_simulator))
                    val items = listOf(
                        SimulatorScenario.DYNAMIC_TEST to stringResource(R.string.settings_sim_dynamic),
                        SimulatorScenario.SPEECH_IDEAL to stringResource(R.string.settings_sim_ideal),
                        SimulatorScenario.SPEECH_LOW to stringResource(R.string.settings_sim_low),
                        SimulatorScenario.SPEECH_HIGH to stringResource(R.string.settings_sim_high)
                    )
                    items.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (scenario, label) ->
                                val active = sourceMode == AudioSourceMode.SIMULATOR &&
                                    simulatorScenario == scenario
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectSimulator(scenario) }
                                        .testTag("sim_${scenario.name.lowercase()}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) AvgSkyContainer else ConsoleSurfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) AvgSkyBorder else ConsoleBorder
                                    )
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = if (active) AvgSkyBlue else TextSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (active) AvgSkyBlue else TextBody,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(
            letterSpacing = 0.8.sp,
            fontWeight = FontWeight.SemiBold
        ),
        color = TextSecondary
    )
}

@Composable
private fun SettingActionRow(
    icon: @Composable () -> Unit,
    title: String,
    statusText: String,
    statusColor: androidx.compose.ui.graphics.Color,
    buttonLabel: String,
    isHighlighted: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ConsoleSurfaceVariant,
        border = BorderStroke(1.dp, ConsoleBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                icon()
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                        color = TextPrimary
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = statusColor
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onClick,
                modifier = Modifier
                    .height(48.dp)
                    .testTag(testTag),
                shape = RoundedCornerShape(10.dp),
                colors = if (isHighlighted) {
                    ButtonDefaults.buttonColors(
                        containerColor = ZoneIdealContainer,
                        contentColor = ZoneIdealGreenLight
                    )
                } else {
                    ButtonDefaults.buttonColors(
                        containerColor = TextPrimary,
                        contentColor = OnAccentDark
                    )
                },
                border = if (isHighlighted) BorderStroke(1.dp, ZoneIdealBorder) else null
            ) {
                Text(
                    text = buttonLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ThresholdControl(
    label: String,
    value: Int,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: androidx.compose.ui.graphics.Color,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onSlide: (Int) -> Unit,
    decContentDescription: String,
    incContentDescription: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = accentColor,
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDecrement) {
                    Icon(
                        Icons.Filled.Remove,
                        contentDescription = decContentDescription,
                        tint = TextBody,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "$value dB",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(56.dp)
                )
                IconButton(onClick = onIncrement) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = incContentDescription,
                        tint = TextBody,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onSlide(it.roundToInt()) },
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = TextPrimary,
                activeTrackColor = accentColor,
                inactiveTrackColor = ConsoleBorder
            )
        )
    }
}

@Composable
private fun ResponseModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) TextPrimary else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) OnAccentDark else TextSecondary
        )
    }
}

@Composable
private fun ToggleSettingRow(
    icon: (@Composable () -> Unit)?,
    label: String,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(12.dp),
        color = ConsoleSurfaceVariant,
        border = BorderStroke(1.dp, ConsoleBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                icon?.invoke()
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = TextPrimary
                )
            }
            Text(
                text = stringResource(if (enabled) R.string.settings_yes else R.string.settings_no),
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) ZoneIdealGreenLight else TextSecondary
            )
        }
    }
}
