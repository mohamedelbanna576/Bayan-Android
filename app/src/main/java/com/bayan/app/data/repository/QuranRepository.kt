package com.bayan.app.data.repository

import com.bayan.app.data.api.QuranApiService
import com.bayan.app.data.db.QuranDao
import com.bayan.app.data.model.*
import java.text.Collator
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

// Popular reciters - verified identifiers from alquran.cloud API (/edition?format=audio).
// Unknown identifiers returned by the API are still surfaced (see getAudioEditions below),
// so this list only pins the curated ones at the top with correct Arabic display names.
private val POPULAR_RECITERS = listOf(
    QuranEdition("ar.alafasy",             "ar", "مشاري العفاسي",                 "Mishary Alafasy",              "audio", "versebyverse"),
    QuranEdition("ar.abdulbasitmurattal",  "ar", "عبد الباسط عبد الصمد (المرتل)", "Abdul Basit (Murattal)",       "audio", "versebyverse"),
    QuranEdition("ar.abdullahbasfar",      "ar", "عبد الله بصفر",                "Abdullah Basfar",              "audio", "versebyverse"),
    QuranEdition("ar.abdurrahmaansudais",  "ar", "عبد الرحمن السديس",             "Abdurrahmaan As-Sudais",       "audio", "versebyverse"),
    QuranEdition("ar.abdulsamad",          "ar", "عبد الباسط عبد الصمد",           "Abdul Basit Abdus-Samad",      "audio", "versebyverse"),
    QuranEdition("ar.ahmedajamy",          "ar", "أحمد العجمي",                   "Ahmed Al-Ajamy",               "audio", "versebyverse"),
    QuranEdition("ar.aymanswoaid",         "ar", "أيمن سويد",                     "Ayman Sowaid",                 "audio", "versebyverse"),
    QuranEdition("ar.hanirifai",           "ar", "هاني الرفاعي",                  "Hani Ar-Rifai",                "audio", "versebyverse"),
    QuranEdition("ar.hudhaify",            "ar", "علي الحذيفي",                   "Ali Al-Hudhaify",              "audio", "versebyverse"),
    QuranEdition("ar.husary",              "ar", "محمود خليل الحصري",             "Mahmoud Khalil Al-Husary",     "audio", "versebyverse"),
    QuranEdition("ar.husarymujawwad",      "ar", "محمود خليل الحصري (المجود)",    "Al-Husary (Mujawwad)",         "audio", "versebyverse"),
    QuranEdition("ar.ibrahimakhbar",       "ar", "إبراهيم الأخضر",                "Ibrahim Al-Akhdar",            "audio", "versebyverse"),
    QuranEdition("ar.mahermuaiqly",        "ar", "ماهر المعيقلي",                 "Maher Al Muaiqly",             "audio", "versebyverse"),
    QuranEdition("ar.minshawi",            "ar", "محمد صديق المنشاوي",            "Al-Minshawy",                  "audio", "versebyverse"),
    QuranEdition("ar.minshawimujawwad",    "ar", "محمد صديق المنشاوي (المجود)",   "Al-Minshawy (Mujawwad)",       "audio", "versebyverse"),
    QuranEdition("ar.muhammadayyoub",      "ar", "محمد أيوب",                     "Muhammad Ayyub",               "audio", "versebyverse"),
    QuranEdition("ar.muhammadjibreel",     "ar", "محمد جبريل",                   "Muhammad Jibreel",             "audio", "versebyverse"),
    QuranEdition("ar.parhizgar",           "ar", "شهريار برهيزكار",               "Shahriar Parhizgar",           "audio", "versebyverse"),
    QuranEdition("ar.saoodshuraym",        "ar", "سعود الشريم",                  "Saud Ash-Shuraym",             "audio", "versebyverse"),
    QuranEdition("ar.shaatree",            "ar", "أبو بكر الشاطري",               "Abu Bakr Ash-Shaatree",        "audio", "versebyverse"),
)

