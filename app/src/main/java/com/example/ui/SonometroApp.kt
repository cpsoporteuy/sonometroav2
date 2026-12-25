package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppView
import com.example.data.AudioSourceMode
import com.example.data.SimulatorScenario
import com.example.ui.components.AlertBanner
import com.example.ui.components.FloatingMiniBar
import com.example.ui.components.LiveTimelineChart
import com.example.ui.components.PipMeterView
import com.example.ui.components.RectangularMeter
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.theme.ConsoleBackground
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleSurface
import com.example.ui.theme.ConsoleSurfaceVariant
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.TextBody
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZoneHighRed
import com.example.ui.theme.ZoneIdealContainer
import com.example.ui.theme.ZoneIdealGreen
import com.example.ui.theme.ZoneIdealGreenLight
import com.example.ui.theme.ZoneLowAmber
import com.example.ui.theme.ZoneLowAmberLight
import com.example.ui.theme.ZoneLowBorder
import com.example.ui.theme.ZoneLowContainer

@Composable
fun SonometroApp(
    viewModel: SonometerViewModel,
    isInPipMode: Boolean,
    onRequestPipToggle: () -> Unit,
    onKeepScreenAwakeChanged: (Boolean) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isActive, state.config.keepScreenAwake) {
        onKeepScreenAwakeChanged(state.isActive && state.config.keepScreenAwake)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onMicPermissionResult(granted = granted, autoStart = true)
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    val requestMic: () -> Unit = {
        if (state.micPermissionGranted) {
            viewModel.startMicrophone()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val requestNotif: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.onNotificationPermissionResult(true)
        }
    }

    // Back button returns from History to Monitor
    BackHandler(enabled = !isInPipMode && state.activeView == AppView.HISTORY && !state.settingsOpen) {
        viewModel.setActiveView(AppView.MONITOR)
    }

    if (isInPipMode) {
        PipMeterView(
            isActive = state.isActive,
            currentDb = state.currentDb,
            rollingAvgDb = state.rollingAvgDb,
            avgWindowSec = state.config.avgWindowSec,
            currentZone = state.currentZone
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ConsoleBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar (Adaptive single-row on wide screens, clean 2-tier on narrow phones)
            SonometroTopBar(
                activeView = state.activeView,
                sessionCount = state.sessions.size,
                isActive = state.isActive,
                floatingMode = state.floatingMode,
                onSelectView = { viewModel.setActiveView(it) },
                onTogglePip = onRequestPipToggle,
                onOpenSettings = { viewModel.setSettingsOpen(true) },
                onPrimaryToggle = {
                    if (state.isActive) {
                        viewModel.stopMonitoring(autoSave = true)
                    } else {
                        requestMic()
                    }
                }
            )
            HorizontalDivider(color = ConsoleBorder)

            // Main Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (state.activeView == AppView.MONITOR) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 960.dp)
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val needsPermissions = !state.micPermissionGranted || !state.notificationPermissionGranted
                        if (needsPermissions) {
                            PermissionStrip(
                                needsMic = !state.micPermissionGranted,
                                needsNotif = !state.notificationPermissionGranted,
                                onGrantMic = requestMic,
                                onGrantNotif = requestNotif
                            )
                        }

                        state.micError?.let { err ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = ZoneLowContainer,
                                border = BorderStroke(1.dp, ZoneLowBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = ZoneLowAmberLight,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { viewModel.startSimulator(SimulatorScenario.DYNAMIC_TEST) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("error_simulator_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ZoneLowAmber,
                                            contentColor = OnAccentDark
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_simulator),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        AlertBanner(activeVisualAlert = state.activeVisualAlert)

                        RectangularMeter(
                            isActive = state.isActive,
                            currentDb = state.currentDb,
                            rollingAvgDb = state.rollingAvgDb,
                            elapsedSec = state.elapsedSec,
                            avgWindowSec = state.config.avgWindowSec,
                            lowThresholdDb = state.config.lowThresholdDb,
                            highThresholdDb = state.config.highThresholdDb,
                            currentZone = state.currentZone,
                            avgZone = state.avgZone
                        )

                        LiveTimelineChart(
                            samples = state.liveHistory,
                            alerts = state.sessionAlerts,
                            lowThresholdDb = state.config.lowThresholdDb,
                            highThresholdDb = state.config.highThresholdDb,
                            avgWindowSec = state.config.avgWindowSec,
                            title = stringResource(R.string.meter_chart_title),
                            compact = true,
                            modifier = Modifier.weight(1f, fill = true)
                        )
                    }
                } else {
                    HistoryScreen(
                        isActive = state.isActive,
                        currentSamples = state.sessionSamples,
                        currentAlerts = state.sessionAlerts,
                        sessions = state.sessions,
                        selectedSession = state.selectedSession,
                        saveNotice = state.saveNotice,
                        onSelectSession = { viewModel.selectSession(it) },
                        onSaveCurrentSession = { viewModel.saveCurrentSession(it) },
                        onDeleteSession = { viewModel.deleteSession(it) },
                        onClearAllSessions = { viewModel.clearAllSessions() },
                        modifier = Modifier.widthIn(max = 980.dp)
                    )
                }
            }
        }

        // Inline Floating Mini-Monitor fallback overlay
        if (state.floatingMode == FloatingMode.INLINE) {
            FloatingMiniBar(
                isActive = state.isActive,
                currentDb = state.currentDb,
                currentZone = state.currentZone,
                onClose = { viewModel.setFloatingMode(FloatingMode.NONE) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
    }

    if (state.settingsOpen) {
        SettingsSheet(
            config = state.config,
            sourceMode = state.sourceMode,
            simulatorScenario = state.simulatorScenario,
            micPermissionGranted = state.micPermissionGranted,
            micPermissionDenied = state.micPermissionDenied,
            notificationPermissionGranted = state.notificationPermissionGranted,
            floatingMode = state.floatingMode,
            onDismiss = { viewModel.setSettingsOpen(false) },
            onUpdateConfig = { transform -> viewModel.updateConfig(transform) },
            onApplyPreset = { viewModel.applyPreset(it) },
            onRequestMicPermission = requestMic,
            onRequestNotificationPermission = requestNotif,
            onToggleFloating = onRequestPipToggle,
            onSelectSimulator = { scenario ->
                if (state.sourceMode == AudioSourceMode.SIMULATOR) {
                    viewModel.changeSimulatorScenario(scenario)
                } else {
                    viewModel.startSimulator(scenario)
                }
            }
        )
    }
}

@Composable
private fun SonometroTopBar(
    activeView: AppView,
    sessionCount: Int,
    isActive: Boolean,
    floatingMode: FloatingMode,
    onSelectView: (AppView) -> Unit,
    onTogglePip: () -> Unit,
    onOpenSettings: () -> Unit,
    onPrimaryToggle: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(ConsoleBackground)
    ) {
        val wide = maxWidth >= 560.dp
        if (wide) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    ),
                    color = TextPrimary,
                    modifier = Modifier.clickable { onSelectView(AppView.MONITOR) }
                )

                NavTabsRow(
                    activeView = activeView,
                    sessionCount = sessionCount,
                    onSelectView = onSelectView
                )

                TopBarActions(
                    isActive = isActive,
                    floatingMode = floatingMode,
                    onTogglePip = onTogglePip,
                    onOpenSettings = onOpenSettings,
                    onPrimaryToggle = onPrimaryToggle
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        ),
                        color = TextPrimary,
                        modifier = Modifier.clickable { onSelectView(AppView.MONITOR) }
                    )
                    TopBarActions(
                        isActive = isActive,
                        floatingMode = floatingMode,
                        onTogglePip = onTogglePip,
                        onOpenSettings = onOpenSettings,
                        onPrimaryToggle = onPrimaryToggle
                    )
                }
                NavTabsRow(
                    activeView = activeView,
                    sessionCount = sessionCount,
                    onSelectView = onSelectView,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun NavTabsRow(
    activeView: AppView,
    sessionCount: Int,
    onSelectView: (AppView) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TabItem(
            label = stringResource(R.string.nav_monitor),
            selected = activeView == AppView.MONITOR,
            onClick = { onSelectView(AppView.MONITOR) },
            testTag = "tab_monitor"
        )
        TabItem(
            label = stringResource(R.string.nav_history, sessionCount),
            selected = activeView == AppView.HISTORY,
            showHistoryIcon = true,
            onClick = { onSelectView(AppView.HISTORY) },
            testTag = "tab_history"
        )
    }
}

