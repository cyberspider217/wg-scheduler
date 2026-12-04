package com.nate.wgscheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

/**
 * Manages exact alarms for WireGuard on/off scheduling.
 *
 * Uses setExactAndAllowWhileIdle so alarms fire even in Doze mode.
 * Each alarm reschedules itself for the next day when it fires (see AlarmReceiver).
 */
object ScheduleManager {

    const val ACTION_TURN_ON = "com.nate.wgscheduler.TURN_ON"
    const val ACTION_TURN_OFF = "com.nate.wgscheduler.TURN_OFF"
    private const val REQUEST_ON = 1001
    private const val REQUEST_OFF = 1002

    /**
     * Schedule both ON and OFF alarms based on saved preferences.
     * Safe to call repeatedly — replaces any existing alarms.
     */
    fun scheduleAll(context: Context) {
        val prefs = PrefsManager(context)
        if (!prefs.isEnabled || prefs.tunnelName.isBlank()) return

        scheduleAlarm(context, prefs.onHour, prefs.onMinute, ACTION_TURN_ON, REQUEST_ON)
        scheduleAlarm(context, prefs.offHour, prefs.offMinute, ACTION_TURN_OFF, REQUEST_OFF)
    }

    /**
     * Schedule a single exact alarm for the next occurrence of the given time.
     */
    fun scheduleAlarm(
        context: Context,
        hour: Int,
        minute: Int,
        action: String,
        requestCode: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Calculate next occurrence of this time
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            // If this time already passed today, schedule for tomorrow
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Use exact alarm that works in Doze mode
        if (alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }

    /**
     * Cancel all scheduled alarms.
     */
    fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        listOf(ACTION_TURN_ON to REQUEST_ON, ACTION_TURN_OFF to REQUEST_OFF).forEach { (action, code) ->
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                this.action = action
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context, code, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        }
    }
}
