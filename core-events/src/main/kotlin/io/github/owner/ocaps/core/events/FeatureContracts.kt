package io.github.owner.ocaps.core.events

/**
 * Pure-Kotlin sink allowing feature modules to attach transient visual bitmaps (app icons,
 * album artwork) to an [IslandEvent] ID without depending on Android UI or overlay classes.
 */
interface IslandAssetSink {
    fun putBitmap(
        eventId: String,
        bitmap: Any?,
    )

    fun remove(eventId: String)
}

/**
 * Lifecycle-managed background monitor started and stopped with the overlay foreground service.
 */
interface FeatureMonitor {
    fun start()

    fun refresh() = Unit

    fun stop()
}

/**
 * Component coordinates for the active NotificationListenerService, provided by the app/feature
 * wiring so `feature-media` can query `MediaSessionManager` without a direct module dependency.
 */
data class NotificationListenerComponent(
    val packageName: String,
    val className: String,
)
