package com.logicart.sakinah.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AthkarProgressDao {
    @Query("SELECT * FROM athkar_progress WHERE categoryId = :categoryId")
    fun observeByCategory(categoryId: String): Flow<List<AthkarProgressEntity>>

    @Query("SELECT * FROM athkar_progress WHERE categoryId = :categoryId AND itemId = :itemId LIMIT 1")
    suspend fun getOne(categoryId: String, itemId: String): AthkarProgressEntity?

    @Query("SELECT * FROM athkar_progress")
    fun observeAll(): Flow<List<AthkarProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AthkarProgressEntity)

    @Query("DELETE FROM athkar_progress WHERE categoryId = :categoryId AND itemId = :itemId")
    suspend fun resetItem(categoryId: String, itemId: String)

    @Query("DELETE FROM athkar_progress WHERE categoryId = :categoryId")
    suspend fun resetCategory(categoryId: String)

    @Query("DELETE FROM athkar_progress")
    suspend fun resetAll()
}
