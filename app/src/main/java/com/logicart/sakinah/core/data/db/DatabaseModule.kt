package com.logicart.sakinah.core.data.db

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `custom_adhkar` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `arabicText` TEXT NOT NULL,
                    `targetCount` INTEGER NOT NULL,
                    `note` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `fasting_log` (
                    `date` TEXT NOT NULL,
                    `hijriDate` TEXT NOT NULL,
                    `hijriYear` INTEGER NOT NULL,
                    `hijriMonth` INTEGER NOT NULL,
                    `type` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `loggedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`date`, `type`)
                )
                """.trimIndent()
            )
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SakinahDatabase =
        Room.databaseBuilder(context, SakinahDatabase::class.java, "sakinah.db")
            .addMigrations(MIGRATION_2_3)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideAthkarProgressDao(db: SakinahDatabase): AthkarProgressDao =
        db.athkarProgressDao()

    @Provides
    fun provideQuranBookmarkDao(db: SakinahDatabase): QuranBookmarkDao =
        db.quranBookmarkDao()

    @Provides
    fun provideCustomDhikrDao(db: SakinahDatabase): CustomDhikrDao =
        db.customDhikrDao()

    @Provides
    fun provideFastingLogDao(db: SakinahDatabase): FastingLogDao =
        db.fastingLogDao()
}
