package com.logicart.sakinah.core.data.db

import androidx.room.Entity

@Entity(
    tableName = "athkar_progress",
    primaryKeys = ["categoryId", "itemId"]
)
data class AthkarProgressEntity(
    val categoryId: String,
    val itemId: String,
    val currentCount: Int,
    val targetCount: Int,
    val completed: Boolean,
    val updatedAt: Long
)
