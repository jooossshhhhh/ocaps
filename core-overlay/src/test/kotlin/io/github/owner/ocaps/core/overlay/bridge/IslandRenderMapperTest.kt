package io.github.owner.ocaps.core.overlay.bridge

import io.github.owner.ocaps.core.events.ActionIconKey
import io.github.owner.ocaps.core.events.IslandAction
import io.github.owner.ocaps.core.events.IslandEvent
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandPayload
import io.github.owner.ocaps.core.events.IslandUiState
import io.github.owner.ocaps.core.events.IslandVisualState
import io.github.owner.ocaps.core.overlay.ui.CapsuleIconKey
import io.kotest.matchers.floats.shouldBeWithinPercentageOf
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class IslandRenderMapperTest {
    @Test
    fun `maps idle state with null active event`() {
        val model = IslandRenderMapper.toRenderModel(IslandUiState(visualState = IslandVisualState.IDLE))
        model.visualState shouldBe IslandVisualState.IDLE
        model.eventId shouldBe null
    }

    @Test
    fun `maps media event with playback progress and waveform flag`() {
        val event =
            IslandEvent(
                id = "media_test",
                type = IslandEventType.MEDIA,
                payload =
                    IslandPayload.Media(
                        packageName = "com.example.player",
                        title = "Track Title",
                        subtitle = "Artist Name",
                        isPlaying = true,
                        positionMs = 50_000L,
                        durationMs = 100_000L,
                    ),
                actions = listOf(IslandAction("pause", "Pause", ActionIconKey.PAUSE, isPrimary = true)),
            )

        val model =
            IslandRenderMapper.toRenderModel(
                IslandUiState(visualState = IslandVisualState.EXPANDED, activeEvent = event),
            )
        model.visualState shouldBe IslandVisualState.EXPANDED
        model.eventId shouldBe "media_test"
        model.showWaveform shouldBe true
        model.isPlayingWaveform shouldBe true
        model.progressFraction?.shouldBeWithinPercentageOf(0.5f, 0.01)
        model.actions.first().iconKey shouldBe CapsuleIconKey.PAUSE
    }
}
