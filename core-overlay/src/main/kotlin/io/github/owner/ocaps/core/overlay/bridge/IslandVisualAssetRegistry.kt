package io.github.owner.ocaps.core.overlay.bridge

import android.graphics.Bitmap
import io.github.owner.ocaps.core.events.IslandAssetSink
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Thread-safe bounded registry holding transient capsule icons/artwork keyed by event ID,
 * decoupled from [io.github.owner.ocaps.core.events.IslandEvent] equality and automatically
 * cleaned up when events are evicted from the state machine.
 */
@Singleton
class IslandVisualAssetRegistry
    @Inject
    constructor() : IslandAssetSink {
        private val bitmapStore = ConcurrentHashMap<String, Bitmap>()
        private val _version = MutableStateFlow(0L)
        val version: StateFlow<Long> = _version.asStateFlow()

        override fun putBitmap(
            eventId: String,
            bitmap: Any?,
        ) {
            putTypedBitmap(eventId, bitmap as? Bitmap)
        }

        fun putTypedBitmap(
            eventId: String,
            bitmap: Bitmap?,
        ) {
            if (bitmap == null || bitmap.isRecycled) {
                remove(eventId)
                return
            }
            if (bitmapStore.size >= MAX_CACHED_BITMAPS && !bitmapStore.containsKey(eventId)) {
                bitmapStore.keys.firstOrNull()?.let { bitmapStore.remove(it) }
            }
            bitmapStore[eventId] = bitmap
            _version.update { it + 1L }
        }

        fun getBitmap(eventId: String?): Bitmap? = eventId?.let { bitmapStore[it] }?.takeUnless { it.isRecycled }

        override fun remove(eventId: String) {
            if (bitmapStore.remove(eventId) != null) {
                _version.update { it + 1L }
            }
        }

        fun clear() {
            if (bitmapStore.isNotEmpty()) {
                bitmapStore.clear()
                _version.update { it + 1L }
            }
        }

        private companion object {
            const val MAX_CACHED_BITMAPS = 24
        }
    }
