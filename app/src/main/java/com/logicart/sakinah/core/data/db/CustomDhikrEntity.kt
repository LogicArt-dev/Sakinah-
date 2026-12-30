package com.logicart.sakinah.core.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_adhkar")
data class CustomDhikrEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val arabicText: String,
    val targetCount: Int = 33,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
