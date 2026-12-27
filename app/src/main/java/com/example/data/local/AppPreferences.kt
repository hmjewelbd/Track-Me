package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DarkModePref
import com.example.data.model.PrayerWaqt
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.doinondinDataStore: DataStore<Preferences> by preferencesDataStore(name = "doinondin_prefs")

class AppPreferences(private val context: Context) {

    private object Keys {
        val DARK_MODE = stringPreferencesKey("dark_mode_pref")
        val PRAYER_CITY = stringPreferencesKey("prayer_city_name")
        val AUTO_PRAYER_TRACK = booleanPreferencesKey("auto_prayer_track")
        val LAST_AUTO_MARKED_WAQT = stringPreferencesKey("last_auto_marked_waqt")

        fun waqtTime(waqt: PrayerWaqt) = stringPreferencesKey("waqt_time_${waqt.name.lowercase()}")
        fun waqtAlarm(waqt: PrayerWaqt) = booleanPreferencesKey("waqt_alarm_${waqt.name.lowercase()}")
    }

    private val safeData: Flow<Preferences> = context.doinondinDataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val darkModeFlow: Flow<DarkModePref> = safeData.map { prefs ->
        DarkModePref.fromRaw(prefs[Keys.DARK_MODE])
    }

    suspend fun setDarkMode(pref: DarkModePref) {
        context.doinondinDataStore.edit { it[Keys.DARK_MODE] = pref.name }
    }

    suspend fun savePrayerScheduleCache(
        cityName: String,
        autoTrack: Boolean,
        times: Map<PrayerWaqt, String>,
        alarms: Map<PrayerWaqt, Boolean>
    ) {
        context.doinondinDataStore.edit { prefs ->
            prefs[Keys.PRAYER_CITY] = cityName
            prefs[Keys.AUTO_PRAYER_TRACK] = autoTrack
            PrayerWaqt.entries.forEach { waqt ->
                times[waqt]?.let { prefs[Keys.waqtTime(waqt)] = it }
                alarms[waqt]?.let { prefs[Keys.waqtAlarm(waqt)] = it }
            }
        }
    }

    suspend fun readCachedPrayerSchedule(): CachedPrayerSchedule {
        val prefs = safeData.first()
        val times = mapOf(
            PrayerWaqt.FAJR to (prefs[Keys.waqtTime(PrayerWaqt.FAJR)] ?: "05:18"),
            PrayerWaqt.DHUHR to (prefs[Keys.waqtTime(PrayerWaqt.DHUHR)] ?: "12:04"),
            PrayerWaqt.ASR to (prefs[Keys.waqtTime(PrayerWaqt.ASR)] ?: "15:44"),
            PrayerWaqt.MAGHRIB to (prefs[Keys.waqtTime(PrayerWaqt.MAGHRIB)] ?: "17:22"),
            PrayerWaqt.ISHA to (prefs[Keys.waqtTime(PrayerWaqt.ISHA)] ?: "18:43")
        )
        val alarms = PrayerWaqt.entries.associateWith { prefs[Keys.waqtAlarm(it)] ?: true }
        return CachedPrayerSchedule(
            cityName = prefs[Keys.PRAYER_CITY] ?: "ঢাকা",
            autoTrackEnabled = prefs[Keys.AUTO_PRAYER_TRACK] ?: true,
            times = times,
            alarms = alarms
        )
    }

    suspend fun setLastAutoMarked(marker: String) {
        context.doinondinDataStore.edit { it[Keys.LAST_AUTO_MARKED_WAQT] = marker }
    }

    suspend fun getLastAutoMarked(): String? =
        safeData.first()[Keys.LAST_AUTO_MARKED_WAQT]
}

data class CachedPrayerSchedule(
    val cityName: String,
    val autoTrackEnabled: Boolean,
    val times: Map<PrayerWaqt, String>,
    val alarms: Map<PrayerWaqt, Boolean>
)
