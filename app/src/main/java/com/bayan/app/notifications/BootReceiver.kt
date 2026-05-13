package com.bayan.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bayan.app.data.repository.PrayerRepository
import com.bayan.app.data.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

/**
 * Reschedules prayer alarms after device reboot.
 * Reads the saved prayer times + settings from DataStore.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var scheduler: PrayerNotificationScheduler
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var prayerRepository: PrayerRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != "android.intent.action.QUICKBOOT_POWERON") return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = settingsRepository.settings.firstOrNull() ?: return@launch
                if (!settings.prayerNotifications) return@launch
                val location = settingsRepository.getSavedPrayerLocation()
                val prayerTimes = if (location != null) {
                    runCatching {
                        val result = prayerRepository.getPrayerTimes(location.first, location.second, settings.calculationMethod)
                        result.prayers.associate { it.key to it.rawTime }
                    }.getOrNull().orEmpty()
                } else {
                    emptyMap()
                }.ifEmpty {
                    settingsRepository.getSavedPrayerTimes()
                }
                if (prayerTimes.isNotEmpty()) {
                    settingsRepository.savePrayerTimes(prayerTimes)
                    scheduler.schedulePrayers(prayerTimes, settings.notificationOffsetMinutes)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