@Composable
private fun TabItem(
    label: String,
    selected: Boolean,
    showHistoryIcon: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            if (showHistoryIcon) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = if (selected) TextPrimary else TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary
            )
        }
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(2.5.dp)
                .background(if (selected) ZoneIdealGreenLight else Color.Transparent)
        )
    }
}

@Composable
private fun TopBarActions(
    isActive: Boolean,
    floatingMode: FloatingMode,
    onTogglePip: () -> Unit,
    onOpenSettings: () -> Unit,
    onPrimaryToggle: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        IconButton(
            onClick = onTogglePip,
            modifier = Modifier.testTag("pip_button")
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (floatingMode != FloatingMode.NONE) ZoneIdealContainer else ConsoleSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PictureInPictureAlt,
                    contentDescription = stringResource(R.string.cd_floating_window),
                    tint = if (floatingMode != FloatingMode.NONE) ZoneIdealGreenLight else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("settings_button")
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ConsoleSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Button(
            onClick = onPrimaryToggle,
            modifier = Modifier
                .height(48.dp)
                .testTag("primary_toggle_button"),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isActive) ZoneHighRed else ZoneIdealGreen,
                contentColor = OnAccentDark
            )
        ) {
            Icon(
                imageVector = if (isActive) Icons.Filled.Stop else Icons.Filled.Mic,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(if (isActive) R.string.action_stop else R.string.action_start),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PermissionStrip(
    needsMic: Boolean,
    needsNotif: Boolean,
    onGrantMic: () -> Unit,
    onGrantNotif: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ConsoleSurface,
        border = BorderStroke(1.dp, ConsoleBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.perm_required),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = TextMuted,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (needsMic) {
                    Button(
                        onClick = onGrantMic,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("strip_grant_mic_button"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TextPrimary,
                            contentColor = OnAccentDark
                        )
                    ) {
                        Icon(Icons.Filled.Mic, null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.perm_mic), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (needsNotif) {
                    Button(
                        onClick = onGrantNotif,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("strip_grant_notif_button"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ConsoleSurfaceVariant,
                            contentColor = TextBody
                        ),
                        border = BorderStroke(1.dp, ConsoleBorder)
                    ) {
                        Icon(Icons.Filled.Notifications, null, tint = ZoneIdealGreenLight, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.perm_notifications), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
