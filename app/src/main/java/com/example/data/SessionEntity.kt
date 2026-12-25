package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "measurement_sessions")
data class SessionEntity(
    @PrimaryKey val id: String,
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
    val samplesJson: String,
    val alertsJson: String
)

fun SavedSession.toEntity(): SessionEntity {
    val samplesArr = JSONArray()
    for (s in samples) {
        samplesArr.put(
            JSONObject().apply {
                put("timestamp", s.timestamp)
                put("db", s.db)
                put("avgDb", s.avgDb)
                put("zone", s.zone.name)
            }
        )
    }

    val alertsArr = JSONArray()
    for (a in alerts) {
        alertsArr.put(
            JSONObject().apply {
                put("id", a.id)
                put("timestamp", a.timestamp)
                put("zone", a.zone.name)
                put("avgDb", a.avgDb)
                put("windowSec", a.windowSec)
                put("thresholdDb", a.thresholdDb)
                put("message", a.message)
            }
        )
    }

    return SessionEntity(
        id = id,
        name = name,
        startedAt = startedAt,
        endedAt = endedAt,
        durationSec = durationSec,
        lowThresholdDb = lowThresholdDb,
        highThresholdDb = highThresholdDb,
        avgWindowSec = avgWindowSec,
        avgDb = avgDb,
        minDb = minDb,
        maxDb = maxDb,
        pctIdeal = pctIdeal,
        pctLow = pctLow,
        pctHigh = pctHigh,
        alertCount = alertCount,
        samplesJson = samplesArr.toString(),
        alertsJson = alertsArr.toString()
    )
}

fun SessionEntity.toDomain(): SavedSession {
    val parsedSamples = mutableListOf<SamplePoint>()
    runCatching {
        val arr = JSONArray(samplesJson)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val zone = runCatching { ZoneType.valueOf(obj.optString("zone", "IDEAL")) }
                .getOrDefault(ZoneType.IDEAL)
            parsedSamples.add(
                SamplePoint(
                    timestamp = obj.optLong("timestamp", 0L),
                    db = obj.optDouble("db", 0.0),
                    avgDb = obj.optDouble("avgDb", 0.0),
                    zone = zone
                )
            )
        }
    }

    val parsedAlerts = mutableListOf<AlertEvent>()
    runCatching {
        val arr = JSONArray(alertsJson)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val zone = runCatching { ZoneType.valueOf(obj.optString("zone", "HIGH")) }
                .getOrDefault(ZoneType.HIGH)
            parsedAlerts.add(
                AlertEvent(
                    id = obj.optString("id", "alert-$i"),
                    timestamp = obj.optLong("timestamp", 0L),
                    zone = zone,
                    avgDb = obj.optDouble("avgDb", 0.0),
                    windowSec = obj.optInt("windowSec", 4),
                    thresholdDb = obj.optInt("thresholdDb", 75),
                    message = obj.optString("message", "")
                )
            )
        }
    }

    return SavedSession(
        id = id,
        name = name,
        startedAt = startedAt,
        endedAt = endedAt,
        durationSec = durationSec,
        lowThresholdDb = lowThresholdDb,
        highThresholdDb = highThresholdDb,
        avgWindowSec = avgWindowSec,
        avgDb = avgDb,
        minDb = minDb,
        maxDb = maxDb,
        pctIdeal = pctIdeal,
        pctLow = pctLow,
        pctHigh = pctHigh,
        alertCount = alertCount,
        samples = parsedSamples,
        alerts = parsedAlerts
    )
}
