package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.audio.AudioCaptureEngine
import com.example.audio.SonometerControlBus
import com.example.audio.SonometerForegroundService
import com.example.audio.SonometerNotificationHelper
import com.example.data.ActiveVisualAlert
import com.example.data.AlertEvent
import com.example.data.AppView
import com.example.data.AudioSourceMode
import com.example.data.PreferencesStore
import com.example.data.ResponseMode
import com.example.data.SamplePoint
import com.example.data.SavedSession
import com.example.data.SimulatorScenario
import com.example.data.SonometerConfig
import com.example.data.SonometerDatabase
import com.example.data.SonometerRepository
import com.example.data.ZoneType
import com.example.data.classifyZone
import com.example.data.formatDateTime
import com.example.data.formatDbOneDecimal
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class FloatingMode {
    NONE,
    PIP,
    INLINE
}

data class SonometerUiState(
    val activeView: AppView = AppView.MONITOR,
    val settingsOpen: Boolean = false,
    val config: SonometerConfig = SonometerConfig(),
    val sessions: List<SavedSession> = emptyList(),
    val selectedSessionId: String? = null,
    val sourceMode: AudioSourceMode = AudioSourceMode.IDLE,
    val simulatorScenario: SimulatorScenario = SimulatorScenario.DYNAMIC_TEST,
    val micPermissionGranted: Boolean = false,
    val micPermissionDenied: Boolean = false,
    val notificationPermissionGranted: Boolean = true,
    val micError: String? = null,
    val floatingMode: FloatingMode = FloatingMode.NONE,
    val currentDb: Double = 0.0,
    val rollingAvgDb: Double = 0.0,
    val peakDb: Double = 0.0,
    val minSessionDb: Double = 0.0,
    val elapsedSec: Int = 0,
    val currentZone: ZoneType = ZoneType.IDEAL,
    val avgZone: ZoneType = ZoneType.IDEAL,
    val liveHistory: List<SamplePoint> = emptyList(),
    val sessionSamples: List<SamplePoint> = emptyList(),
    val sessionAlerts: List<AlertEvent> = emptyList(),
    val activeVisualAlert: ActiveVisualAlert? = null,
    val saveNotice: String? = null
) {
    val isActive: Boolean get() = sourceMode != AudioSourceMode.IDLE
    val selectedSession: SavedSession?
        get() = sessions.find { it.id == selectedSessionId } ?: sessions.firstOrNull()
}

class SonometerViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val preferencesStore = PreferencesStore(appContext)
    private val repository = SonometerRepository(
        SonometerDatabase.getInstance(appContext).sessionDao()
    )
    private val audioEngine = AudioCaptureEngine()

    private val _uiState = MutableStateFlow(
        SonometerUiState(
            config = preferencesStore.loadConfig(),
            micPermissionGranted = hasMicPermission(),
            notificationPermissionGranted = hasNotificationPermission()
        )
    )
    val uiState: StateFlow<SonometerUiState> = _uiState.asStateFlow()

    private var telemetryJob: Job? = null
    private var noticeJob: Job? = null
    private var smoothedDb = 58.0
    private val rollingBuffer = ArrayDeque<Pair<Long, Double>>()
    private var sessionStartMs = 0L
    private var lastSampleRecordedAtMs = 0L
    private var lastAlertFiredAtMs = 0L
    private var lastLiveNotifPushMs = 0L
    private var lastLiveNotifZone: ZoneType? = null
    private var outOfRangeZone: ZoneType? = null
    private var outOfRangeSinceMs = 0L
    private var peakDbRef = 0.0
    private var minDbRef = 999.0
    private val sessionSamplesBuf = mutableListOf<SamplePoint>()
    private val sessionAlertsBuf = mutableListOf<AlertEvent>()
    private var foregroundServiceRunning = false

    init {
        SonometerNotificationHelper.ensureChannels(appContext)

        viewModelScope.launch {
            repository.sessions.collect { loaded ->
                _uiState.update { state ->
                    val validSelected = if (loaded.any { it.id == state.selectedSessionId }) {
                        state.selectedSessionId
                    } else {
                        loaded.firstOrNull()?.id
                    }
                    state.copy(sessions = loaded, selectedSessionId = validSelected)
                }
            }
        }

        viewModelScope.launch {
            SonometerControlBus.stopEvents.collect {
                stopMonitoring(autoSave = true)
            }
        }
    }

    fun refreshPermissions() {
        _uiState.update {
            it.copy(
                micPermissionGranted = hasMicPermission(),
                notificationPermissionGranted = hasNotificationPermission()
            )
        }
    }

    fun onMicPermissionResult(granted: Boolean, autoStart: Boolean = true) {
        _uiState.update {
            it.copy(
                micPermissionGranted = granted,
                micPermissionDenied = !granted,
                micError = if (granted) null else appContext.getString(R.string.mic_error_denied)
            )
        }
        if (granted && autoStart) {
            startMicrophone()
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(notificationPermissionGranted = granted) }
        if (granted) {
            updateConfig { it.copy(persistentNotificationEnabled = true) }
            val s = _uiState.value
            SonometerNotificationHelper.showLiveNotification(
                context = appContext,
                db = if (s.isActive) s.currentDb else 65.0,
                avgDb = if (s.isActive) s.rollingAvgDb else 65.0,
                zone = if (s.isActive) s.currentZone else ZoneType.IDEAL,
                avgZone = if (s.isActive) s.avgZone else ZoneType.IDEAL,
                config = s.config
            )
        }
    }

    fun setActiveView(view: AppView) {
        _uiState.update { it.copy(activeView = view) }
    }

    fun setSettingsOpen(open: Boolean) {
        _uiState.update { it.copy(settingsOpen = open) }
    }

    fun setFloatingMode(mode: FloatingMode) {
        _uiState.update { it.copy(floatingMode = mode) }
    }

    fun selectSession(id: String) {
        _uiState.update { it.copy(selectedSessionId = id) }
    }

    fun clearMicError() {
        _uiState.update { it.copy(micError = null) }
    }

    fun updateConfig(transform: (SonometerConfig) -> SonometerConfig) {
        val current = _uiState.value.config
        var next = transform(current)
        // Enforce minimum 6 dB gap between low and high thresholds
        if (next.lowThresholdDb >= next.highThresholdDb - 5) {
            next = if (next.lowThresholdDb != current.lowThresholdDb) {
                next.copy(lowThresholdDb = (next.highThresholdDb - 6).coerceAtLeast(30))
            } else {
                next.copy(highThresholdDb = (next.lowThresholdDb + 6).coerceAtMost(100))
            }
        }
        preferencesStore.saveConfig(next)
        _uiState.update { state ->
            state.copy(
                config = next,
                currentZone = classifyZone(state.currentDb, next.lowThresholdDb, next.highThresholdDb),
                avgZone = classifyZone(state.rollingAvgDb, next.lowThresholdDb, next.highThresholdDb)
            )
        }
        if (!next.persistentNotificationEnabled && foregroundServiceRunning) {
            SonometerForegroundService.stop(appContext)
            foregroundServiceRunning = false
        }
    }

    fun applyPreset(presetId: String) {
        val preset = com.example.data.AUDITORIUM_PRESETS.find { it.id == presetId } ?: return
        updateConfig {
            it.copy(
                lowThresholdDb = preset.lowThresholdDb,
                highThresholdDb = preset.highThresholdDb,
                avgWindowSec = preset.avgWindowSec
            )
        }
    }

    fun startMicrophone(silentAutoStart: Boolean = false) {
        if (!hasMicPermission()) {
            if (!silentAutoStart) {
                _uiState.update {
                    it.copy(micError = appContext.getString(R.string.mic_error_denied))
                }
            }
            return
        }
        stopMonitoring(autoSave = false)
        val result = audioEngine.start(viewModelScope)
        if (result.isFailure) {
            if (!silentAutoStart) {
                _uiState.update {
                    it.copy(micError = appContext.getString(R.string.mic_error_unavailable))
                }
            }
            return
        }
        _uiState.update {
            it.copy(
                micError = null,
                micPermissionGranted = true,
                sourceMode = AudioSourceMode.MICROPHONE
            )
        }
        startLoop(AudioSourceMode.MICROPHONE)
    }

    fun startSimulator(scenario: SimulatorScenario = SimulatorScenario.DYNAMIC_TEST) {
        stopMonitoring(autoSave = false)
        _uiState.update {
            it.copy(
                micError = null,
                simulatorScenario = scenario,
                sourceMode = AudioSourceMode.SIMULATOR
            )
        }
        startLoop(AudioSourceMode.SIMULATOR)
    }

    fun changeSimulatorScenario(scenario: SimulatorScenario) {
        _uiState.update { it.copy(simulatorScenario = scenario) }
    }

    fun stopMonitoring(autoSave: Boolean = true) {
        telemetryJob?.cancel()
        telemetryJob = null
        audioEngine.stop()
        if (autoSave && sessionSamplesBuf.size >= 3) {
            saveCurrentSessionInternal(null)
        }
        if (foregroundServiceRunning) {
            SonometerForegroundService.stop(appContext)
            foregroundServiceRunning = false
        } else {
            SonometerNotificationHelper.clearAll(appContext)
        }
        lastLiveNotifZone = null
        outOfRangeZone = null
        _uiState.update {
            it.copy(
                sourceMode = AudioSourceMode.IDLE,
                activeVisualAlert = null
            )
        }
    }

    fun saveCurrentSession(customName: String?): Boolean {
        return saveCurrentSessionInternal(customName)
    }

    private fun saveCurrentSessionInternal(customName: String?): Boolean {
        val samples = sessionSamplesBuf.toList()
        if (samples.size < 2) return false
        val cfg = _uiState.value.config
        val endedAt = System.currentTimeMillis()
        val startedAt = if (sessionStartMs > 0L) sessionStartMs else samples.first().timestamp
        val durationSec = ((endedAt - startedAt) / 1000L).toInt().coerceAtLeast(1)

        var sum = 0.0
        var idealCount = 0
        var lowCount = 0
        var highCount = 0
        var minVal = 999.0
        var maxVal = 0.0
        for (s in samples) {
            sum += s.db
            if (s.db < minVal) minVal = s.db
            if (s.db > maxVal) maxVal = s.db
            when (s.zone) {
                ZoneType.IDEAL -> idealCount++
                ZoneType.LOW -> lowCount++
                ZoneType.HIGH -> highCount++
            }
        }
        val total = samples.size.toDouble()
        val defaultTitle = "Auditorio · ${formatDateTime(startedAt)}"
        val finalName = customName?.trim().takeUnless { it.isNullOrEmpty() } ?: defaultTitle
        val sessionId = "sess-$startedAt-${Random.nextInt(1000, 9999)}"
        val session = SavedSession(
            id = sessionId,
            name = finalName,
            startedAt = startedAt,
            endedAt = endedAt,
            durationSec = durationSec,
            lowThresholdDb = cfg.lowThresholdDb,
            highThresholdDb = cfg.highThresholdDb,
            avgWindowSec = cfg.avgWindowSec,
            avgDb = ((sum / total) * 10.0).roundToInt() / 10.0,
            minDb = (minVal * 10.0).roundToInt() / 10.0,
            maxDb = (maxVal * 10.0).roundToInt() / 10.0,
            pctIdeal = ((idealCount / total) * 100.0).roundToInt(),
            pctLow = ((lowCount / total) * 100.0).roundToInt(),
            pctHigh = ((highCount / total) * 100.0).roundToInt(),
            alertCount = sessionAlertsBuf.size,
            samples = samples,
            alerts = sessionAlertsBuf.toList()
        )

        viewModelScope.launch {
            repository.saveSession(session)
        }
        _uiState.update { it.copy(selectedSessionId = session.id) }
        if (customName != null) {
            showSaveNotice(appContext.getString(R.string.history_saved_notice, session.name))
        }
        return true
    }

    private fun showSaveNotice(msg: String) {
        noticeJob?.cancel()
        _uiState.update { it.copy(saveNotice = msg) }
        noticeJob = viewModelScope.launch {
            delay(3500)
            _uiState.update { it.copy(saveNotice = null) }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
        }
    }

    fun clearAllSessions() {
        viewModelScope.launch {
            repository.clearAllSessions()
        }
    }

    private fun startLoop(mode: AudioSourceMode) {
        telemetryJob?.cancel()
        val now = System.currentTimeMillis()
        sessionStartMs = now
        lastSampleRecordedAtMs = 0L
        lastAlertFiredAtMs = 0L
        lastLiveNotifPushMs = 0L
        lastLiveNotifZone = null
        outOfRangeZone = null
        outOfRangeSinceMs = 0L
        rollingBuffer.clear()
        sessionSamplesBuf.clear()
        sessionAlertsBuf.clear()
        peakDbRef = 0.0
        minDbRef = 999.0

        val cfgInitial = _uiState.value.config
        smoothedDb = if (mode == AudioSourceMode.SIMULATOR) {
            (cfgInitial.lowThresholdDb + cfgInitial.highThresholdDb) / 2.0
        } else {
            55.0
        }

        _uiState.update {
            it.copy(
                sessionSamples = emptyList(),
                sessionAlerts = emptyList(),
                liveHistory = emptyList(),
                peakDb = 0.0,
                minSessionDb = 0.0,
                elapsedSec = 0,
                activeVisualAlert = null
            )
        }

        telemetryJob = viewModelScope.launch {
            while (isActive) {
                val cfg = _uiState.value.config
                val tickNow = System.currentTimeMillis()
                val instantRawDb = if (mode == AudioSourceMode.MICROPHONE) {
                    audioEngine.currentDbfs() + 95.0 + cfg.calibrationTrimDb
                } else {
                    computeSimulatedDb(tickNow, cfg, _uiState.value.simulatorScenario)
                }

                val clampedDb = instantRawDb.coerceIn(25.0, 115.0)
                val alpha = if (cfg.responseMode == ResponseMode.FAST) 0.34 else 0.12
                val smoothed = smoothedDb * (1.0 - alpha) + clampedDb * alpha
                smoothedDb = smoothed

                // Rolling N-second average window
                val windowMs = cfg.avgWindowSec * 1000L
                rollingBuffer.addLast(tickNow to smoothed)
                while (rollingBuffer.isNotEmpty() && tickNow - rollingBuffer.first().first > windowMs) {
                    rollingBuffer.removeFirst()
                }
                val avgDb = if (rollingBuffer.isNotEmpty()) {
                    rollingBuffer.sumOf { it.second } / rollingBuffer.size
                } else {
                    smoothed
                }

                val zone = classifyZone(smoothed, cfg.lowThresholdDb, cfg.highThresholdDb)
                val avgZone = classifyZone(avgDb, cfg.lowThresholdDb, cfg.highThresholdDb)

                if (smoothed > peakDbRef) peakDbRef = smoothed
                if (smoothed < minDbRef) minDbRef = smoothed

                // Sustained out-of-range check
                val bufferSpanMs = if (rollingBuffer.size > 1) {
                    tickNow - rollingBuffer.first().first
                } else {
                    0L
                }
                val hasWarmup = bufferSpanMs >= min(windowMs * 3L / 4L, 2000L)

                var visualAlert: ActiveVisualAlert? = null
                if (hasWarmup && avgZone != ZoneType.IDEAL) {
                    if (outOfRangeZone != avgZone) {
                        outOfRangeZone = avgZone
                        outOfRangeSinceMs = tickNow
                    }
                    val thresholdDb = if (avgZone == ZoneType.LOW) cfg.lowThresholdDb else cfg.highThresholdDb
                    val message = if (avgZone == ZoneType.LOW) {
                        "Promedio de ${cfg.avgWindowSec}s en ${formatDbOneDecimal(avgDb)} dB (bajo el umbral de $thresholdDb dB). Subir ganancia de voz."
                    } else {
                        "Promedio de ${cfg.avgWindowSec}s en ${formatDbOneDecimal(avgDb)} dB (sobre el límite de $thresholdDb dB). Reducir nivel para evitar saturación."
                    }
                    visualAlert = ActiveVisualAlert(
                        zone = avgZone,
                        avgDb = avgDb,
                        windowSec = cfg.avgWindowSec,
                        thresholdDb = thresholdDb,
                        startedAt = outOfRangeSinceMs,
                        message = message
                    )

                    val cooldownMs = cfg.alertCooldownSec * 1000L
                    if (tickNow - lastAlertFiredAtMs >= cooldownMs) {
                        lastAlertFiredAtMs = tickNow
                        val alertEvent = AlertEvent(
                            id = "alert-$tickNow-${Random.nextInt(100, 999)}",
                            timestamp = tickNow,
                            zone = avgZone,
                            avgDb = (avgDb * 10.0).roundToInt() / 10.0,
                            windowSec = cfg.avgWindowSec,
                            thresholdDb = thresholdDb,
                            message = message
                        )
                        sessionAlertsBuf.add(0, alertEvent)
                        if (sessionAlertsBuf.size > 200) {
                            sessionAlertsBuf.removeAt(sessionAlertsBuf.lastIndex)
                        }
                        if (cfg.vibrateOnAlert) {
                            triggerVibration(isHigh = avgZone == ZoneType.HIGH)
                        }
                        if (cfg.persistentNotificationEnabled && hasNotificationPermission()) {
                            SonometerNotificationHelper.showAlertNotification(appContext, alertEvent)
                        }
                    }
                } else {
                    outOfRangeZone = null
                }

                // 1 Hz sample recording
                var liveHistoryUpdate: List<SamplePoint>? = null
                var sessionSamplesUpdate: List<SamplePoint>? = null
                if (tickNow - lastSampleRecordedAtMs >= 1000L) {
                    lastSampleRecordedAtMs = tickNow
                    val sample = SamplePoint(
                        timestamp = tickNow,
                        db = (smoothed * 10.0).roundToInt() / 10.0,
                        avgDb = (avgDb * 10.0).roundToInt() / 10.0,
                        zone = zone
                    )
                    if (sessionSamplesBuf.size >= MAX_SESSION_SAMPLES) {
                        sessionSamplesBuf.removeAt(0)
                    }
                    sessionSamplesBuf.add(sample)
                    sessionSamplesUpdate = sessionSamplesBuf.toList()
                    liveHistoryUpdate = sessionSamplesBuf.takeLast(MAX_LIVE_CHART_SECONDS)
                }

                syncLiveNotificationIfNeeded(tickNow, mode, smoothed, avgDb, zone, avgZone, cfg)

                val elapsedSec = ((tickNow - sessionStartMs) / 1000L).toInt().coerceAtLeast(0)
                _uiState.update { state ->
                    state.copy(
                        currentDb = smoothed,
                        rollingAvgDb = avgDb,
                        peakDb = peakDbRef,
                        minSessionDb = if (minDbRef < 999.0) minDbRef else 0.0,
                        elapsedSec = elapsedSec,
                        currentZone = zone,
                        avgZone = avgZone,
                        activeVisualAlert = visualAlert,
                        liveHistory = liveHistoryUpdate ?: state.liveHistory,
                        sessionSamples = sessionSamplesUpdate ?: state.sessionSamples,
                        sessionAlerts = if (sessionSamplesUpdate != null || visualAlert != null) {
                            sessionAlertsBuf.toList()
                        } else {
                            state.sessionAlerts
                        }
                    )
                }

                delay(TICK_INTERVAL_MS)
            }
        }
    }

    private fun computeSimulatedDb(
        tickNow: Long,
        cfg: SonometerConfig,
        scenario: SimulatorScenario
    ): Double {
        val tSec = (tickNow - sessionStartMs) / 1000.0
        val mid = (cfg.lowThresholdDb + cfg.highThresholdDb) / 2.0
        val noise = Random.nextDouble(-1.0, 1.0)
        return when (scenario) {
            SimulatorScenario.SPEECH_IDEAL ->
                mid + sin(tSec * 2.4) * 3.5 + noise * 1.25
            SimulatorScenario.SPEECH_LOW ->
                cfg.lowThresholdDb - 8.0 + sin(tSec * 1.9) * 2.5 + noise
            SimulatorScenario.SPEECH_HIGH ->
                cfg.highThresholdDb + 9.0 + sin(tSec * 3.2) * 3.0 + noise * 1.5
            SimulatorScenario.DYNAMIC_TEST -> {
                val phase = tSec % 28.0
                when {
                    phase < 7.0 -> mid + sin(tSec * 2.3) * 3.0 + noise
                    phase < 14.0 -> cfg.lowThresholdDb - 9.0 + sin(tSec * 1.7) * 2.0 + noise
                    phase < 20.0 -> mid + 1.0 + sin(tSec * 2.5) * 3.0 + noise
                    else -> cfg.highThresholdDb + 10.0 + sin(tSec * 3.4) * 3.0 + noise * 1.25
                }
            }
        }
    }

    private fun syncLiveNotificationIfNeeded(
        nowMs: Long,
        mode: AudioSourceMode,
        db: Double,
        avgDb: Double,
        zone: ZoneType,
        avgZone: ZoneType,
        cfg: SonometerConfig
    ) {
        if (!cfg.persistentNotificationEnabled || !hasNotificationPermission()) return

        if (mode == AudioSourceMode.MICROPHONE && !foregroundServiceRunning) {
            foregroundServiceRunning = true
            SonometerForegroundService.start(appContext, db, avgDb, zone, avgZone)
            lastLiveNotifPushMs = nowMs
            lastLiveNotifZone = zone
            return
        }

        val zoneChanged = lastLiveNotifZone != zone
        val elapsed = nowMs - lastLiveNotifPushMs
        if (!zoneChanged && elapsed < 1800L) return

        lastLiveNotifPushMs = nowMs
        lastLiveNotifZone = zone
        SonometerNotificationHelper.showLiveNotification(
            context = appContext,
            db = db,
            avgDb = avgDb,
            zone = zone,
            avgZone = avgZone,
            config = cfg
        )
    }

    private fun triggerVibration(isHigh: Boolean) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Vibrator::class.java)
            }
            if (vibrator == null || !vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (isHigh) {
                    VibrationEffect.createWaveform(longArrayOf(0, 200, 80, 200), -1)
                } else {
                    VibrationEffect.createOneShot(140, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (isHigh) longArrayOf(0, 200, 80, 200) else longArrayOf(0, 140), -1)
            }
        }
    }

    private fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    override fun onCleared() {
        super.onCleared()
        telemetryJob?.cancel()
        audioEngine.stop()
        if (foregroundServiceRunning) {
            SonometerForegroundService.stop(appContext)
            foregroundServiceRunning = false
        }
    }

    companion object {
        private const val TICK_INTERVAL_MS = 120L
        private const val MAX_LIVE_CHART_SECONDS = 90
        private const val MAX_SESSION_SAMPLES = 7200
    }
}
