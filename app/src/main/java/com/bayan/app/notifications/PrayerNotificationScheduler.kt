package com.bayan.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Schedules exact AlarmManager alarms for each prayer time.
 * Each alarm fires at prayerTime - offsetMinutes.
 * On Android 12+, if exact alarms are not permitted, falls back to inexact alarms.
 */
@Singleton
class PrayerNotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /** Whether exact alarms can be scheduled on this device (Android 12+). */
    val canScheduleExactAlarms: Boolean
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

    /**
     * Schedule alarms for today's prayers.
     * @param prayers map of prayer key → "HH:mm" time string (24h)
     * @param offsetMinutes minutes before prayer to fire the alarm (0, 5, 10, 15)
     */
    fun schedulePrayers(prayers: Map<String, String>, offsetMinutes: Int) {
        cancelAll()
        val now = System.currentTimeMillis()
        prayers.forEach { (key, timeStr) ->
            var triggerMs = prayerTimeToMillis(timeStr, offsetMinutes)
            // If this prayer's time has already passed today, schedule it for tomorrow
            // so alarms keep firing even if the user doesn't reopen the app.
            if (triggerMs <= now) {
                triggerMs = prayerTimeToMillis(timeStr, offsetMinutes, addDays = 1)
            }
            if (triggerMs > now) {
                scheduleAlarm(key, timeStr, triggerMs)
            }
        }
    }

    private fun scheduleAlarm(prayerKey: String, rawTime: String, triggerMs: Long) {
        val pendingIntent = buildPendingIntent(prayerKey, rawTime)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
            return
        }
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
    }

    fun cancelAll() {
        PRAYER_KEYS.forEach { key ->
            alarmManager.cancel(buildPendingIntent(key, ""))
        }
    }

    private fun buildPendingIntent(prayerKey: String, rawTime: String): PendingIntent {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = ACTION_PRAYER_ALARM
            putExtra(EXTRA_PRAYER_KEY, prayerKey)
            putExtra(EXTRA_PRAYER_TIME, rawTime)
            putExtra(EXTRA_PRAYER_ARABIC, ARABIC_NAMES[prayerKey] ?: prayerKey)
        }
        val requestCode = PRAYER_KEYS.indexOf(prayerKey).coerceAtLeast(0)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun prayerTimeToMillis(timeStr: String, offsetMinutes: Int, addDays: Int = 0): Long {
        // timeStr format: "HH:mm" (may have trailing chars like " (EDT)")
        val clean = timeStr.trim().take(5)
        val parts = clean.split(":")
        if (parts.size < 2) return 0L
        val hour = parts[0].toIntOrNull() ?: return 0L
        val minute = parts[1].toIntOrNull() ?: return 0L
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (addDays != 0) add(Calendar.DAY_OF_YEAR, addDays)
            add(Calendar.MINUTE, -offsetMinutes)
        }.timeInMillis
    }

    companion object {
        const val ACTION_PRAYER_ALARM  = "com.bayan.app.PRAYER_ALARM"
        const val EXTRA_PRAYER_KEY     = "prayer_key"
        const val EXTRA_PRAYER_TIME    = "prayer_time"
        const val EXTRA_PRAYER_ARABIC  = "prayer_arabic"

        val PRAYER_KEYS = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
        val ARABIC_NAMES = mapOf(
            "Fajr"    to "الفجر",
            "Dhuhr"   to "الظهر",
            "Asr"     to "العصر",
            "Maghrib" to "المغرب",
            "Isha"    to "العشاء",
        )
    }
}
