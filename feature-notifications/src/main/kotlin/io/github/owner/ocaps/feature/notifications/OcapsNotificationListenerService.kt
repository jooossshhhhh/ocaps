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
 * Listens for posted and removed system notifications, applies Ocaps filtering, DND,
 * deduplication, live download/navigation/screen-recording parsing, and emits [IslandEvent]s.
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
    private var lastSignature: String = ""
    private var lastSignatureMs: Long = 0L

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
        if (sbn == null || sbn.packageName == packageName) return
        if (tryHandleSpecialLiveNotification(sbn)) return

        val ranking = Ranking()
        val hasRanking = rankingMap?.getRanking(sbn.key, ranking) == true
        val candidate =
            NotificationFilter.fromStatusBarNotification(
                sbn = sbn,
                ranking = if (hasRanking) ranking else null,
            )
        val rules = rulesProvider.rules.value
        val filterResult =
            NotificationFilter.evaluate(
                candidate = candidate,
                ownPackageName = packageName,
                rules = rules,
                interruptionFilter = runCatching { currentInterruptionFilter }.getOrDefault(INTERRUPTION_FILTER_ALL),
            )
        if (filterResult !is NotificationFilterResult.Accepted) {
            val reason = (filterResult as NotificationFilterResult.Rejected).reason
            intentStore.recordDecision(candidate.packageName, candidate.title, accepted = false, reason = reason)
            return
        }

        if (rules.skipDuplicates && isRecentDuplicate(candidate)) {
            intentStore.recordDecision(candidate.packageName, candidate.title, accepted = false, reason = "duplicate")
            return
        }

        val eventId = eventIdFor(sbn)
        val appName = resolveAppLabel(candidate.packageName)
        val title = candidate.title.ifBlank { appName }
        val preview = candidate.preview
        val iconBitmap = extractSafeBitmap(sbn)
        val replyAction = findReplyAction(sbn.notification)
        val markReadAction = findMarkReadAction(sbn.notification)

        intentStore.put(
            eventId = eventId,
            sbnKey = sbn.key,
            contentIntent = sbn.notification?.contentIntent,
            replyAction = replyAction,
            markReadAction = markReadAction,
        )
        intentStore.recordDecision(candidate.packageName, title, accepted = true, reason = "shown")
        assetSink.putBitmap(eventId, iconBitmap)

        val ttlMs = if (rules.displayDurationSec <= 0) null else rules.displayDurationSec * 1_000L
        val actions =
            buildNotificationActions(
                showActionButtons = rules.showActionButtons,
                hasReply = replyAction != null,
                hasMarkRead = markReadAction != null,
            )

        stateMachine.submit(
            IslandEvent(
                id = eventId,
                type = IslandEventType.NOTIFICATION,
                priority = filterResult.priority,
                ttlMs = ttlMs,
                payload =
                    IslandPayload.Notification(
                        packageName = candidate.packageName,
                        appName = appName,
                        title = title,
                        subtitle = preview,
                        badgeText = appName.takeIf { title != it && it.length <= 12 },
                        accentColorArgb = rules.buttonAccentArgb,
                        canReply = rules.showActionButtons && replyAction != null,
                        hasMarkRead = markReadAction != null,
                    ),
                actions = actions,
            ),
        )
    }

    private fun buildNotificationActions(
        showActionButtons: Boolean,
        hasReply: Boolean,
        hasMarkRead: Boolean,
    ): List<IslandAction> =
        buildList {
            if (showActionButtons && hasMarkRead) {
                add(IslandAction(IslandStateMachine.ACTION_MARK_READ, "Mark Read", ActionIconKey.CHECK))
            }
            add(IslandAction(NotificationActionHandler.ACTION_OPEN, "Open", ActionIconKey.OPEN, isPrimary = !hasReply))
            add(IslandAction(IslandStateMachine.ACTION_DISMISS, "Dismiss", ActionIconKey.DISMISS))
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

    private fun tryHandleSpecialLiveNotification(sbn: StatusBarNotification): Boolean {
        val notif = sbn.notification
        val extras = notif?.extras
        if (notif == null || extras == null || !sbn.isOngoing) return false
        val pkg = sbn.packageName.orEmpty()
        val title =
            extras
                .getCharSequence(Notification.EXTRA_TITLE)
                ?.toString()
                ?.trim()
                .orEmpty()
        val text =
            extras
                .getCharSequence(Notification.EXTRA_TEXT)
                ?.toString()
                ?.trim()
                .orEmpty()
        return tryHandleScreenRecording(sbn, notif, pkg, title, text) ||
            tryHandleNavigation(sbn, notif, pkg, title, text) ||
            tryHandleDownload(sbn, notif, extras, pkg, title, text)
    }

    private fun tryHandleScreenRecording(
        sbn: StatusBarNotification,
        notif: Notification,
        pkg: String,
        title: String,
        text: String,
    ): Boolean {
        val matches =
            pkg in SCREEN_RECORDER_PACKAGES &&
                (title.contains("record", ignoreCase = true) || text.contains("record", ignoreCase = true))
        if (!matches) return false
        val id = eventIdFor(sbn)
        intentStore.put(id, sbn.key, notif.contentIntent)
        stateMachine.submit(
            IslandEvent(
                id = id,
                type = IslandEventType.SCREEN_RECORDING,
                ttlMs = null,
                payload =
                    IslandPayload.SystemNotice(
                        title = "Recording",
                        subtitle = text.ifBlank { "Screen capture active" },
                        badgeText = "REC",
                        iconKey = ActionIconKey.RECORD,
                        accentColorArgb = 0xFFEF4444L,
                    ),
                actions =
                    listOf(
                        IslandAction(NotificationActionHandler.ACTION_OPEN, "Controls", ActionIconKey.OPEN, true),
                    ),
            ),
        )
        return true
    }

    private fun tryHandleNavigation(
        sbn: StatusBarNotification,
        notif: Notification,
        pkg: String,
        title: String,
        text: String,
    ): Boolean {
        val isNav = notif.category == Notification.CATEGORY_NAVIGATION || pkg in NAVIGATION_PACKAGES
        if (!isNav || (title.isBlank() && text.isBlank())) return false
        val id = eventIdFor(sbn)
        intentStore.put(id, sbn.key, notif.contentIntent)
        assetSink.putBitmap(id, extractSafeBitmap(sbn))
        stateMachine.submit(
            IslandEvent(
                id = id,
                type = IslandEventType.NAVIGATION,
                ttlMs = null,
                payload =
                    IslandPayload.Navigation(
                        instruction = title.ifBlank { "Navigating" },
                        distanceText = text.take(16),
                        etaText = text,
                    ),
                actions = listOf(IslandAction(NotificationActionHandler.ACTION_OPEN, "Maps", ActionIconKey.OPEN, true)),
            ),
        )
        return true
    }

    private fun tryHandleDownload(
        sbn: StatusBarNotification,
        notif: Notification,
        extras: android.os.Bundle,
        pkg: String,
        title: String,
        text: String,
    ): Boolean {
        val maxProg = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val curProg = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val indeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        if (maxProg <= 0 || indeterminate || curProg !in 0..maxProg) return false
        val pct = ((curProg.toFloat() / maxProg.toFloat()) * 100f).toInt().coerceIn(0, 100)
        val id = eventIdFor(sbn)
        val appName = resolveAppLabel(pkg)
        intentStore.put(id, sbn.key, notif.contentIntent)
        assetSink.putBitmap(id, extractSafeBitmap(sbn))
        stateMachine.submit(
            IslandEvent(
                id = id,
                type = IslandEventType.DOWNLOAD,
                ttlMs = null,
                payload =
                    IslandPayload.Download(
                        appName = appName,
                        progressPercent = pct,
                        title = title.ifBlank { "Downloading" },
                        subtitle = text.ifBlank { appName },
                    ),
                actions = listOf(IslandAction(NotificationActionHandler.ACTION_OPEN, "Open", ActionIconKey.OPEN, true)),
            ),
        )
        return true
    }

    private fun isRecentDuplicate(candidate: NotificationCandidate): Boolean {
        val sig = "${candidate.packageName}|${candidate.title}|${candidate.preview}"
        val now = System.currentTimeMillis()
        val dup = sig == lastSignature && (now - lastSignatureMs) < DEDUPE_WINDOW_MS
        lastSignature = sig
        lastSignatureMs = now
        return dup
    }

    private fun findReplyAction(notification: Notification?): Notification.Action? =
        notification?.actions?.firstOrNull { !it.remoteInputs.isNullOrEmpty() && it.actionIntent != null }

    private fun findMarkReadAction(notification: Notification?): Notification.Action? =
        notification?.actions?.firstOrNull { action ->
            val label = action.title?.toString().orEmpty()
            action.remoteInputs.isNullOrEmpty() &&
                action.actionIntent != null &&
                (label.contains("read", ignoreCase = true) || label.contains("seen", ignoreCase = true))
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
        private const val DEDUPE_WINDOW_MS = 8_000L
        private val NAVIGATION_PACKAGES =
            setOf("com.google.android.apps.maps", "com.waze", "net.osmand", "net.osmand.plus")
        private val SCREEN_RECORDER_PACKAGES =
            setOf("com.android.systemui", "com.coloros.screenrecorder", "com.oplus.screenrecorder")

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
