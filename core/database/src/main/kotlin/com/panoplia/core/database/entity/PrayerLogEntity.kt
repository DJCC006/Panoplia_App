package com.panoplia.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Añadida en la versión 4. */
@Entity(tableName = "prayer_logs", indices = [Index(value = ["date"])])
data class PrayerLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** LocalDate.toEpochDay. */
    @ColumnInfo(name = "date") val epochDay: Long,
    val minutes: Int,
    val note: String?,
)
