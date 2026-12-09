package io.github.owner.ocaps.feature.notifications

import android.app.PendingIntent
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bounded store mapping active notification capsule event IDs back to their original [PendingIntent].
 */
@Singleton
class NotificationIntentStore
    @Inject
    constructor() {
        data class Entry(
            val sbnKey: String,
            val contentIntent: PendingIntent?,
        )

        private val entries = ConcurrentHashMap<String, Entry>()

        fun put(
            eventId: String,
            sbnKey: String,
            contentIntent: PendingIntent?,
        ) {
            if (entries.size >= MAX_ENTRIES && !entries.containsKey(eventId)) {
                entries.keys.firstOrNull()?.let { entries.remove(it) }
            }
            entries[eventId] = Entry(sbnKey = sbnKey, contentIntent = contentIntent)
        }

        fun get(eventId: String): Entry? = entries[eventId]

        fun findBySbnKey(key: String): String? = entries.entries.firstOrNull { it.value.sbnKey == key }?.key

        fun remove(eventId: String) {
            entries.remove(eventId)
        }

        private companion object {
            const val MAX_ENTRIES = 64
        }
    }
