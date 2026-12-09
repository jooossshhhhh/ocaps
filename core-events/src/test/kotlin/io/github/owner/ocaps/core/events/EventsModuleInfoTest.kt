package io.github.owner.ocaps.core.events

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class EventsModuleInfoTest {
    @Test
    fun `module identifier matches expected name`() {
        EventsModuleInfo.MODULE_NAME shouldBe "core-events"
    }
}
