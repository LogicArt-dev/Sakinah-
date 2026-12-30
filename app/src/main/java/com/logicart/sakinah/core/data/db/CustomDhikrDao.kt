package com.logicart.sakinah.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomDhikrDao {
    @Query("SELECT * FROM custom_adhkar ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<CustomDhikrEntity>>

    @Query("SELECT * FROM custom_adhkar ORDER BY createdAt DESC, id DESC")
    suspend fun getAll(): List<CustomDhikrEntity>

    @Query("SELECT * FROM custom_adhkar WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CustomDhikrEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CustomDhikrEntity): Long

    @Update
    suspend fun update(entity: CustomDhikrEntity)

    @Query("DELETE FROM custom_adhkar WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM custom_adhkar")
    suspend fun count(): Int
}
