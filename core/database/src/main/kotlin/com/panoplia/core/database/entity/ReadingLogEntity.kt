package com.panoplia.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "reading_logs", indices = [Index(value = ["date"])])
data class ReadingLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** LocalDate.toEpochDay. */
    @ColumnInfo(name = "date") val epochDay: Long,
    val passage: String,
    val minutes: Int,
    val note: String?,
)
