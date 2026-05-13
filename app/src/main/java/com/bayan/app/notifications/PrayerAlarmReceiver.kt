package com.bayan.app.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.bayan.app.BayanApplication
import com.bayan.app.MainActivity
import com.bayan.app.R
import com.bayan.app.data.repository.PrayerRepository
import com.bayan.app.data.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class PrayerAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var scheduler: PrayerNotificationScheduler
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var prayerRepository: PrayerRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PrayerNotificationScheduler.ACTION_PRAYER_ALARM) return

        val prayerArabic = intent.getStringExtra(PrayerNotificationScheduler.EXTRA_PRAYER_ARABIC) ?: "الصلاة"
        val prayerTime   = intent.getStringExtra(PrayerNotificationScheduler.EXTRA_PRAYER_TIME) ?: ""

        showNotification(context, prayerArabic, prayerTime)

        // After firing, immediately reschedule the same saved prayer times. The
        // scheduler bumps any past prayers to tomorrow, so alarms keep firing
        // indefinitely even if the user never reopens the app.
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = settingsRepository.settings.firstOrNull()
                if (settings?.prayerNotifications == true) {
                    val location = settingsRepository.getSavedPrayerLocation()
                    val times = if (location != null) {
                        runCatching {
                            val result = prayerRepository.getPrayerTimes(location.first, location.second, settings.calculationMethod)
                            result.prayers.associate { it.key to it.rawTime }
                        }.getOrNull().orEmpty()
                    } else {
                        emptyMap()
                    }.ifEmpty {
                        settingsRepository.getSavedPrayerTimes()
                    }
                    if (times.isNotEmpty()) {
                        settingsRepository.savePrayerTimes(times)
                        scheduler.schedulePrayers(times, settings.notificationOffsetMinutes)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun showNotification(context: Context, prayerName: String, time: String) {
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val timeLabel = if (time.isNotBlank()) " · ${to12Hour(time)}" else ""

        val notification = NotificationCompat.Builder(context, BayanApplication.PRAYER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("حان وقت $prayerName")
            .setContentText("حان وقت صلاة $prayerName$timeLabel")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("حان الآن وقت صلاة $prayerName. استعد للصلاة على وقتها."))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVibrate(longArrayOf(0, 300, 200, 300))
            .build()

        val nm = context.getSystemService(NotificationManager::class.java)
        // Use unique ID per prayer so multiple can coexist
        val notifId = PRAYER_NOTIF_IDS[prayerName] ?: 2000
        nm.notify(notifId, notification)
    }

    private fun to12Hour(time24: String): String {
        val clean = time24.trim().take(5)
        val parts = clean.split(":")
        if (parts.size < 2) return time24
        val hour = parts[0].toIntOrNull() ?: return time24
        val minute = parts[1].toIntOrNull() ?: return time24
        val isPm = hour >= 12
        val hour12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val suffix = if (isPm) "م" else "ص"
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, suffix)
    }

    companion object {
        private val PRAYER_NOTIF_IDS = mapOf(
            "الفجر"   to 2001,
            "الظهر"  to 2002,
            "العصر"   to 2003,
            "المغرب" to 2004,
            "العشاء"  to 2005,
        )
    }
}
