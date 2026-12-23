package com.logicart.sakinah.core.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranBookmarkDao {
    @Query("SELECT * FROM quran_bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<QuranBookmarkEntity>>

    @Query("SELECT * FROM quran_bookmarks WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber LIMIT 1")
    suspend fun find(surahNumber: Int, ayahNumber: Int): QuranBookmarkEntity?

    @Query("SELECT * FROM quran_bookmarks WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber LIMIT 1")
    fun observeAt(surahNumber: Int, ayahNumber: Int): Flow<QuranBookmarkEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: QuranBookmarkEntity): Long

    @Delete
    suspend fun delete(entity: QuranBookmarkEntity)

    @Query("DELETE FROM quran_bookmarks WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun deleteAt(surahNumber: Int, ayahNumber: Int)

    @Query("DELETE FROM quran_bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)
}
