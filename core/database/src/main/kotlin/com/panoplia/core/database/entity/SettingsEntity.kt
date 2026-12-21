package com.panoplia.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Fila única (id = 1) con los ajustes del usuario. Añadida en la versión 2. */
@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    @ColumnInfo(name = "bible_version") val bibleVersion: String,
    /** Nombre del enum ReadingPlanType. */
    @ColumnInfo(name = "plan_type") val planType: String,
    @ColumnInfo(name = "plan_book_id") val planBookId: Int?,
    @ColumnInfo(name = "plan_start_date") val planStartEpochDay: Long?,
    @ColumnInfo(name = "weekly_goal_default") val weeklyGoalDefault: Int,
    @ColumnInfo(name = "onboarding_completed") val onboardingCompleted: Boolean,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
