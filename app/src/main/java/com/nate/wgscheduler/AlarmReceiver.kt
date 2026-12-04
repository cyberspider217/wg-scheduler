package com.nate.wgscheduler

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat

/**
 * Receives alarm broadcasts and sends the appropriate WireGuard intent.
 * After firing, reschedules itself for the next day (self-rescheduling pattern).
 *
 * Requires WireGuard to be set to "Unrestricted" battery mode so it can
 * start its VpnService from the background.
 */
class AlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "WGScheduler"
        private const val CHANNEL_ID = "wg_schedule_channel"
        private const val NOTIFICATION_ID = 9001
    }

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = PrefsManager(context)
        if (!prefs.isEnabled || prefs.tunnelName.isBlank()) return

        val turnOn = intent.action == ScheduleManager.ACTION_TURN_ON
        val state = if (turnOn) "ON" else "OFF"

        Log.d(TAG, "AlarmReceiver: alarm fired, turning ${prefs.tunnelName} $state")

        // Acquire a wake lock so the CPU stays on long enough for WireGuard
        // to receive and process our broadcast
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "WGScheduler::AlarmReceiver"
        ).apply { acquire(10_000L) } // 10 seconds max

        try {
            // Send broadcast intent to WireGuard app
            sendWireGuardIntent(context, prefs.tunnelName, turnOn)

            // Show a brief notification
            showNotification(context, prefs.tunnelName, state)

            // Reschedule for tomorrow
            if (turnOn) {
                ScheduleManager.scheduleAlarm(
                    context, prefs.onHour, prefs.onMinute,
                    ScheduleManager.ACTION_TURN_ON, 1001
                )
            } else {
                ScheduleManager.scheduleAlarm(
                    context, prefs.offHour, prefs.offMinute,
                    ScheduleManager.ACTION_TURN_OFF, 1002
                )
            }
        } finally {
            // Release after a short delay to give WireGuard time to process
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                if (wakeLock.isHeld) wakeLock.release()
            }, 5_000L)
        }
    }

    private fun sendWireGuardIntent(context: Context, tunnelName: String, turnOn: Boolean) {
        val action = if (turnOn) {
            "com.wireguard.android.action.SET_TUNNEL_UP"
        } else {
            "com.wireguard.android.action.SET_TUNNEL_DOWN"
        }

        val wgIntent = Intent().apply {
            this.action = action
            component = ComponentName(
                "com.wireguard.android",
                "com.wireguard.android.model.TunnelManager\$IntentReceiver"
            )
            putExtra("tunnel", tunnelName)
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        }
        context.sendBroadcast(wgIntent)
        Log.d(TAG, "AlarmReceiver: sent $action broadcast for tunnel=$tunnelName")
    }

    private fun showNotification(context: Context, tunnelName: String, state: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            CHANNEL_ID,
            "WireGuard Schedule",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Notifications when WireGuard is toggled by schedule"
        }
        manager.createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("WG Scheduler")
            .setContentText("$tunnelName turned $state")
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }
}
