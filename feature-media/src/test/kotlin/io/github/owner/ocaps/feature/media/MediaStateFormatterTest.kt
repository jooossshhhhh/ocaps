package io.github.owner.ocaps.feature.media

import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandPayload
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class MediaStateFormatterTest {
    @Test
    fun `interpolates playback position while playing and freezes when paused`() {
        val playingPos =
            MediaStateFormatter.computePositionMs(
                basePositionMs = 10_000L,
                lastUpdateElapsedMs = 1_000L,
                currentElapsedMs = 6_000L,
                playbackSpeed = 1.0f,
                isPlaying = true,
                durationMs = 120_000L,
            )
        playingPos shouldBe 15_000L

        val clampedPos =
            MediaStateFormatter.computePositionMs(
                basePositionMs = 118_000L,
                lastUpdateElapsedMs = 1_000L,
                currentElapsedMs = 10_000L,
                playbackSpeed = 1.0f,
                isPlaying = true,
                durationMs = 120_000L,
            )
        clampedPos shouldBe 120_000L

        val pausedPos =
            MediaStateFormatter.computePositionMs(
                basePositionMs = 42_000L,
                lastUpdateElapsedMs = 1_000L,
                currentElapsedMs = 10_000L,
                playbackSpeed = 1.0f,
                isPlaying = false,
                durationMs = 120_000L,
            )
        pausedPos shouldBe 42_000L
    }

    @Test
    fun `builds persistent media event with formatted time badge and transport actions`() {
        val event =
            MediaStateFormatter.buildMediaEvent(
                packageName = "com.example.player",
                title = "Echoes",
                artist = "Artist",
                isPlaying = true,
                positionMs = 65_000L,
                durationMs = 180_000L,
            )

        event.type shouldBe IslandEventType.MEDIA
        event.ttlMs shouldBe null
        val payload = event.payload as IslandPayload.Media
        payload.badgeText shouldBe "1:05"
        event.actions.map { it.id } shouldBe
            listOf(
                MediaStateFormatter.ACTION_PREVIOUS,
                MediaStateFormatter.ACTION_PLAY_PAUSE,
                MediaStateFormatter.ACTION_NEXT,
                MediaStateFormatter.ACTION_OPEN,
            )
    }
}
