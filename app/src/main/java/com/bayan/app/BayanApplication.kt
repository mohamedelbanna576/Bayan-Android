package com.bayan.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class BayanApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val radioChannel = NotificationChannel(
                RADIO_CHANNEL_ID,
                "الإذاعة الإسلامية",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إشعارات تشغيل الإذاعة"
                setShowBadge(false)
            }
            val prayerChannel = NotificationChannel(
                PRAYER_CHANNEL_ID,
                "مواقيت الصلاة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تذكير بأوقات الصلاة"
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannels(listOf(radioChannel, prayerChannel))
        }
    }

    companion object {
        const val RADIO_CHANNEL_ID  = "bayan_radio"
        const val PRAYER_CHANNEL_ID = "bayan_prayer"
    }
}
