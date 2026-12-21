package com.panoplia.app.di

import android.content.Context
import androidx.room.Room
import com.panoplia.core.database.PanopliaDatabase
import com.panoplia.core.database.PanopliaMigrations
import com.panoplia.core.database.dao.ReadingLogDao
import com.panoplia.core.database.dao.ReviewLogDao
import com.panoplia.core.database.dao.VerseDao
import com.panoplia.core.database.repository.RoomReadingRepository
import com.panoplia.core.database.repository.RoomReviewLogRepository
import com.panoplia.core.database.repository.RoomVerseRepository
import com.panoplia.core.model.repository.ReadingRepository
import com.panoplia.core.model.repository.ReviewLogRepository
import com.panoplia.core.model.repository.VerseRepository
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
}
