package com.logicart.sakinah.core.data.db

import androidx.room.Entity

@Entity(
    tableName = "fasting_log",
    primaryKeys = ["date", "type"]
)
data class FastingLogEntity(
    val date: String,
    val hijriDate: String,
    val hijriYear: Int = 0,
    val hijriMonth: Int = 0,
    val type: String,
    val note: String = "",
    val loggedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_QADA = "QADA"
        const val TYPE_VOLUNTARY = "VOLUNTARY"
    }
}
