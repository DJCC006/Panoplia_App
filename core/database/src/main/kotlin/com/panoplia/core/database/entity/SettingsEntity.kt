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
    // Añadidas en la versión 3.
    @ColumnInfo(name = "reminder_enabled", defaultValue = "0") val reminderEnabled: Boolean = false,
    @ColumnInfo(name = "reminder_minute_of_day", defaultValue = "420") val reminderMinuteOfDay: Int = DEFAULT_REMINDER_MINUTE,
    @ColumnInfo(name = "reminder_habit", defaultValue = "") val reminderHabit: String = "",
    // Añadidas en la versión 9: recordatorio de la noche.
    @ColumnInfo(name = "evening_reminder_enabled", defaultValue = "0") val eveningReminderEnabled: Boolean = false,
    @ColumnInfo(name = "evening_reminder_minute_of_day", defaultValue = "1260") val eveningReminderMinuteOfDay: Int = DEFAULT_EVENING_MINUTE,
) {
    companion object {
        const val SINGLETON_ID = 1
        const val DEFAULT_REMINDER_MINUTE = 7 * 60
        const val DEFAULT_EVENING_MINUTE = 21 * 60
    }
}
