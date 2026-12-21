package com.panoplia.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "verses")
data class VerseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reference: String,
    val text: String,
    val version: String,
    /** Nombre del enum VerseCategory. */
    val category: String,
    @ColumnInfo(name = "armor_piece_id") val armorPieceId: String?,
    @ColumnInfo(name = "created_at") val createdAtEpochMillis: Long,
)
