package com.bayan.app.data.repository

import com.bayan.app.data.api.PrayerApiService
import com.bayan.app.data.model.PrayerEntry
import com.bayan.app.data.model.PrayerTimings
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

data class PrayerTimesResult(
    val prayers: List<PrayerEntry>,
    val sunrise: String,
    val imsak: String,
    val hijriDate: String,
    val gregorianDate: String,
)

@Singleton
class PrayerRepository @Inject constructor(
    private val api: PrayerApiService,
) {
    suspend fun getPrayerTimes(lat: Double, lng: Double, method: Int = 5): PrayerTimesResult {
        val date = SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date())
        val data = api.getTimings(date, lat, lng, method = method).data
        val timings = data.timings
        val prayers = buildEntries(timings)

        val sunrise = format12h(timings.sunrise.trim().take(5))
        val imsak = format12h(timings.imsak.trim().take(5))

        val hijri = data.date?.hijri
        val hijriDate = if (hijri != null) {
            "${hijri.day ?: ""} ${hijri.month?.ar ?: ""} ${hijri.year ?: ""}"
        } else ""

        val gregorianDate = data.date?.readable
            ?: SimpleDateFormat("dd MMMM yyyy", Locale.US).format(Date())

        return PrayerTimesResult(prayers, sunrise, imsak, hijriDate, gregorianDate)
    }

    private fun buildEntries(t: PrayerTimings): List<PrayerEntry> {
        val now = Calendar.getInstance()
        val curMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val rawPrayers = listOf(
            "Fajr"    to Pair("الفجر",    t.fajr),
            "Dhuhr"   to Pair("الظهر",   t.dhuhr),
            "Asr"     to Pair("العصر",    t.asr),
            "Maghrib" to Pair("المغرب",  t.maghrib),
            "Isha"    to Pair("العشاء",   t.isha),
        )
        var nextFound = false
        return rawPrayers.map { (key, pair) ->
            val (arabic, raw) = pair
            // raw may include timezone suffix like "04:32 (EET)", take first 5 chars "HH:mm"
            val cleanRaw = raw.trim().take(5)
            val mins = timeToMinutes(cleanRaw)
            val isNext = !nextFound && curMin < mins
            if (isNext) nextFound = true
            PrayerEntry(key, arabic, format12h(cleanRaw), rawTime = cleanRaw, isNext)
        }.also { list ->
            if (!nextFound && list.isNotEmpty()) {
                return list.mapIndexed { i, e -> if (i == 0) e.copy(isNext = true) else e }
            }
        }
    }

    private fun timeToMinutes(time: String): Int {
        val parts = time.split(":")
        return (parts.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (parts.getOrNull(1)?.toIntOrNull() ?: 0)
    }

    private fun format12h(time: String): String {
        return try {
            val sdf24 = SimpleDateFormat("HH:mm", Locale.US)
            val sdf12 = SimpleDateFormat("h:mm", Locale("ar"))
            val hour24 = time.split(":")[0].toInt()
            val suffix = if (hour24 >= 12) " م" else " ص"
            sdf12.format(sdf24.parse(time)!!) + suffix
        } catch (e: Exception) { time }
    }
}
