package com.bayan.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bayan_settings")

data class AppSettings(
    val prayerNotifications: Boolean = false,
    val notificationOffsetMinutes: Int = 0,
    val calculationMethod: Int = 5,
    val defaultReciterId: String = "ar.alafasy",
    val quranFontSizeSp: Int = 22,
    val darkMode: Int = 0, // 0 = System, 1 = Light, 2 = Dark
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val PRAYER_NOTIF   = booleanPreferencesKey("prayer_notifications")
        val NOTIF_OFFSET   = intPreferencesKey("notification_offset")
        val CALC_METHOD    = intPreferencesKey("calculation_method")
        val RECITER_ID     = stringPreferencesKey("default_reciter_id")
        val QURAN_FONT_SP  = intPreferencesKey("quran_font_size")
        val DARK_MODE      = intPreferencesKey("dark_mode")
        val PRAYER_TIMES   = stringPreferencesKey("cached_prayer_times")
        val PRAYER_LAT     = doublePreferencesKey("cached_prayer_lat")
        val PRAYER_LNG     = doublePreferencesKey("cached_prayer_lng")
    }

    val settings: Flow<AppSettings> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            AppSettings(
                prayerNotifications       = prefs[Keys.PRAYER_NOTIF]  ?: false,
                notificationOffsetMinutes = prefs[Keys.NOTIF_OFFSET]   ?: 0,
                calculationMethod         = prefs[Keys.CALC_METHOD]    ?: 5,
                defaultReciterId          = prefs[Keys.RECITER_ID]     ?: "ar.alafasy",
                quranFontSizeSp           = prefs[Keys.QURAN_FONT_SP]  ?: 22,
                darkMode                  = prefs[Keys.DARK_MODE]      ?: 0,
            )
        }

    suspend fun update(block: suspend (MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }

    suspend fun setPrayerNotifications(v: Boolean) = update { it[Keys.PRAYER_NOTIF]  = v }
    suspend fun setNotificationOffset(v: Int)       = update { it[Keys.NOTIF_OFFSET]  = v }
    suspend fun setCalculationMethod(v: Int)         = update { it[Keys.CALC_METHOD]   = v }
    suspend fun setDefaultReciter(v: String)         = update { it[Keys.RECITER_ID]    = v }
    suspend fun setQuranFontSize(v: Int)             = update { it[Keys.QURAN_FONT_SP] = v }
    suspend fun setDarkMode(v: Int)                   = update { it[Keys.DARK_MODE]     = v }

    suspend fun savePrayerTimes(times: Map<String, String>) {
        val encoded = times.entries.joinToString(",") { "${it.key}=${it.value}" }
        update { it[Keys.PRAYER_TIMES] = encoded }
    }

    suspend fun getSavedPrayerTimes(): Map<String, String> {
        val encoded = context.dataStore.data.catch { emit(emptyPreferences()) }
            .firstOrNull()?.get(Keys.PRAYER_TIMES) ?: return emptyMap()
        return encoded.split(",")
            .mapNotNull { entry ->
                val idx = entry.indexOf('=')
                if (idx < 0) null else entry.substring(0, idx) to entry.substring(idx + 1)
            }.toMap()
    }

    suspend fun savePrayerLocation(lat: Double, lng: Double) {
        update {
            it[Keys.PRAYER_LAT] = lat
            it[Keys.PRAYER_LNG] = lng
        }
    }

    suspend fun getSavedPrayerLocation(): Pair<Double, Double>? {
        val prefs = context.dataStore.data.catch { emit(emptyPreferences()) }.firstOrNull() ?: return null
        val lat = prefs[Keys.PRAYER_LAT] ?: return null
        val lng = prefs[Keys.PRAYER_LNG] ?: return null
        return lat to lng
    }
}
