package com.example.data

import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.ZoneLowBorder
import com.example.ui.theme.ZoneLowContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ZoneMeta(
    val zone: ZoneType,
    val label: String,
    val shortLabel: String,
    val statusTag: String,
    val colorInt: Int,
    val color: Color,
    val textColor: Color,
    val containerColor: Color,
    val borderColor: Color,
    val advice: String,
    val alertTitle: String
)

fun classifyZone(db: Double, lowThresholdDb: Int, highThresholdDb: Int): ZoneType {
    return when {
        db < lowThresholdDb -> ZoneType.LOW
        db > highThresholdDb -> ZoneType.HIGH
        else -> ZoneType.IDEAL
    }
}

fun getZoneMeta(zone: ZoneType): ZoneMeta = when (zone) {
    ZoneType.LOW -> ZoneMeta(
        zone = ZoneType.LOW,
        label = "Nivel Bajo · Poco Audible",
        shortLabel = "BAJO",
        statusTag = "Naranja",
        colorInt = 0xFFF59E0B.toInt(),
        color = ZoneLowAmber,
        textColor = ZoneLowAmberLight,
        containerColor = ZoneLowContainer,
        borderColor = ZoneLowBorder,
        advice = "Subir ganancia de micrófono, acercar cápsula o elevar fader máster.",
        alertTitle = "Audio demasiado bajo en auditorio"
    )
    ZoneType.HIGH -> ZoneMeta(
        zone = ZoneType.HIGH,
        label = "Nivel Alto · Riesgo de Saturación",
        shortLabel = "ALTO",
        statusTag = "Rojo",
        colorInt = 0xFFEF4444.toInt(),
        color = ZoneHighRed,
        textColor = ZoneHighRedLight,
        containerColor = ZoneHighContainer,
        borderColor = ZoneHighBorder,
        advice = "Reducir ganancia o compresión para evitar fatiga auditiva y acople.",
        alertTitle = "Exceso de volumen en auditorio"
    )
    ZoneType.IDEAL -> ZoneMeta(
        zone = ZoneType.IDEAL,
        label = "Rango Ideal · Discurso Óptimo",
        shortLabel = "IDEAL",
        statusTag = "Verde",
        colorInt = 0xFF10B981.toInt(),
        color = ZoneIdealGreen,
        textColor = ZoneIdealGreenLight,
        containerColor = ZoneIdealContainer,
        borderColor = ZoneIdealBorder,
        advice = "Inteligibilidad óptima para discurso en el auditorio.",
        alertTitle = "Discurso en rango ideal"
    )
}

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val hrs = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

fun formatTimeShort(timestamp: Long): String {
    return SimpleDateFormat("HH:mm:ss", Locale("es", "ES")).format(Date(timestamp))
}

fun formatDateTime(timestamp: Long): String {
    return SimpleDateFormat("dd MMM, HH:mm", Locale("es", "ES")).format(Date(timestamp))
}

fun formatIsoTimestamp(timestamp: Long): String {
    return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
    }.format(Date(timestamp))
}

fun formatDbOneDecimal(db: Double): String {
    return String.format(Locale.US, "%.1f", db)
}
