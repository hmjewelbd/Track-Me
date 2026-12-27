package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.model.PrayerLog
import com.example.data.model.PrayerWaqt
import java.util.Calendar

object PrayerAlarmScheduler {
    const val EXTRA_WAQT_NAME = "extra_waqt_name"
    const val EXTRA_WAQT_LABEL = "extra_waqt_label"
    const val EXTRA_WAQT_TIME = "extra_waqt_time"

    fun scheduleAll(context: Context, log: PrayerLog) {
        PrayerWaqt.entries.forEach { waqt ->
            if (log.alarmFor(waqt)) {
                scheduleSingle(context, waqt, log.timeFor(waqt))
            } else {
                cancelSingle(context, waqt)
            }
        }
    }

    fun scheduleFromTimes(
        context: Context,
        times: Map<PrayerWaqt, String>,
        alarms: Map<PrayerWaqt, Boolean>
    ) {
        PrayerWaqt.entries.forEach { waqt ->
            if (alarms[waqt] == true) {
                times[waqt]?.let { scheduleSingle(context, waqt, it) }
            } else {
                cancelSingle(context, waqt)
            }
        }
    }

    fun scheduleSingle(context: Context, waqt: PrayerWaqt, hhmm: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val parts = hhmm.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return

        val triggerCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_WAQT_NAME, waqt.name)
            putExtra(EXTRA_WAQT_LABEL, waqt.labelBn)
            putExtra(EXTRA_WAQT_TIME, hhmm)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            waqt.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else true

            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerCal.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerCal.timeInMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.w("PrayerAlarm", "Exact alarm permission unavailable, falling back: ${e.message}")
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerCal.timeInMillis,
                pendingIntent
            )
        }
    }

    fun cancelSingle(context: Context, waqt: PrayerWaqt) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PrayerAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            waqt.requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
