package io.github.owner.ocaps

import io.github.owner.ocaps.core.events.EventsModuleInfo
import io.github.owner.ocaps.core.overlay.OverlayModuleInfo
import io.github.owner.ocaps.feature.charging.ChargingModuleInfo
import io.github.owner.ocaps.feature.media.MediaModuleInfo
import io.github.owner.ocaps.feature.notifications.NotificationsModuleInfo
import io.github.owner.ocaps.feature.timer.TimerModuleInfo
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ModuleWiringTest {
    @Test
    fun `all feature and core modules are wired`() {
        EventsModuleInfo.MODULE_NAME shouldBe "core-events"
        OverlayModuleInfo.MODULE_NAME shouldBe "core-overlay"
        NotificationsModuleInfo.MODULE_NAME shouldBe "feature-notifications"
        MediaModuleInfo.MODULE_NAME shouldBe "feature-media"
        ChargingModuleInfo.MODULE_NAME shouldBe "feature-charging"
        TimerModuleInfo.MODULE_NAME shouldBe "feature-timer"
    }
}
