package io.github.owner.ocaps.core.overlay.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.owner.ocaps.core.events.NotificationRulesProvider
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettingsRepository
import javax.inject.Singleton

/**
 * Hilt bindings exposing [OverlaySettingsRepository] contracts to feature modules.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class OverlayModule {
    @Binds
    @Singleton
    abstract fun bindNotificationRulesProvider(impl: OverlaySettingsRepository): NotificationRulesProvider
}
