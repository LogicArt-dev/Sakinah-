package com.logicart.sakinah.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        AthkarProgressEntity::class,
        QuranBookmarkEntity::class,
        CustomDhikrEntity::class,
        FastingLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class SakinahDatabase : RoomDatabase() {
    abstract fun athkarProgressDao(): AthkarProgressDao
    abstract fun quranBookmarkDao(): QuranBookmarkDao
    abstract fun customDhikrDao(): CustomDhikrDao
    abstract fun fastingLogDao(): FastingLogDao
}
