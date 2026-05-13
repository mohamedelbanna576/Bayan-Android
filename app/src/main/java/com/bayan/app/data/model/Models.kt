package com.bayan.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

// ── Quran ──────────────────────────────────────────────────────────────────

data class SurahListResponse(
    val code: Int,
    val data: List<SurahInfo>,
)

data class SurahInfo(
    val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String,
    val numberOfAyahs: Int,
    val revelationType: String,
)

data class SurahDetailResponse(
    val code: Int,
    val data: SurahDetail,
)

data class SurahDetail(
    val number: Int,
    val name: String,
    val englishName: String,
    val numberOfAyahs: Int,
    val ayahs: List<AyahData>,
)

data class AyahData(
    val number: Int,
    val numberInSurah: Int,
    val text: String,
    val audio: String? = null,
)

data class EditionListResponse(
    val code: Int,
    val data: List<QuranEdition>,
)

data class QuranEdition(
    val identifier: String,
    val language: String,
    val name: String,
    val englishName: String,
    val format: String,
    val type: String,
    val direction: String? = null,
)

// ── Room cache ─────────────────────────────────────────────────────────────

@Entity(tableName = "surah_list")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String,
    val numberOfAyahs: Int,
    val revelationType: String,
)

@Entity(tableName = "ayahs", primaryKeys = ["surahNumber", "edition", "numberInSurah"])
data class AyahEntity(
    val surahNumber: Int,
    val edition: String,
    val numberInSurah: Int,
    val number: Int,
    val text: String,
)

// ── Prayer Times ───────────────────────────────────────────────────────────

data class PrayerTimingsResponse(
    val code: Int,
    val data: PrayerData,
)

data class PrayerData(
    val timings: PrayerTimings,
    val date: PrayerDateInfo? = null,
)

data class PrayerDateInfo(
    val readable: String? = null,
    val hijri: HijriDateInfo? = null,
)

data class HijriDateInfo(
    val day: String? = null,
    val month: HijriMonthInfo? = null,
    val year: String? = null,
)

data class HijriMonthInfo(
    val number: Int? = null,
    val en: String? = null,
    val ar: String? = null,
)

data class PrayerTimings(
    @SerializedName("Fajr")    val fajr: String,
    @SerializedName("Sunrise") val sunrise: String = "",
    @SerializedName("Dhuhr")   val dhuhr: String,
    @SerializedName("Asr")     val asr: String,
    @SerializedName("Maghrib") val maghrib: String,
    @SerializedName("Isha")    val isha: String,
    @SerializedName("Imsak")   val imsak: String = "",
)

data class PrayerEntry(
    val key: String,
    val arabicName: String,
    val time: String,       // 12h formatted for display (e.g. "4:32 AM")
    val rawTime: String,    // 24h "HH:mm" for alarm scheduling (e.g. "04:32")
    val isNext: Boolean = false,
)

// ── Radio ──────────────────────────────────────────────────────────────────

data class RadioStation(
    val id: Int,
    val name: String,
    val url: String,
)

data class RadioStationsResponse(
    val radios: List<RadioStation>,
)

// ── Adhkar ────────────────────────────────────────────────────────────────

data class Dhikr(
    val id: Int,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val virtue: String,
    val repeatCount: Int,
)

// ── Reciters ──────────────────────────────────────────────────────────────

data class Reciter(
    val id: String,
    val name: String,
    val arabicName: String,
    val folder: String,
)
