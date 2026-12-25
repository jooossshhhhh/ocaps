package io.github.owner.ocaps.core.overlay.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds
import io.github.owner.ocaps.core.events.FeatureMonitor
import io.github.owner.ocaps.core.events.IslandAssetSink
import io.github.owner.ocaps.core.events.NotificationRulesProvider
import io.github.owner.ocaps.core.events.TypedActionHandler
import io.github.owner.ocaps.core.overlay.bridge.IslandVisualAssetRegistry
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettingsRepository
import io.github.owner.ocaps.core.overlay.service.SystemEventsMonitor
import javax.inject.Singleton

/**
 * Hilt bindings exposing [OverlaySettingsRepository] contracts, asset sink, system event monitor,
 * and feature multibindings.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class OverlayModule {
    @Binds
    @Singleton
    abstract fun bindNotificationRulesProvider(impl: OverlaySettingsRepository): NotificationRulesProvider

    @Binds
    @Singleton
    abstract fun bindIslandAssetSink(impl: IslandVisualAssetRegistry): IslandAssetSink

    @Binds
    @IntoSet
    abstract fun bindSystemEventsMonitor(impl: SystemEventsMonitor): FeatureMonitor

    @Multibinds
    abstract fun bindTypedActionHandlers(): Set<TypedActionHandler>

    @Multibinds
    abstract fun bindFeatureMonitors(): Set<FeatureMonitor>
}
