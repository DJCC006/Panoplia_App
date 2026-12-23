package com.panoplia.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Regla de vida. Añadida en la versión 5, como el resto del archivo. */
@Entity(tableName = "life_rules")
data class LifeRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val active: Boolean,
    val position: Int,
    @ColumnInfo(name = "created_at") val createdAtEpochMillis: Long,
)

/** Check-in de una regla en un día. */
@Entity(
    tableName = "rule_checks",
    primaryKeys = ["date", "rule_id"],
    foreignKeys = [ForeignKey(entity = LifeRuleEntity::class, parentColumns = ["id"], childColumns = ["rule_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["rule_id"])],
)
data class RuleCheckEntity(
    /** LocalDate.toEpochDay. */
    @ColumnInfo(name = "date") val epochDay: Long,
    @ColumnInfo(name = "rule_id") val ruleId: Long,
    val kept: Boolean,
)
