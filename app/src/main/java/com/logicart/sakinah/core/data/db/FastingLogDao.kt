package com.logicart.sakinah.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FastingLogDao {
    @Query("SELECT * FROM fasting_log ORDER BY date DESC, loggedAt DESC")
    fun observeAll(): Flow<List<FastingLogEntity>>

    @Query("SELECT * FROM fasting_log ORDER BY date DESC, loggedAt DESC")
    suspend fun getAll(): List<FastingLogEntity>

    @Query("SELECT * FROM fasting_log WHERE date = :date")
    suspend fun getByDate(date: String): List<FastingLogEntity>

    @Query("SELECT * FROM fasting_log WHERE date = :date AND type = :type LIMIT 1")
    suspend fun getOne(date: String, type: String): FastingLogEntity?

    @Query("SELECT COUNT(*) FROM fasting_log WHERE type = :type AND hijriYear = :hijriYear")
    fun observeCountByTypeAndYear(type: String, hijriYear: Int): Flow<Int>

    @Query("SELECT COUNT(*) FROM fasting_log WHERE type = :type")
    fun observeCountByType(type: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FastingLogEntity)

    @Query("DELETE FROM fasting_log WHERE date = :date AND type = :type")
    suspend fun delete(date: String, type: String)

    @Query("DELETE FROM fasting_log WHERE date = :date")
    suspend fun deleteByDate(date: String)
}
