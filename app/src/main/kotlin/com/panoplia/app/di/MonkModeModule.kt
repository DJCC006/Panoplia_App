package com.panoplia.app.di

import com.panoplia.core.model.extension.BlockerController
import com.panoplia.core.model.extension.CircuitStep
import com.panoplia.feature.memorization.review.ReviewCircuitStep
import com.panoplia.feature.prayer.PrayerCircuitStep
import com.panoplia.feature.reading.ReadingCircuitStep
import com.panoplia.platform.blocker.AndroidBlockerController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Registra el bloqueador y los pasos del circuito. Un paso nuevo solo añade una línea aquí. */
@Module
@InstallIn(SingletonComponent::class)
abstract class MonkModeModule {
    @Binds
    abstract fun bindBlockerController(impl: AndroidBlockerController): BlockerController

    @Binds
    @IntoSet
    abstract fun bindReadingStep(impl: ReadingCircuitStep): CircuitStep

    @Binds
    @IntoSet
    abstract fun bindPrayerStep(impl: PrayerCircuitStep): CircuitStep

    @Binds
    @IntoSet
    abstract fun bindReviewStep(impl: ReviewCircuitStep): CircuitStep
}
