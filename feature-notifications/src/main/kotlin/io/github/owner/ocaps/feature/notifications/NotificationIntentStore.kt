package io.github.owner.ocaps.feature.notifications

import android.app.Notification
import android.app.PendingIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Diagnostic log entry explaining why a recent notification was shown or filtered out.
 */
data class NotificationDecisionEntry(
    val timestampMs: Long,
    val packageName: String,
    val title: String,
    val accepted: Boolean,
    val reason: String,
)

/**
 * Bounded store mapping active notification capsule event IDs back to their original
 * [PendingIntent], direct-reply action, mark-as-read action, and filter decision log.
 */
@Singleton
class NotificationIntentStore
    @Inject
    constructor() {
        data class Entry(
            val sbnKey: String,
            val contentIntent: PendingIntent?,
            val replyAction: Notification.Action? = null,
            val markReadAction: Notification.Action? = null,
        )

        private val entries = ConcurrentHashMap<String, Entry>()
        private val decisionLock = Any()
        private val recentDecisions = ArrayDeque<NotificationDecisionEntry>()
        private val _decisions = MutableStateFlow<List<NotificationDecisionEntry>>(emptyList())
        val decisions: StateFlow<List<NotificationDecisionEntry>> = _decisions.asStateFlow()

        fun put(
            eventId: String,
            sbnKey: String,
            contentIntent: PendingIntent?,
            replyAction: Notification.Action? = null,
            markReadAction: Notification.Action? = null,
        ) {
            if (entries.size >= MAX_ENTRIES && !entries.containsKey(eventId)) {
                entries.keys.firstOrNull()?.let { entries.remove(it) }
            }
            entries[eventId] =
                Entry(
                    sbnKey = sbnKey,
                    contentIntent = contentIntent,
                    replyAction = replyAction,
                    markReadAction = markReadAction,
                )
        }

        fun recordDecision(
            packageName: String,
            title: String,
            accepted: Boolean,
            reason: String,
        ) {
            synchronized(decisionLock) {
                recentDecisions.addFirst(
                    NotificationDecisionEntry(
                        timestampMs = System.currentTimeMillis(),
                        packageName = packageName,
                        title = title.ifBlank { "(empty)" },
                        accepted = accepted,
                        reason = reason,
                    ),
                )
                while (recentDecisions.size > MAX_DECISIONS) {
                    recentDecisions.removeLast()
                }
                _decisions.value = recentDecisions.toList()
            }
        }

        fun clearDecisions() {
            synchronized(decisionLock) {
                recentDecisions.clear()
                _decisions.value = emptyList()
            }
        }

        fun get(eventId: String): Entry? = entries[eventId]

        fun findBySbnKey(key: String): String? = entries.entries.firstOrNull { it.value.sbnKey == key }?.key

        fun remove(eventId: String) {
            entries.remove(eventId)
        }

        private companion object {
            const val MAX_ENTRIES = 64
            const val MAX_DECISIONS = 30
        }
    }
