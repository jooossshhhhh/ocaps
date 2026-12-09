package io.github.owner.ocaps.feature.notifications

import android.app.Notification
import android.graphics.Bitmap
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import io.github.owner.ocaps.core.events.ActionIconKey
import io.github.owner.ocaps.core.events.IslandAction
import io.github.owner.ocaps.core.events.IslandAssetSink
import io.github.owner.ocaps.core.events.IslandEvent
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandPayload
import io.github.owner.ocaps.core.events.IslandStateMachine
import io.github.owner.ocaps.core.events.NotificationRulesProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Listens for posted and removed system notifications, applies Ocaps filtering & DND rules,
 * downscales icons safely, and emits [IslandEvent]s into [IslandStateMachine].
 */
@AndroidEntryPoint
class OcapsNotificationListenerService : NotificationListenerService() {
    @Inject
    lateinit var stateMachine: IslandStateMachine

    @Inject
    lateinit var rulesProvider: NotificationRulesProvider

    @Inject
    lateinit var assetSink: IslandAssetSink

    @Inject
    lateinit var intentStore: NotificationIntentStore

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        scope.launch {
            stateMachine.evictedEventIds.collect { eventId ->
                intentStore.remove(eventId)
            }
        }
    }

    override fun onListenerDisconnected() {
        _isConnected.value = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        onNotificationPosted(sbn, currentRanking)
    }

    override fun onNotificationPosted(
        sbn: StatusBarNotification?,
        rankingMap: RankingMap?,
    ) {
        if (sbn == null) return
        val ranking = Ranking()
        val hasRanking = rankingMap?.getRanking(sbn.key, ranking) == true
        val candidate =
            NotificationFilter.fromStatusBarNotification(
                sbn = sbn,
                ranking = if (hasRanking) ranking else null,
            )
        val filterResult =
            NotificationFilter.evaluate(
                candidate = candidate,
                ownPackageName = packageName,
                rules = rulesProvider.rules.value,
                interruptionFilter = runCatching { currentInterruptionFilter }.getOrDefault(INTERRUPTION_FILTER_ALL),
            )
        if (filterResult !is NotificationFilterResult.Accepted) return

        val eventId = eventIdFor(sbn)
        val appName = resolveAppLabel(candidate.packageName)
        val title = candidate.title.ifBlank { appName }
        val preview = candidate.preview
        val iconBitmap = extractSafeBitmap(sbn)

        intentStore.put(
            eventId = eventId,
            sbnKey = sbn.key,
            contentIntent = sbn.notification?.contentIntent,
        )
        assetSink.putBitmap(eventId, iconBitmap)

        stateMachine.submit(
            IslandEvent(
                id = eventId,
                type = IslandEventType.NOTIFICATION,
                priority = filterResult.priority,
                ttlMs = DEFAULT_NOTIFICATION_TTL_MS,
                payload =
                    IslandPayload.Notification(
                        packageName = candidate.packageName,
                        appName = appName,
                        title = title,
                        subtitle = preview,
                        badgeText = appName.takeIf { title != it && it.length <= 12 },
                    ),
                actions =
                    listOf(
                        IslandAction(
                            id = NotificationActionHandler.ACTION_OPEN,
                            label = "Open",
                            iconKey = ActionIconKey.OPEN,
                            isPrimary = true,
                        ),
                        IslandAction(
                            id = IslandStateMachine.ACTION_DISMISS,
                            label = "Dismiss",
                            iconKey = ActionIconKey.DISMISS,
                        ),
                    ),
            ),
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val eventId = intentStore.findBySbnKey(sbn.key) ?: eventIdFor(sbn)
        intentStore.remove(eventId)
        assetSink.remove(eventId)
        stateMachine.remove(eventId)
    }

    override fun onDestroy() {
        _isConnected.value = false
        scope.cancel()
        super.onDestroy()
    }

    private fun extractSafeBitmap(sbn: StatusBarNotification): Bitmap? {
        val notification = sbn.notification ?: return null
        val largeIcon = notification.getLargeIcon()
        SafeBitmapDecoder.decodeIconSafely(this, largeIcon)?.let { return it }

        val smallIcon = notification.smallIcon
        SafeBitmapDecoder.decodeIconSafely(this, smallIcon)?.let { return it }

        return runCatching {
            val appIcon = packageManager.getApplicationIcon(sbn.packageName)
            SafeBitmapDecoder.drawableToBoundedBitmap(appIcon)
        }.onFailure { err ->
            Log.w(TAG, "Unable to load app icon for ${sbn.packageName}", err)
        }.getOrNull()
    }

    private fun resolveAppLabel(pkg: String): String =
        runCatching {
            val appInfo = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(pkg.substringAfterLast('.'))

    private fun eventIdFor(sbn: StatusBarNotification): String =
        "notif_${sbn.packageName}_${sbn.id}_${sbn.tag.orEmpty()}"

    companion object {
        private const val TAG = "OcapsNotifListener"
        private const val DEFAULT_NOTIFICATION_TTL_MS = 6_000L

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
