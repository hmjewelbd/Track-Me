package com.example.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.PrayerWaqt
import com.example.data.model.formatBengaliTime12h

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val waqtName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_WAQT_NAME) ?: return
        val waqtLabel = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_WAQT_LABEL) ?: waqtName
        val waqtTime = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_WAQT_TIME) ?: ""
        val waqt = PrayerWaqt.entries.firstOrNull { it.name == waqtName }

        showPrayerNotification(
            context = context,
            title = "আযান ও নামাজের সময় — $waqtLabel",
            body = "এখন $waqtLabel ওয়াক্তের সময় (${formatBengaliTime12h(waqtTime)})। সময়মতো নামাজ আদায় করুন।",
            notificationId = waqt?.requestCode ?: 1099
        )

        // Reschedule for next day automatically
        if (waqt != null && waqtTime.contains(":")) {
            PrayerAlarmScheduler.scheduleSingle(context, waqt, waqtTime)
        }
    }

    companion object {
        const val CHANNEL_ID = "doinondin_prayer_azan_channel"

        fun showPrayerNotification(
            context: Context,
            title: String,
            body: String,
            notificationId: Int
        ) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val audioAttr = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "নামাজ ও আযান অ্যালার্ট",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "প্রতিদিনের পাঁচ ওয়াক্ত নামাজ ও আযানের রিমাইন্ডার"
                    enableVibration(true)
                    setSound(soundUri, audioAttr)
                }
                nm.createNotificationChannel(channel)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            nm.notify(notificationId, notification)
        }
    }
}
