package com.example.audio

import android.Manifest
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.data.PreferencesStore
import com.example.data.ZoneType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object SonometerControlBus {
    private val _stopEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val stopEvents = _stopEvents.asSharedFlow()

    fun emitStop() {
        _stopEvents.tryEmit(Unit)
    }
}

class SonometerForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == SonometerNotificationHelper.ACTION_STOP_MONITORING) {
            SonometerControlBus.emitStop()
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        val db = intent?.getDoubleExtra(EXTRA_DB, 55.0) ?: 55.0
        val avgDb = intent?.getDoubleExtra(EXTRA_AVG_DB, 55.0) ?: 55.0
        val zoneName = intent?.getStringExtra(EXTRA_ZONE) ?: ZoneType.IDEAL.name
        val avgZoneName = intent?.getStringExtra(EXTRA_AVG_ZONE) ?: ZoneType.IDEAL.name
        val zone = runCatching { ZoneType.valueOf(zoneName) }.getOrDefault(ZoneType.IDEAL)
        val avgZone = runCatching { ZoneType.valueOf(avgZoneName) }.getOrDefault(ZoneType.IDEAL)
        val config = PreferencesStore(applicationContext).loadConfig()

        val notification = SonometerNotificationHelper.buildLiveNotification(
            context = applicationContext,
            db = db,
            avgDb = avgDb,
            zone = zone,
            avgZone = avgZone,
            config = config
        )

        val hasMic = ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasMic) {
                startForeground(
                    SonometerNotificationHelper.NOTIFICATION_ID_LIVE,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(
                    SonometerNotificationHelper.NOTIFICATION_ID_LIVE,
                    notification
                )
            }
        }.onFailure {
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun stopSelfCleanly() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
        SonometerNotificationHelper.clearAll(applicationContext)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        SonometerNotificationHelper.clearAll(applicationContext)
    }

    companion object {
        private const val EXTRA_DB = "extra_db"
        private const val EXTRA_AVG_DB = "extra_avg_db"
        private const val EXTRA_ZONE = "extra_zone"
        private const val EXTRA_AVG_ZONE = "extra_avg_zone"

        fun start(context: Context, db: Double, avgDb: Double, zone: ZoneType, avgZone: ZoneType) {
            val hasMic = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasMic) return

            val intent = Intent(context, SonometerForegroundService::class.java).apply {
                putExtra(EXTRA_DB, db)
                putExtra(EXTRA_AVG_DB, avgDb)
                putExtra(EXTRA_ZONE, zone.name)
                putExtra(EXTRA_AVG_ZONE, avgZone.name)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, SonometerForegroundService::class.java))
            }
            SonometerNotificationHelper.clearAll(context)
        }
    }
}
