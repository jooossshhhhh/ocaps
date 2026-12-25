package io.github.owner.ocaps.feature.media

import android.media.session.PlaybackState
import io.github.owner.ocaps.core.events.ActionIconKey
import io.github.owner.ocaps.core.events.IslandAction
import io.github.owner.ocaps.core.events.IslandEvent
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandPayload

/**
 * Pure formatting and mapping utilities for active media playback sessions.
 */
object MediaStateFormatter {
    const val MEDIA_EVENT_ID = "media_active_session"
    const val ACTION_PLAY_PAUSE = "media_play_pause"
    const val ACTION_NEXT = "media_next"
    const val ACTION_PREVIOUS = "media_prev"
    const val ACTION_OPEN = "media_open"

    fun computePositionMs(
        basePositionMs: Long,
        lastUpdateElapsedMs: Long,
        currentElapsedMs: Long,
        playbackSpeed: Float,
        isPlaying: Boolean,
        durationMs: Long,
    ): Long {
        val raw =
            if (!isPlaying || lastUpdateElapsedMs <= 0L) {
                basePositionMs
            } else {
                val delta = (currentElapsedMs - lastUpdateElapsedMs).coerceAtLeast(0L)
                basePositionMs + (delta * playbackSpeed.coerceAtLeast(0f)).toLong()
            }
        val nonNegative = raw.coerceAtLeast(0L)
        return if (durationMs > 0L) nonNegative.coerceAtMost(durationMs) else nonNegative
    }

    fun formatTime(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L)) / 1_000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return "%d:%02d".format(minutes, seconds)
    }

    fun isPlaybackActiveState(state: Int): Boolean =
        state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING

    fun isPlaybackEndedState(state: Int): Boolean =
        state == PlaybackState.STATE_NONE || state == PlaybackState.STATE_STOPPED

    @Suppress("LongParameterList")
    fun buildMediaEvent(
        packageName: String,
        title: String,
        artist: String,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        accentColorArgb: Long = 0xFF38BDF8L,
    ): IslandEvent {
        val badge =
            if (durationMs > 0L) {
                formatTime(positionMs)
            } else if (isPlaying) {
                "Playing"
            } else {
                "Paused"
            }
        val playPauseAction =
            if (isPlaying) {
                IslandAction(ACTION_PLAY_PAUSE, "Pause", ActionIconKey.PAUSE, isPrimary = true)
            } else {
                IslandAction(ACTION_PLAY_PAUSE, "Play", ActionIconKey.PLAY, isPrimary = true)
            }
        return IslandEvent(
            id = MEDIA_EVENT_ID,
            type = IslandEventType.MEDIA,
            priority = IslandEventType.MEDIA.defaultPriority,
            ttlMs = null,
            payload =
                IslandPayload.Media(
                    packageName = packageName,
                    title = title.ifBlank { "Playing Media" },
                    subtitle = artist,
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    badgeText = badge,
                    accentColorArgb = accentColorArgb,
                ),
            actions =
                listOf(
                    IslandAction(ACTION_PREVIOUS, "Prev", ActionIconKey.PREVIOUS),
                    playPauseAction,
                    IslandAction(ACTION_NEXT, "Next", ActionIconKey.NEXT),
                    IslandAction(ACTION_OPEN, "Open", ActionIconKey.OPEN),
                ),
        )
    }
}
