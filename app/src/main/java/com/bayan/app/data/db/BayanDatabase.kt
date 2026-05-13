package com.bayan.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.bayan.app.data.model.AyahEntity
import com.bayan.app.data.model.SurahEntity

@Database(
    entities = [SurahEntity::class, AyahEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class BayanDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao
}
