package com.example.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

object SessionExporter {
    fun shareCsv(context: Context, session: SavedSession) {
        val sb = StringBuilder()
        sb.append("timestamp_iso,hora,db_instantaneo,db_promedio,zona\n")
        for (s in session.samples) {
            val zonaLabel = when (s.zone) {
                ZoneType.IDEAL -> "Verde_Ideal"
                ZoneType.LOW -> "Naranja_Bajo"
                ZoneType.HIGH -> "Rojo_Alto"
            }
            sb.append(formatIsoTimestamp(s.timestamp))
                .append(',')
                .append(formatTimeShort(s.timestamp))
                .append(',')
                .append(formatDbOneDecimal(s.db))
                .append(',')
                .append(formatDbOneDecimal(s.avgDb))
                .append(',')
                .append(zonaLabel)
                .append('\n')
        }
        val safeName = sanitizeFilename(session.name)
        shareFile(context, "$safeName.csv", sb.toString(), "text/csv")
    }

    fun shareJson(context: Context, session: SavedSession) {
        val json = JSONObject().apply {
            put("id", session.id)
            put("name", session.name)
            put("startedAt", session.startedAt)
            put("endedAt", session.endedAt)
            put("durationSec", session.durationSec)
            put("lowThresholdDb", session.lowThresholdDb)
            put("highThresholdDb", session.highThresholdDb)
            put("avgWindowSec", session.avgWindowSec)
            put("avgDb", session.avgDb)
            put("minDb", session.minDb)
            put("maxDb", session.maxDb)
            put("pctIdeal", session.pctIdeal)
            put("pctLow", session.pctLow)
            put("pctHigh", session.pctHigh)
            put("alertCount", session.alertCount)
            put("samples", JSONArray().apply {
                for (s in session.samples) {
                    put(
                        JSONObject().apply {
                            put("timestamp", s.timestamp)
                            put("db", s.db)
                            put("avgDb", s.avgDb)
                            put("zone", s.zone.name.lowercase(Locale.US))
                        }
                    )
                }
            })
            put("alerts", JSONArray().apply {
                for (a in session.alerts) {
                    put(
                        JSONObject().apply {
                            put("id", a.id)
                            put("timestamp", a.timestamp)
                            put("zone", a.zone.name.lowercase(Locale.US))
                            put("avgDb", a.avgDb)
                            put("windowSec", a.windowSec)
                            put("thresholdDb", a.thresholdDb)
                            put("message", a.message)
                        }
                    )
                }
            })
        }
        val safeName = sanitizeFilename(session.name)
        shareFile(context, "$safeName.json", json.toString(2), "application/json")
    }

    private fun sanitizeFilename(name: String): String {
        val cleaned = name.replace(Regex("[^a-zA-Z0-9_-]+"), "_")
            .trim('_')
            .lowercase(Locale.US)
        return cleaned.ifEmpty { "sonometro_av" }
    }

    private fun shareFile(context: Context, filename: String, content: String, mimeType: String) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, filename)
        file.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, filename)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, filename).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
