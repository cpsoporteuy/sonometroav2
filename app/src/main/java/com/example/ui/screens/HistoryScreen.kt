package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AlertEvent
import com.example.data.SamplePoint
import com.example.data.SavedSession
import com.example.data.SessionExporter
import com.example.data.ZoneType
import com.example.data.formatDateTime
import com.example.data.formatDbOneDecimal
import com.example.data.formatDuration
import com.example.data.formatTimeShort
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleBorderStrong
import com.example.ui.theme.ConsoleSurface
import com.example.ui.theme.ConsoleSurfaceVariant
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.TextBody
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZoneHighBorder
import com.example.ui.theme.ZoneHighContainer
import com.example.ui.theme.ZoneHighRed
import com.example.ui.theme.ZoneHighRedLight
import com.example.ui.theme.ZoneIdealBorder
import com.example.ui.theme.ZoneIdealContainer
import com.example.ui.theme.ZoneIdealGreen
import com.example.ui.theme.ZoneIdealGreenLight
import com.example.ui.theme.ZoneLowAmber
import com.example.ui.theme.ZoneLowAmberLight

@Composable
fun HistoryScreen(
    isActive: Boolean,
    currentSamples: List<SamplePoint>,
    currentAlerts: List<AlertEvent>,
    sessions: List<SavedSession>,
    selectedSession: SavedSession?,
    saveNotice: String?,
    onSelectSession: (String) -> Unit,
    onSaveCurrentSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onClearAllSessions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var sessionName by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = ConsoleSurface,
            title = {
                Text(
                    text = stringResource(R.string.history_clear_confirm_title),
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.history_clear_confirm_body),
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllSessions()
                        showClearDialog = false
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_clear_all),
                        color = ZoneHighRedLight
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = TextMuted
                    )
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Save Current Active Recording Form
        if (currentSamples.size >= 2) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = ConsoleSurface,
                border = BorderStroke(1.dp, ConsoleBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (isActive) R.string.history_capture_active else R.string.history_capture_ready,
                            currentSamples.size,
                            currentAlerts.size
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = TextMuted
                    )
                    OutlinedTextField(
                        value = sessionName,
                        onValueChange = { sessionName = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.history_name_placeholder),
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("session_name_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ZoneIdealGreen,
                            unfocusedBorderColor = ConsoleBorderStrong,
                            focusedContainerColor = ConsoleSurfaceVariant,
                            unfocusedContainerColor = ConsoleSurfaceVariant,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = ZoneIdealGreen
                        )
                    )
                    Button(
                        onClick = {
                            onSaveCurrentSession(sessionName)
                            sessionName = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_session_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ZoneIdealGreen,
                            contentColor = OnAccentDark
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_save_history),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (saveNotice != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = ZoneIdealContainer,
                border = BorderStroke(1.dp, ZoneIdealBorder)
            ) {
                Text(
                    text = saveNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZoneIdealGreenLight,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        if (sessions.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = ConsoleSurface,
                border = BorderStroke(1.dp, ConsoleBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = stringResource(R.string.history_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextBody,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.history_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 720.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        SessionsListSection(
                            sessions = sessions,
                            selectedSession = selectedSession,
                            onSelectSession = onSelectSession,
                            onRequestClearAll = { showClearDialog = true },
                            modifier = Modifier.weight(0.38f)
                        )
                        selectedSession?.let { sess ->
                            SessionInspectorSection(
                                session = sess,
                                onExportCsv = { SessionExporter.shareCsv(context, sess) },
                                onExportJson = { SessionExporter.shareJson(context, sess) },
                                onDelete = { onDeleteSession(sess.id) },
                                modifier = Modifier.weight(0.62f)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        SessionsListSection(
                            sessions = sessions,
                            selectedSession = selectedSession,
                            onSelectSession = onSelectSession,
                            onRequestClearAll = { showClearDialog = true }
                        )
                        selectedSession?.let { sess ->
                            SessionInspectorSection(
                                session = sess,
                                onExportCsv = { SessionExporter.shareCsv(context, sess) },
                                onExportJson = { SessionExporter.shareJson(context, sess) },
                                onDelete = { onDeleteSession(sess.id) }
                            )
                        }
                    }
                }
            }
        }

        // Active live alerts feed
        if (currentAlerts.isNotEmpty()) {
            AlertsLogCard(
                title = stringResource(R.string.history_active_alerts_title, currentAlerts.size),
                alerts = currentAlerts,
                emptyText = stringResource(R.string.history_alerts_empty)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SessionsListSection(
    sessions: List<SavedSession>,
    selectedSession: SavedSession?,
    onSelectSession: (String) -> Unit,
    onRequestClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.history_sessions_title, sessions.size),
                style = MaterialTheme.typography.titleSmall,
                color = TextBody
            )
            TextButton(
                onClick = onRequestClearAll,
                modifier = Modifier.testTag("clear_all_sessions_button")
            ) {
                Text(
                    text = stringResource(R.string.action_clear_all),
                    fontSize = 12.sp,
                    color = ZoneHighRedLight
                )
            }
        }

        for (session in sessions) {
            val isSelected = selectedSession?.id == session.id
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectSession(session.id) }
                    .testTag("session_card_${session.id}"),
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) ZoneIdealContainer else ConsoleSurface,
                border = BorderStroke(
                    1.dp,
                    if (isSelected) ZoneIdealBorder else ConsoleBorder
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = session.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${formatDbOneDecimal(session.avgDb)} dB",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextBody
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${formatDateTime(session.startedAt)} · ${formatDuration(session.durationSec)} · ${session.alertCount} alertas",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    // Proportional 3-color time bar
                    val wLow = session.pctLow.coerceAtLeast(0).toFloat()
                    val wIdeal = session.pctIdeal.coerceAtLeast(0).toFloat()
                    val wHigh = session.pctHigh.coerceAtLeast(0).toFloat()
                    val total = (wLow + wIdeal + wHigh).coerceAtLeast(1f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(ConsoleBorder)
                    ) {
                        if (wLow > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(wLow / total)
                                    .height(6.dp)
                                    .background(ZoneLowAmber)
                            )
                        }
                        if (wIdeal > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(wIdeal / total)
                                    .height(6.dp)
                                    .background(ZoneIdealGreen)
                            )
                        }
                        if (wHigh > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(wHigh / total)
                                    .height(6.dp)
                                    .background(ZoneHighRed)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionInspectorSection(
    session: SavedSession,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = ConsoleSurface,
            border = BorderStroke(1.dp, ConsoleBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = session.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        color = TextPrimary
                    )
                    Text(
                        text = "${formatDateTime(session.startedAt)} · Duración ${formatDuration(session.durationSec)} · Rango verde ${session.lowThresholdDb}–${session.highThresholdDb} dB",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportCsv,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("export_csv_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ConsoleBorderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ConsoleSurfaceVariant,
                            contentColor = TextBody
                        )
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_export_csv), fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onExportJson,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("export_json_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ConsoleBorderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ConsoleSurfaceVariant,
                            contentColor = TextBody
                        )
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_export_json), fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("delete_session_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ZoneHighBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ZoneHighContainer,
                            contentColor = ZoneHighRedLight
                        )
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_delete), fontSize = 12.sp)
                    }
                }

                HorizontalDivider(color = ConsoleBorder)

                // KPI Grid
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        KpiMetric("Promedio", "${formatDbOneDecimal(session.avgDb)} dB", TextPrimary, Modifier.weight(1f))
                        KpiMetric(
                            "Mín / Máx",
                            "${session.minDb.toInt()} / ${session.maxDb.toInt()}",
                            TextPrimary,
                            Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        KpiMetric("Verde · Ideal", "${session.pctIdeal}%", ZoneIdealGreenLight, Modifier.weight(1f))
                        KpiMetric("Naranja · Bajo", "${session.pctLow}%", ZoneLowAmberLight, Modifier.weight(1f))
                        KpiMetric("Rojo · Alto", "${session.pctHigh}%", ZoneHighRedLight, Modifier.weight(1f))
                    }
                }
            }
        }

        com.example.ui.components.LiveTimelineChart(
            samples = session.samples,
            alerts = session.alerts,
            lowThresholdDb = session.lowThresholdDb,
            highThresholdDb = session.highThresholdDb,
            avgWindowSec = session.avgWindowSec,
            title = stringResource(R.string.history_chart_title),
            compact = false
        )

        AlertsLogCard(
            title = stringResource(R.string.history_alerts_title, session.alerts.size),
            alerts = session.alerts,
            emptyText = stringResource(R.string.history_alerts_empty)
        )
    }
}

@Composable
private fun KpiMetric(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(text = label, fontSize = 11.sp, color = TextSecondary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
private fun AlertsLogCard(
    title: String,
    alerts: List<AlertEvent>,
    emptyText: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ConsoleSurface,
        border = BorderStroke(1.dp, ConsoleBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextBody
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (alerts.isEmpty()) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                alerts.forEachIndexed { idx, alert ->
                    if (idx > 0) {
                        HorizontalDivider(
                            color = ConsoleBorder,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    val isHigh = alert.zone == ZoneType.HIGH
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHigh) "ROJO ALTO · ${formatDbOneDecimal(alert.avgDb)} dB" else "NARANJA BAJO · ${formatDbOneDecimal(alert.avgDb)} dB",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isHigh) ZoneHighRedLight else ZoneLowAmberLight
                            )
                            Text(
                                text = alert.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatTimeShort(alert.timestamp),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
