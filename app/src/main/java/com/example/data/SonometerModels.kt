package com.example.data

enum class ZoneType {
    LOW,
    IDEAL,
    HIGH
}

enum class AudioSourceMode {
    IDLE,
    MICROPHONE,
    SIMULATOR
}

enum class SimulatorScenario {
    SPEECH_IDEAL,
    SPEECH_LOW,
    SPEECH_HIGH,
    DYNAMIC_TEST
}

enum class ResponseMode {
    FAST,
    SLOW
}

enum class AppView {
    MONITOR,
    HISTORY
}

data class SonometerConfig(
    val lowThresholdDb: Int = 55,
    val highThresholdDb: Int = 75,
    val avgWindowSec: Int = 4,
    val calibrationTrimDb: Int = 0,
    val responseMode: ResponseMode = ResponseMode.FAST,
    val persistentNotificationEnabled: Boolean = false,
    val alertCooldownSec: Int = 8,
    val vibrateOnAlert: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val autoStartFloating: Boolean = false
)

data class SamplePoint(
    val timestamp: Long,
    val db: Double,
    val avgDb: Double,
    val zone: ZoneType
)

data class AlertEvent(
    val id: String,
    val timestamp: Long,
    val zone: ZoneType,
    val avgDb: Double,
    val windowSec: Int,
    val thresholdDb: Int,
    val message: String
)

data class ActiveVisualAlert(
    val zone: ZoneType,
    val avgDb: Double,
    val windowSec: Int,
    val thresholdDb: Int,
    val startedAt: Long,
    val message: String
)

data class SavedSession(
    val id: String,
    val name: String,
    val startedAt: Long,
    val endedAt: Long,
    val durationSec: Int,
    val lowThresholdDb: Int,
    val highThresholdDb: Int,
    val avgWindowSec: Int,
    val avgDb: Double,
    val minDb: Double,
    val maxDb: Double,
    val pctIdeal: Int,
    val pctLow: Int,
    val pctHigh: Int,
    val alertCount: Int,
    val samples: List<SamplePoint>,
    val alerts: List<AlertEvent>
)

data class AuditoriumPreset(
    val id: String,
    val name: String,
    val description: String,
    val lowThresholdDb: Int,
    val highThresholdDb: Int,
    val avgWindowSec: Int
)

val AUDITORIUM_PRESETS = listOf(
    AuditoriumPreset(
        id = "standard_auditorium",
        name = "Auditorio Estándar",
        description = "Discurso principal y ponencias con refuerzo sonoro",
        lowThresholdDb = 55,
        highThresholdDb = 75,
        avgWindowSec = 4
    ),
    AuditoriumPreset(
        id = "conference_room",
        name = "Sala de Conferencias",
        description = "Sala mediana con acústica controlada",
        lowThresholdDb = 50,
        highThresholdDb = 68,
        avgWindowSec = 3
    ),
    AuditoriumPreset(
        id = "large_venue",
        name = "Gran Auditorio / Evento",
        description = "Aforo amplio con ruido ambiente moderado",
        lowThresholdDb = 60,
        highThresholdDb = 80,
        avgWindowSec = 4
    ),
    AuditoriumPreset(
        id = "quiet_lecture",
        name = "Aula / Lectura",
        description = "Voz cercana sin amplificación agresiva",
        lowThresholdDb = 45,
        highThresholdDb = 64,
        avgWindowSec = 5
    )
)

val AVG_WINDOW_OPTIONS = listOf(2, 3, 4, 5, 8, 12)
