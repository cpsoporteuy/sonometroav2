package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.util.LruCache
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AlertEvent
import com.example.data.SonometerConfig
import com.example.data.ZoneType
import com.example.data.formatDbOneDecimal
import com.example.data.getZoneMeta
import kotlin.math.roundToInt

object SonometerNotificationHelper {
    const val CHANNEL_LIVE = "av_sonometer_live"
    const val CHANNEL_ALERT = "av_sonometer_alert"
    const val NOTIFICATION_ID_LIVE = 4101
    const val NOTIFICATION_ID_ALERT = 4102
    const val ACTION_STOP_MONITORING = "com.example.action.STOP_MONITORING"

    private val iconCache = LruCache<String, Bitmap>(120)

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val liveChannel = NotificationChannel(
            CHANNEL_LIVE,
            context.getString(R.string.notif_channel_live),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_live_desc)
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }

        val alertChannel = NotificationChannel(
            CHANNEL_ALERT,
            context.getString(R.string.notif_channel_alert),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_alert_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 180, 90, 180)
        }

        nm.createNotificationChannel(liveChannel)
        nm.createNotificationChannel(alertChannel)
    }

    fun buildLiveNotification(
        context: Context,
        db: Double,
        avgDb: Double,
        zone: ZoneType,
        avgZone: ZoneType,
        config: SonometerConfig
    ): Notification {
        ensureChannels(context)
        val meta = getZoneMeta(zone)
        val avgMeta = getZoneMeta(avgZone)
        val square = when (zone) {
            ZoneType.IDEAL -> "\uD83D\uDFE9"
            ZoneType.LOW -> "\uD83D\uDFE7"
            ZoneType.HIGH -> "\uD83D\uDFE5"
        }
        val title = "$square ${meta.statusTag.uppercase()} ${meta.shortLabel} · ${db.roundToInt()} dB"
        val body = "Prom. ${config.avgWindowSec}s: ${formatDbOneDecimal(avgDb)} dB (${avgMeta.shortLabel}) · Rango ideal ${config.lowThresholdDb}–${config.highThresholdDb} dB"

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, SonometerForegroundService::class.java).apply {
            action = ACTION_STOP_MONITORING
        }
        val stopPending = PendingIntent.getService(
            context,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_LIVE)
            .setSmallIcon(R.drawable.ic_stat_sonometro)
            .setLargeIcon(renderDynamicStatusBitmap(zone, db))
            .setColor(meta.colorInt)
            .setColorized(false)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openPending)
            .addAction(
                android.R.drawable.ic_media_pause,
                context.getString(R.string.action_stop),
                stopPending
            )
            .build()
    }

    fun showLiveNotification(
        context: Context,
        db: Double,
        avgDb: Double,
        zone: ZoneType,
        avgZone: ZoneType,
        config: SonometerConfig
    ) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val notification = buildLiveNotification(context, db, avgDb, zone, avgZone, config)
        runCatching { nm.notify(NOTIFICATION_ID_LIVE, notification) }
    }

    fun showAlertNotification(context: Context, alert: AlertEvent) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val meta = getZoneMeta(alert.zone)
        val symbol = if (alert.zone == ZoneType.LOW) "\uD83D\uDFE0" else "\uD83D\uDD34"

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            2,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERT)
            .setSmallIcon(R.drawable.ic_stat_sonometro)
            .setLargeIcon(renderDynamicStatusBitmap(alert.zone, alert.avgDb))
            .setColor(meta.colorInt)
            .setContentTitle("$symbol ALERTA AV · ${meta.alertTitle}")
            .setContentText(alert.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVibrate(longArrayOf(0, 180, 90, 180))
            .setContentIntent(openPending)
            .build()

        runCatching { nm.notify(NOTIFICATION_ID_ALERT, notification) }
    }

    fun clearAll(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.cancel(NOTIFICATION_ID_LIVE)
        nm.cancel(NOTIFICATION_ID_ALERT)
    }

    private fun renderDynamicStatusBitmap(zone: ZoneType, db: Double): Bitmap {
        val roundedDb = db.roundToInt().coerceIn(0, 199)
        val key = "${zone.name}-$roundedDb"
        iconCache.get(key)?.let { return it }

        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val meta = getZoneMeta(zone)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#090D14")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), 40f, 40f, bgPaint)

        val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (meta.colorInt and 0x00FFFFFF) or 0x24000000
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, 62f, tintPaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = meta.colorInt
            style = Paint.Style.STROKE
            strokeWidth = 18f
        }
        canvas.drawCircle(size / 2f, size / 2f, 74f, ringPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            textSize = 62f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val textMetrics = textPaint.fontMetrics
        val baseline = size / 2f - 8f - (textMetrics.ascent + textMetrics.descent) / 2f
        canvas.drawText(roundedDb.toString(), size / 2f, baseline, textPaint)

        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = meta.colorInt
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("dB", size / 2f, size / 2f + 46f, unitPaint)

        iconCache.put(key, bmp)
        return bmp
    }
}
