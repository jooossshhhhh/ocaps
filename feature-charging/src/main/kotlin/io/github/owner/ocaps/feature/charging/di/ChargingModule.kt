package io.github.owner.ocaps.feature.charging.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.owner.ocaps.core.events.FeatureMonitor
import io.github.owner.ocaps.feature.charging.ChargingMonitor

/**
 * Hilt module registering [ChargingMonitor] with the overlay lifecycle.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ChargingModule {
    @Binds
    @IntoSet
    abstract fun bindChargingMonitor(impl: ChargingMonitor): FeatureMonitor
}
