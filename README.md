# بيان — Bayan Islamic Companion
### Native Android · Kotlin · Jetpack Compose

A production-ready native Android port of the Bayan Islamic app. Open this folder directly in Android Studio and sync Gradle to get started.

---

## Quick Start

1. **Open in Android Studio** — File → Open → select this `bayan-android/` folder.
2. **Let Gradle sync** — all dependencies download automatically.
3. **Add fonts** (see section below).
4. **Run** on a device or emulator (API 26+).

---

## Required: Font Files

Download these files from Google Fonts and place them in `app/src/main/res/font/`:

| Filename | Download |
|---|---|
| `tajawal_regular.ttf` | [Tajawal – Regular 400](https://fonts.google.com/specimen/Tajawal) |
| `tajawal_bold.ttf` | Same page, Bold 700 |
| `scheherazade_new_regular.ttf` | [Scheherazade New – Regular 400](https://fonts.google.com/specimen/Scheherazade+New) |
| `scheherazade_new_bold.ttf` | Same page, Bold 700 |

> Filenames must be all lowercase with underscores — they match the `font_family` declarations in `Type.kt`.

---

## Features

| Tab | Feature |
|---|---|
| **الرئيسية** Home | Live prayer times via GPS (aladhan.com), next-prayer highlight, daily verse |
| **القرآن** Quran | Full Arabic Quran, per-ayah audio playback, full-surah continuous play, adjustable font size |
| **التفسير** Tafsir | Al-Muyassar tafsir for every surah |
| **الإذاعة** Radio | 10 Islamic radio stations, ExoPlayer foreground service with notification |
| **الأذكار** Adhkar | Morning & evening adhkar with per-card tap counters |
| **التسبيح** Tasbeeh | Digital tasbih counter — haptic feedback, 33/99/100 targets, animated ring |
| **القبلة** Qibla | Live compass needle pointing to Mecca — magnetometer + GPS, animated with spring physics, distance display |

---

## Prayer Time Notifications

Turn on **إشعارات الصلاة** in the Settings tab. The system:

1. Requests `POST_NOTIFICATIONS` permission at runtime (Android 13+) via the system dialog.
   If denied, the app shows a dialog with a direct link to app system settings.
2. Schedules exact `AlarmManager` alarms for all five daily prayers (`setExactAndAllowWhileIdle`).
3. Fires a high-priority Arabic notification at the configured offset — at prayer time, or 5/10/15 minutes before.
4. Persists prayer times in DataStore; a `BootReceiver` reschedules alarms automatically after device reboot.

> **Android 12 note:** `SCHEDULE_EXACT_ALARM` is declared in the manifest and auto-granted on API 31.
> On API 33+ it may require Settings → Special App Access → Alarms & Reminders.

---

## Project Structure

```
app/src/main/java/com/bayan/app/
├── BayanApplication.kt          Hilt entry point + notification channels
├── MainActivity.kt              Single activity, Compose host
├── data/
│   ├── api/                     Retrofit interfaces (Quran, Prayer)
│   ├── db/                      Room database + DAO (offline Quran cache)
│   ├── model/Models.kt          All data classes
│   └── repository/              QuranRepository, PrayerRepository, SettingsRepository
├── di/AppModule.kt              Hilt bindings (Retrofit, Room, DataStore)
├── notifications/
│   ├── PrayerNotificationScheduler.kt   AlarmManager scheduling
│   ├── PrayerAlarmReceiver.kt           BroadcastReceiver → shows notification
│   └── BootReceiver.kt                  Reschedules alarms after reboot
├── service/RadioService.kt      ExoPlayer foreground service
└── ui/
    ├── navigation/BayanNavigation.kt    6-tab bottom nav + stack routes
    ├── screens/                         home, quran, tafsir, radio, adhkar, tasbeeh, settings
    └── theme/                           Color, Type, Theme
```

---

## Tech Stack

| Layer | Library |
|---|---|
| UI | Jetpack Compose + Material3 |
| DI | Hilt 2.51.1 |
| Navigation | Navigation Compose |
| Networking | Retrofit 2.11.0 + Gson |
| Local DB | Room 2.6.1 |
| Preferences | DataStore 1.1.1 |
| Audio (Radio) | Media3 ExoPlayer 1.3.1 |
| Audio (Quran) | Android MediaPlayer |
| Location | Play Services Location |
| Notifications | AlarmManager + NotificationCompat |

---

## APIs

| Service | Endpoint |
|---|---|
| Quran text + tafsir | `https://api.alquran.cloud/v1/` |
| Prayer times | `https://api.aladhan.com/v1/timings/{date}` |
| Ayah audio CDN | `https://everyayah.com/data/{folder}/{surah}{ayah}.mp3` |

All APIs are free — no key required.

---

## Color Palette

| Token | Hex |
|---|---|
| Background | `#F4F1EA` |
| Primary (dark green) | `#3C4B43` |
| Accent (gold) | `#D4B886` |
| Secondary | `#EBE5D5` |
| Card | `#FFFFFF` |
| Muted foreground | `#7A8E84` |
| Border | `#E0D9C8` |

---

## Permissions

| Permission | Purpose |
|---|---|
| `ACCESS_FINE_LOCATION` | GPS for prayer times |
| `INTERNET` | API calls + audio CDN |
| `FOREGROUND_SERVICE` | Radio background playback |
| `POST_NOTIFICATIONS` | Prayer time reminders |
| `SCHEDULE_EXACT_ALARM` | On-time prayer alarms |
| `RECEIVE_BOOT_COMPLETED` | Reschedule alarms after reboot |
| `VIBRATE` | Tasbeeh + Adhkar haptics |

---

## Build Requirements

- Android Studio Hedgehog (2023.1.1) or newer
- JDK 17+
- AGP 8.4.0 · Kotlin 2.0.0
- minSdk 26 (Android 8) · targetSdk 35 (Android 15)
