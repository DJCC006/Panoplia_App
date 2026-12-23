package com.panoplia.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Petición de oración. Añadida en la versión 6, como el resto del archivo. */
@Entity(tableName = "prayer_requests")
data class PrayerRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    /** LocalDate.toEpochDay. */
    @ColumnInfo(name = "created_on") val createdOn: Long,
    @ColumnInfo(name = "answered_on") val answeredOn: Long?,
    @ColumnInfo(name = "answer_note") val answerNote: String?,
    val archived: Boolean,
)

@Entity(tableName = "gratitude_entries", indices = [Index(value = ["date"])])
data class GratitudeEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** LocalDate.toEpochDay. */
    @ColumnInfo(name = "date") val epochDay: Long,
    val text: String,
)
