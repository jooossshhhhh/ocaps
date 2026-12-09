package io.github.owner.ocaps.feature.timer.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.owner.ocaps.core.events.TypedActionHandler
import io.github.owner.ocaps.feature.timer.TimerEngine

/**
 * Hilt module registering [TimerEngine] action handlers into the global capsule action pipeline.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class TimerModule {
    @Binds
    @IntoSet
    abstract fun bindTimerActionHandler(impl: TimerEngine): TypedActionHandler
}
