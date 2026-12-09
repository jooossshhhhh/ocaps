package io.github.owner.ocaps.feature.notifications

import android.app.ActivityOptions
import android.os.Build
import android.util.Log
import io.github.owner.ocaps.core.events.IslandEvent
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandStateMachine
import io.github.owner.ocaps.core.events.TypedActionHandler
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Executes notification tap/open and dismiss actions requested through [IslandStateMachine].
 */
@Singleton
class NotificationActionHandler
    @Inject
    constructor(
        private val intentStore: NotificationIntentStore,
        private val stateMachine: IslandStateMachine,
    ) : TypedActionHandler {
        override val supportedTypes: Set<IslandEventType> = setOf(IslandEventType.NOTIFICATION)

        override fun handle(
            event: IslandEvent,
            actionId: String,
        ): Boolean {
            if (actionId != ACTION_OPEN) return false
            val pendingIntent = intentStore.get(event.id)?.contentIntent
            if (pendingIntent != null) {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                        val options =
                            ActivityOptions
                                .makeBasic()
                                .setPendingIntentBackgroundActivityStartMode(
                                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS,
                                )
                        pendingIntent.send(options.toBundle())
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        @Suppress("DEPRECATION")
                        val options =
                            ActivityOptions
                                .makeBasic()
                                .setPendingIntentBackgroundActivityStartMode(
                                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                                )
                        pendingIntent.send(options.toBundle())
                    } else {
                        pendingIntent.send()
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Unable to launch notification PendingIntent", err)
                }
            }
            intentStore.remove(event.id)
            stateMachine.dismiss(event.id)
            return true
        }

        companion object {
            const val ACTION_OPEN = "open"
            private const val TAG = "OcapsNotifAction"
        }
    }
