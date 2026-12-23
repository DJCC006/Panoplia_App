package com.panoplia.app.di

import android.content.Context
import androidx.room.Room
import com.panoplia.core.database.PanopliaDatabase
import com.panoplia.core.database.PanopliaMigrations
import com.panoplia.core.database.backup.RoomBackupRepository
import com.panoplia.core.database.dao.PrayerJournalDao
import com.panoplia.core.database.dao.PrayerLogDao
import com.panoplia.core.database.dao.ProgressEventDao
import com.panoplia.core.database.dao.ReadingLogDao
import com.panoplia.core.database.dao.ReviewLogDao
import com.panoplia.core.database.dao.VerseDao
import com.panoplia.core.database.repository.RoomLifeRuleRepository
import com.panoplia.core.database.repository.RoomMonkModeRepository
import com.panoplia.core.database.repository.RoomPrayerJournalRepository
import com.panoplia.core.database.repository.RoomPrayerRepository
import com.panoplia.core.database.repository.RoomProgressEventRepository
import com.panoplia.core.database.repository.RoomProgressEventSink
import com.panoplia.core.database.repository.RoomReadingRepository
import com.panoplia.core.database.repository.RoomReviewLogRepository
import com.panoplia.core.database.repository.RoomSettingsRepository
import com.panoplia.core.database.repository.RoomVerseRepository
import com.panoplia.core.database.repository.RoomWeeklyEntryRepository
import com.panoplia.core.database.repository.RoomWeeklyGoalRepository
import com.panoplia.core.model.event.ProgressEventSink
import com.panoplia.core.model.repository.BackupRepository
import com.panoplia.core.model.repository.LifeRuleRepository
import com.panoplia.core.model.repository.MonkModeRepository
import com.panoplia.core.model.repository.PrayerJournalRepository
import com.panoplia.core.model.repository.PrayerRepository
import com.panoplia.core.model.repository.ProgressEventRepository
import com.panoplia.core.model.repository.ReadingRepository
import com.panoplia.core.model.repository.ReviewLogRepository
import com.panoplia.core.model.repository.SettingsRepository
import com.panoplia.core.model.repository.VerseRepository
import com.panoplia.core.model.repository.WeeklyEntryRepository
import com.panoplia.core.model.repository.WeeklyGoalRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Único lugar que conoce las implementaciones concretas de los repositorios (sección 2.2.4). */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PanopliaDatabase =
        Room.databaseBuilder(context, PanopliaDatabase::class.java, PanopliaDatabase.NAME)
            .addMigrations(*PanopliaMigrations.ALL)
            .build()

    @Provides
    fun provideVerseDao(db: PanopliaDatabase): VerseDao = db.verseDao()

    @Provides
    fun provideReviewLogDao(db: PanopliaDatabase): ReviewLogDao = db.reviewLogDao()

    @Provides
    fun provideReadingLogDao(db: PanopliaDatabase): ReadingLogDao = db.readingLogDao()

    @Provides
    fun providePrayerLogDao(db: PanopliaDatabase): PrayerLogDao = db.prayerLogDao()

    @Provides
    fun providePrayerJournalDao(db: PanopliaDatabase): PrayerJournalDao = db.prayerJournalDao()

    @Provides
    fun provideProgressEventDao(db: PanopliaDatabase): ProgressEventDao = db.progressEventDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindVerseRepository(impl: RoomVerseRepository): VerseRepository

    @Binds
    abstract fun bindReviewLogRepository(impl: RoomReviewLogRepository): ReviewLogRepository

    @Binds
    abstract fun bindReadingRepository(impl: RoomReadingRepository): ReadingRepository

    @Binds
    abstract fun bindSettingsRepository(impl: RoomSettingsRepository): SettingsRepository

    @Binds
    abstract fun bindWeeklyGoalRepository(impl: RoomWeeklyGoalRepository): WeeklyGoalRepository

    @Binds
    abstract fun bindPrayerRepository(impl: RoomPrayerRepository): PrayerRepository

    @Binds
    abstract fun bindMonkModeRepository(impl: RoomMonkModeRepository): MonkModeRepository

    @Binds
    abstract fun bindBackupRepository(impl: RoomBackupRepository): BackupRepository

    @Binds
    abstract fun bindProgressEventSink(impl: RoomProgressEventSink): ProgressEventSink

    @Binds
    abstract fun bindPrayerJournalRepository(impl: RoomPrayerJournalRepository): PrayerJournalRepository

    @Binds
    abstract fun bindWeeklyEntryRepository(impl: RoomWeeklyEntryRepository): WeeklyEntryRepository

    @Binds
    abstract fun bindLifeRuleRepository(impl: RoomLifeRuleRepository): LifeRuleRepository

    @Binds
    abstract fun bindProgressEventRepository(impl: RoomProgressEventRepository): ProgressEventRepository
}
