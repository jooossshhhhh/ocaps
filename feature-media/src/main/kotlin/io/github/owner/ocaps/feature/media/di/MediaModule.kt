package io.github.owner.ocaps.feature.media.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.owner.ocaps.core.events.FeatureMonitor
import io.github.owner.ocaps.core.events.TypedActionHandler
import io.github.owner.ocaps.feature.media.MediaSessionMonitor

/**
 * Hilt bindings exposing [MediaSessionMonitor] as both a lifecycle [FeatureMonitor]
 * and a [TypedActionHandler].
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class MediaModule {
    @Binds
    @IntoSet
    abstract fun bindMediaMonitor(impl: MediaSessionMonitor): FeatureMonitor

    @Binds
    @IntoSet
    abstract fun bindMediaActionHandler(impl: MediaSessionMonitor): TypedActionHandler
}
