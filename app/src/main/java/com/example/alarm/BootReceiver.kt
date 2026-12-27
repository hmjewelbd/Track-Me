package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val cached = AppPreferences(context.applicationContext).readCachedPrayerSchedule()
                PrayerAlarmScheduler.scheduleFromTimes(
                    context = context.applicationContext,
                    times = cached.times,
                    alarms = cached.alarms
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
