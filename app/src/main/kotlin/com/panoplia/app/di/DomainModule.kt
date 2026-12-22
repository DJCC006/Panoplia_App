package com.panoplia.app.di

import com.panoplia.core.common.DefaultDispatcherProvider
import com.panoplia.core.common.DispatcherProvider
import com.panoplia.core.common.SystemTimeProvider
import com.panoplia.core.common.TimeProvider
import com.panoplia.domain.progression.LevelCurve
import com.panoplia.domain.progression.StreakCalculator
import com.panoplia.domain.progression.StreakConfig
import com.panoplia.domain.progression.XpCalculator
import com.panoplia.domain.progression.XpRules
import com.panoplia.domain.reading.ReadingPlanner
import com.panoplia.domain.srs.NewVersePolicy
import com.panoplia.domain.srs.NewVersePolicyConfig
import com.panoplia.domain.srs.Scheduler
import com.panoplia.domain.srs.Sm2Config
import com.panoplia.domain.srs.Sm2Scheduler
import com.panoplia.domain.srs.recall.LearningConfig
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Ensambla el dominio. Los valores iniciales (intervalos, metas, congelaciones) se pasan
 * aquí como configuración; en Ajustes podrán sustituirse sin tocar el dominio.
 */
@Module
@InstallIn(SingletonComponent::class)
object DomainModule {
    @Provides
    @Singleton
    fun provideScheduler(): Scheduler = Sm2Scheduler(Sm2Config())

    @Provides
    @Singleton
    fun provideNewVersePolicy(): NewVersePolicy = NewVersePolicy(NewVersePolicyConfig())

    @Provides
    @Singleton
    fun provideStreakCalculator(): StreakCalculator = StreakCalculator(StreakConfig())

    @Provides
    @Singleton
    fun provideXpCalculator(): XpCalculator = XpCalculator(XpRules())

    @Provides
    @Singleton
    fun provideLevelCurve(): LevelCurve = LevelCurve()

    @Provides
    @Singleton
    fun provideReadingPlanner(): ReadingPlanner = ReadingPlanner(oneYearDays = 365)

    @Provides
    fun provideLearningConfig(): LearningConfig = LearningConfig()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class CommonModule {
    @Binds
    abstract fun bindTimeProvider(impl: SystemTimeProvider): TimeProvider

    @Binds
    abstract fun bindDispatcherProvider(impl: DefaultDispatcherProvider): DispatcherProvider
}
