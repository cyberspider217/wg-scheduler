package com.nate.wgscheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Re-registers alarms after a device reboot.
 * AlarmManager alarms don't survive reboots, so we need this.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ScheduleManager.scheduleAll(context)
        }
    }
}