@Singleton
class QuranRepository @Inject constructor(
    private val api: QuranApiService,
    private val dao: QuranDao,
) {
    suspend fun getAllSurahs(): List<SurahInfo> {
        val cached = dao.getAllSurahs()
        if (cached.isNotEmpty()) return cached.map { it.toInfo() }
        val remote = api.getAllSurahs().data
        dao.insertSurahs(remote.map { it.toEntity() })
        return remote
    }

    suspend fun getSurahArabic(id: Int): SurahDetail {
        val cached = dao.getAyahs(id, "quran-uthmani")
        if (cached.isNotEmpty()) {
            val surahs = dao.getAllSurahs()
            val info = surahs.firstOrNull { it.number == id }
            return SurahDetail(
                number        = id,
                name          = info?.name ?: "",
                englishName   = info?.englishName ?: "",
                numberOfAyahs = cached.size,
                ayahs         = cached.map { AyahData(it.number, it.numberInSurah, it.text) },
            )
        }
        val remote = api.getSurahArabic(id).data
        dao.insertAyahs(remote.ayahs.map { it.toEntity(id, "quran-uthmani") })
        return remote
    }

    suspend fun getSurahEnglish(id: Int): List<AyahData> {
        val cached = dao.getAyahs(id, "en.sahih")
        if (cached.isNotEmpty()) return cached.map { AyahData(it.number, it.numberInSurah, it.text) }
        val remote = api.getSurahEnglish(id).data.ayahs
        dao.insertAyahs(remote.map { it.toEntity(id, "en.sahih") })
        return remote
    }

    suspend fun getSurahTafsir(id: Int): List<AyahData> {
        return getSurahTafsir(id, "ar.muyassar")
    }

    suspend fun getSurahTafsir(id: Int, edition: String): List<AyahData> {
        val cached = dao.getAyahs(id, edition)
        if (cached.isNotEmpty()) return cached.map { AyahData(it.number, it.numberInSurah, it.text) }
        val remote = api.getSurahByEdition(id, edition).data.ayahs
        dao.insertAyahs(remote.map { it.toEntity(id, edition) })
        return remote
    }

    suspend fun getAudioEditions(): List<QuranEdition> {
        val apiEditions = try {
            api.getEditions(format = "audio", language = "ar").data
        } catch (_: Exception) {
            emptyList()
        }
        val apiUnique = apiEditions.uniqueReciters()
        val apiByIdentifier = apiUnique.associateBy { it.identifier }
        val preferred = POPULAR_RECITERS.mapNotNull { popular ->
            apiByIdentifier[popular.identifier]?.copy(name = popular.name, englishName = popular.englishName)
        }
        val preferredIdentifiers = preferred.map { it.identifier }.toSet()
        val remaining = apiUnique.filterNot { it.identifier in preferredIdentifiers }.sortedByArabicName()
        return (preferred + remaining).uniqueReciters()
    }

    suspend fun getTafsirEditions(): List<QuranEdition> {
        return api.getEditions(type = "tafsir", language = "ar").data.sortedByArabicName()
    }

    suspend fun getSurahAudio(id: Int, edition: String): SurahDetail {
        return api.getSurahByEdition(id, edition).data
    }
}

private fun SurahEntity.toInfo() = SurahInfo(number, name, englishName, englishNameTranslation, numberOfAyahs, revelationType)
private fun SurahInfo.toEntity() = SurahEntity(number, name, englishName, englishNameTranslation, numberOfAyahs, revelationType)
private fun AyahData.toEntity(surahNumber: Int, edition: String) = AyahEntity(surahNumber, edition, numberInSurah, number, text)
private fun List<QuranEdition>.uniqueReciters(): List<QuranEdition> {
    val ids = mutableSetOf<String>()
    val normalizedNames = mutableSetOf<String>()
    return filter { it.identifier.isNotBlank() && it.name.isNotBlank() && it.format == "audio" }
        .filter { edition ->
            val normalizedName = edition.name.normalizedReciterName()
            ids.add(edition.identifier) && normalizedNames.add(normalizedName)
        }
}

// Normalize reciter name for deduplication (remove diacritics, spaces, and common suffixes)
private fun String.normalizedReciterName(): String {
    return this
        .replace(Regex("[ًٌٍَُِّْ\\s()\\[\\]-]+"), "")
        .replace(Regex("(المرتل|المجود|جودةعالية|2|HQ)$"), "")
        .replace(Regex("^(أحمد|محمد|عبدالله|عبدالرحمن|عبدالعزيز)"), "")
        .lowercase(Locale.ROOT)
}

private fun List<QuranEdition>.sortedByArabicName(): List<QuranEdition> {
    val collator = Collator.getInstance(Locale("ar"))
    return filter { it.identifier.isNotBlank() && it.name.isNotBlank() }
        .sortedWith(compareBy(collator) { it.name })
}
