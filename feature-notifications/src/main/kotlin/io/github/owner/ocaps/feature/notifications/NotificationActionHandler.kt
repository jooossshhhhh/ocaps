package io.github.owner.ocaps.feature.notifications

import android.app.ActivityOptions
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.owner.ocaps.core.events.IslandActionCommand
import io.github.owner.ocaps.core.events.IslandEvent
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandStateMachine
import io.github.owner.ocaps.core.events.TypedActionHandler
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Executes notification open, direct-reply (`RemoteInput`), and mark-as-read actions
 * requested through [IslandStateMachine].
 */
@Singleton
class NotificationActionHandler
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val intentStore: NotificationIntentStore,
        private val stateMachine: IslandStateMachine,
    ) : TypedActionHandler {
        override val supportedTypes: Set<IslandEventType> =
            setOf(
                IslandEventType.NOTIFICATION,
                IslandEventType.DOWNLOAD,
                IslandEventType.NAVIGATION,
                IslandEventType.SCREEN_RECORDING,
            )

        override fun handle(
            event: IslandEvent,
            actionId: String,
        ): Boolean = handleCommand(IslandActionCommand(event, actionId))

        override fun handleCommand(command: IslandActionCommand): Boolean =
            when (command.actionId) {
                ACTION_OPEN -> openNotification(command.event.id)
                IslandStateMachine.ACTION_MARK_READ -> markAsRead(command.event.id)
                IslandStateMachine.ACTION_REPLY -> sendReply(command.event.id, command.replyText)
                else -> false
            }

        private fun openNotification(eventId: String): Boolean {
            val pendingIntent = intentStore.get(eventId)?.contentIntent
            if (pendingIntent != null) {
                sendPendingIntentSafely(pendingIntent)
            }
            intentStore.remove(eventId)
            stateMachine.dismiss(eventId)
            return true
        }

        private fun markAsRead(eventId: String): Boolean {
            val actionIntent = intentStore.get(eventId)?.markReadAction?.actionIntent
            if (actionIntent != null) {
                sendPendingIntentSafely(actionIntent)
            }
            intentStore.remove(eventId)
            stateMachine.dismiss(eventId)
            return true
        }

        private fun sendReply(
            eventId: String,
            replyText: String?,
        ): Boolean {
            val replyAction = if (replyText.isNullOrBlank()) null else intentStore.get(eventId)?.replyAction
            val remoteInputs = replyAction?.remoteInputs
            val firstInput = remoteInputs?.firstOrNull()
            if (replyAction == null || remoteInputs == null || firstInput == null) {
                return false
            }
            val fillIn = Intent()
            val bundle = Bundle().apply { putCharSequence(firstInput.resultKey, replyText) }
            RemoteInput.addResultsToIntent(remoteInputs, fillIn, bundle)
            runCatching {
                replyAction.actionIntent.send(context, 0, fillIn)
            }.onFailure { err ->
                Log.w(TAG, "Unable to send inline notification reply", err)
            }
            intentStore.remove(eventId)
            stateMachine.dismiss(eventId)
            return true
        }

        private fun sendPendingIntentSafely(pendingIntent: PendingIntent) {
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

        companion object {
            const val ACTION_OPEN = "open"
            private const val TAG = "OcapsNotifAction"
        }
    }
