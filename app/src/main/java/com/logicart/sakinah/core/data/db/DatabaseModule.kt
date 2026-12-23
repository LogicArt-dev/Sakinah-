package com.logicart.sakinah.core.data.db

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SakinahDatabase =
        Room.databaseBuilder(context, SakinahDatabase::class.java, "sakinah.db")
            .fallbackToDestructiveMigration(dropAllTables = true) // NOTE: fallbackToDestructiveMigration used until proper migrations are added in v1.1. On DB version changes, users will lose data (acceptable for pre-1.1).
            .build()

    @Provides
    fun provideAthkarProgressDao(db: SakinahDatabase): AthkarProgressDao =
        db.athkarProgressDao()

    @Provides
    fun provideQuranBookmarkDao(db: SakinahDatabase): QuranBookmarkDao =
        db.quranBookmarkDao()
}
