package com.panoplia.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Fila única (id = 1) con el bloqueo matutino. Añadida en la versión 4, como el resto del archivo. */
@Entity(tableName = "monk_mode")
data class MonkModeEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val enabled: Boolean,
    @ColumnInfo(name = "start_minute") val startMinute: Int,
    @ColumnInfo(name = "deadline_minute") val deadlineMinute: Int,
    @ColumnInfo(name = "min_reading_minutes") val minReadingMinutes: Int,
    @ColumnInfo(name = "min_prayer_minutes") val minPrayerMinutes: Int,
    /** Nombres de paquete separados por saltos de línea. */
    @ColumnInfo(name = "allowed_packages") val allowedPackages: String,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

@Entity(tableName = "block_rules")
data class BlockRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "app_name") val appName: String,
    @ColumnInfo(name = "start_minute") val startMinute: Int,
    @ColumnInfo(name = "end_minute") val endMinute: Int,
    /** Un bit por día: lunes = 1, martes = 2, … domingo = 64. */
    @ColumnInfo(name = "days_mask") val daysMask: Int,
    val enabled: Boolean,
)

@Entity(tableName = "emergency_exits")
data class EmergencyExitEntity(
    /** LocalDate.toEpochDay. */
    @PrimaryKey @ColumnInfo(name = "date") val epochDay: Long,
    @ColumnInfo(name = "created_at") val createdAtEpochMillis: Long,
)
