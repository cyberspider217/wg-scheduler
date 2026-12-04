package com.nate.wgscheduler

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Thin wrapper around SharedPreferences for schedule persistence.
 * Stores tunnel name, on/off times (as hour+minute), and enabled state.
 */
class PrefsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("wg_schedule", Context.MODE_PRIVATE)

    var tunnelName: String
        get() = prefs.getString(KEY_TUNNEL, "") ?: ""
        set(value) = prefs.edit { putString(KEY_TUNNEL, value) }

    var onHour: Int
        get() = prefs.getInt(KEY_ON_HOUR, 7)
        set(value) = prefs.edit { putInt(KEY_ON_HOUR, value) }

    var onMinute: Int
        get() = prefs.getInt(KEY_ON_MINUTE, 0)
        set(value) = prefs.edit { putInt(KEY_ON_MINUTE, value) }

    var offHour: Int
        get() = prefs.getInt(KEY_OFF_HOUR, 23)
        set(value) = prefs.edit { putInt(KEY_OFF_HOUR, value) }

    var offMinute: Int
        get() = prefs.getInt(KEY_OFF_MINUTE, 0)
        set(value) = prefs.edit { putInt(KEY_OFF_MINUTE, value) }

    var isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit { putBoolean(KEY_ENABLED, value) }

    companion object {
        private const val KEY_TUNNEL = "tunnel_name"
        private const val KEY_ON_HOUR = "on_hour"
        private const val KEY_ON_MINUTE = "on_minute"
        private const val KEY_OFF_HOUR = "off_hour"
        private const val KEY_OFF_MINUTE = "off_minute"
        private const val KEY_ENABLED = "enabled"
    }
}
