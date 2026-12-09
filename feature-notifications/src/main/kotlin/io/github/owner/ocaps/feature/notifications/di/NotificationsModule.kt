package io.github.owner.ocaps.feature.notifications.di

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.owner.ocaps.core.events.NotificationListenerComponent
import io.github.owner.ocaps.core.events.TypedActionHandler
import io.github.owner.ocaps.feature.notifications.NotificationActionHandler
import io.github.owner.ocaps.feature.notifications.OcapsNotificationListenerService
import javax.inject.Singleton

/**
 * Hilt module wiring notification action handlers and listener component coordinates.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationsModule {
    @Binds
    @IntoSet
    abstract fun bindNotificationActionHandler(impl: NotificationActionHandler): TypedActionHandler

    companion object {
        @Provides
        @Singleton
        fun provideNotificationListenerComponent(
            @ApplicationContext context: Context,
        ): NotificationListenerComponent =
            NotificationListenerComponent(
                packageName = context.packageName,
                className = OcapsNotificationListenerService::class.java.name,
            )
    }
}
