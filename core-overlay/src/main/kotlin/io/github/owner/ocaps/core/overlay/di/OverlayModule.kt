package io.github.owner.ocaps.core.overlay.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import io.github.owner.ocaps.core.events.NotificationRulesProvider
import io.github.owner.ocaps.core.events.TypedActionHandler
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettingsRepository
import javax.inject.Singleton

/**
 * Hilt bindings exposing [OverlaySettingsRepository] contracts and action-handler multibindings.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class OverlayModule {
    @Binds
    @Singleton
    abstract fun bindNotificationRulesProvider(impl: OverlaySettingsRepository): NotificationRulesProvider

    @Multibinds
    abstract fun bindTypedActionHandlers(): Set<TypedActionHandler>
}
