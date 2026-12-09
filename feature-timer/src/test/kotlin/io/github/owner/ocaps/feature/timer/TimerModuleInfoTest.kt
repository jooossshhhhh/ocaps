package io.github.owner.ocaps.feature.timer

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class TimerModuleInfoTest {
    @Test
    fun `module identifier matches expected name`() {
        TimerModuleInfo.MODULE_NAME shouldBe "feature-timer"
    }
}
