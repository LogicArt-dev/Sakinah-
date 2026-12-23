package com.logicart.sakinah.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [AthkarProgressEntity::class, QuranBookmarkEntity::class],
    version = 2,
    exportSchema = false
)
abstract class SakinahDatabase : RoomDatabase() {
    abstract fun athkarProgressDao(): AthkarProgressDao
    abstract fun quranBookmarkDao(): QuranBookmarkDao
}
