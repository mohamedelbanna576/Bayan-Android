package com.bayan.app.data.db

import androidx.room.*
import com.bayan.app.data.model.AyahEntity
import com.bayan.app.data.model.SurahEntity

@Dao
interface QuranDao {

    // Surah list
    @Query("SELECT * FROM surah_list ORDER BY number ASC")
    suspend fun getAllSurahs(): List<SurahEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Query("SELECT COUNT(*) FROM surah_list")
    suspend fun surahCount(): Int

    // Ayahs
    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber AND edition = :edition ORDER BY numberInSurah ASC")
    suspend fun getAyahs(surahNumber: Int, edition: String): List<AyahEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Query("SELECT COUNT(*) FROM ayahs WHERE surahNumber = :surahNumber AND edition = :edition")
    suspend fun ayahCount(surahNumber: Int, edition: String): Int

    @Query("DELETE FROM ayahs")
    suspend fun deleteAllAyahs()

    @Query("DELETE FROM surah_list")
    suspend fun deleteAllSurahs()
}
