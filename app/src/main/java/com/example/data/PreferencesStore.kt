package com.example.data

import android.content.Context
import android.content.SharedPreferences

class PreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadConfig(): SonometerConfig {
        val responseRaw = prefs.getString(KEY_RESPONSE_MODE, ResponseMode.FAST.name)
        val responseMode = runCatching { ResponseMode.valueOf(responseRaw ?: ResponseMode.FAST.name) }
            .getOrDefault(ResponseMode.FAST)
        return SonometerConfig(
            lowThresholdDb = prefs.getInt(KEY_LOW_DB, 55),
            highThresholdDb = prefs.getInt(KEY_HIGH_DB, 75),
            avgWindowSec = prefs.getInt(KEY_AVG_WINDOW_SEC, 4),
            calibrationTrimDb = prefs.getInt(KEY_CAL_TRIM, 0),
            responseMode = responseMode,
            persistentNotificationEnabled = prefs.getBoolean(KEY_PERSISTENT_NOTIF, false),
            alertCooldownSec = prefs.getInt(KEY_COOLDOWN_SEC, 8),
            vibrateOnAlert = prefs.getBoolean(KEY_VIBRATE, true),
            keepScreenAwake = prefs.getBoolean(KEY_KEEP_AWAKE, true),
            autoStartFloating = prefs.getBoolean(KEY_AUTO_FLOATING, false)
        )
    }

    fun saveConfig(config: SonometerConfig) {
        prefs.edit()
            .putInt(KEY_LOW_DB, config.lowThresholdDb)
            .putInt(KEY_HIGH_DB, config.highThresholdDb)
            .putInt(KEY_AVG_WINDOW_SEC, config.avgWindowSec)
            .putInt(KEY_CAL_TRIM, config.calibrationTrimDb)
            .putString(KEY_RESPONSE_MODE, config.responseMode.name)
            .putBoolean(KEY_PERSISTENT_NOTIF, config.persistentNotificationEnabled)
            .putInt(KEY_COOLDOWN_SEC, config.alertCooldownSec)
            .putBoolean(KEY_VIBRATE, config.vibrateOnAlert)
            .putBoolean(KEY_KEEP_AWAKE, config.keepScreenAwake)
            .putBoolean(KEY_AUTO_FLOATING, config.autoStartFloating)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "av_sonometer_config_v1"
        private const val KEY_LOW_DB = "lowThresholdDb"
        private const val KEY_HIGH_DB = "highThresholdDb"
        private const val KEY_AVG_WINDOW_SEC = "avgWindowSec"
        private const val KEY_CAL_TRIM = "calibrationTrimDb"
        private const val KEY_RESPONSE_MODE = "responseMode"
        private const val KEY_PERSISTENT_NOTIF = "persistentNotificationEnabled"
        private const val KEY_COOLDOWN_SEC = "alertCooldownSec"
        private const val KEY_VIBRATE = "vibrateOnAlert"
        private const val KEY_KEEP_AWAKE = "keepScreenAwake"
        private const val KEY_AUTO_FLOATING = "autoStartFloating"
    }
}
