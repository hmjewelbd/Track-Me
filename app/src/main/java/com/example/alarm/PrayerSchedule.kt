package com.example.alarm

import com.example.data.model.PrayerLog
import com.example.data.model.PrayerWaqt
import java.util.Calendar

data class CityPrayerPreset(
    val cityNameBn: String,
    val fajr: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String
)

data class NextPrayerInfo(
    val waqt: PrayerWaqt,
    val timeHHmm: String,
    val remainingMillis: Long,
    val isTomorrow: Boolean
)

object PrayerSchedule {
    val bangladeshCities = listOf(
        CityPrayerPreset("ঢাকা", "05:18", "12:04", "15:44", "17:22", "18:43"),
        CityPrayerPreset("চট্টগ্রাম", "05:11", "11:58", "15:39", "17:17", "18:38"),
        CityPrayerPreset("সিলেট", "05:13", "11:57", "15:37", "17:14", "18:36"),
        CityPrayerPreset("রাজশাহী", "05:27", "12:12", "15:52", "17:29", "18:50"),
        CityPrayerPreset("খুলনা", "05:20", "12:08", "15:50", "17:29", "18:49"),
        CityPrayerPreset("বরিশাল", "05:17", "12:04", "15:46", "17:24", "18:45"),
        CityPrayerPreset("রংপুর", "05:26", "12:09", "15:47", "17:23", "18:45"),
        CityPrayerPreset("ময়মনসিংহ", "05:19", "12:03", "15:42", "17:19", "18:41")
    )

    fun presetForCity(name: String): CityPrayerPreset =
        bangladeshCities.firstOrNull { it.cityNameBn == name } ?: bangladeshCities.first()

    fun parseMinutes(hhmm: String): Int {
        val parts = hhmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    fun calculateNextPrayer(log: PrayerLog, nowMillis: Long = System.currentTimeMillis()): NextPrayerInfo {
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val ordered = PrayerWaqt.entries.map { waqt ->
            val timeStr = log.timeFor(waqt)
            val targetCal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                val parts = timeStr.split(":")
                set(Calendar.HOUR_OF_DAY, parts.getOrNull(0)?.toIntOrNull() ?: 0)
                set(Calendar.MINUTE, parts.getOrNull(1)?.toIntOrNull() ?: 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            Triple(waqt, timeStr, targetCal.timeInMillis)
        }

        val upcoming = ordered.firstOrNull { it.third > nowMillis }
        return if (upcoming != null) {
            NextPrayerInfo(
                waqt = upcoming.first,
                timeHHmm = upcoming.second,
                remainingMillis = upcoming.third - nowMillis,
                isTomorrow = false
            )
        } else {
            val fajrStr = log.timeFor(PrayerWaqt.FAJR)
            val tomorrowFajr = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, 1)
                val parts = fajrStr.split(":")
                set(Calendar.HOUR_OF_DAY, parts.getOrNull(0)?.toIntOrNull() ?: 5)
                set(Calendar.MINUTE, parts.getOrNull(1)?.toIntOrNull() ?: 18)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            NextPrayerInfo(
                waqt = PrayerWaqt.FAJR,
                timeHHmm = fajrStr,
                remainingMillis = (tomorrowFajr - nowMillis).coerceAtLeast(0L),
                isTomorrow = true
            )
        }
    }

    /**
     * Returns waqts whose time window has ended today (for automatic end-of-waqt tracker update).
     */
    fun endedWaqtsToday(log: PrayerLog, nowMillis: Long = System.currentTimeMillis()): List<PrayerWaqt> {
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        val ended = mutableListOf<PrayerWaqt>()
        if (nowMin >= parseMinutes(log.dhuhrTime)) ended.add(PrayerWaqt.FAJR)
        if (nowMin >= parseMinutes(log.asrTime)) ended.add(PrayerWaqt.DHUHR)
        if (nowMin >= parseMinutes(log.maghribTime)) ended.add(PrayerWaqt.ASR)
        if (nowMin >= parseMinutes(log.ishaTime)) ended.add(PrayerWaqt.MAGHRIB)
        // Isha ends late at night (23:55)
        if (nowMin >= 23 * 60 + 55) ended.add(PrayerWaqt.ISHA)
        return ended
    }

    fun formatCountdown(millis: Long): String {
        val totalSec = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600
        val minutes = (totalSec % 3600) / 60
        val seconds = totalSec % 60
        return String.format("%02d:%02d:%02d", hours, minutes, seconds)
    }
}
