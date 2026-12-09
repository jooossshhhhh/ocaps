package io.github.owner.ocaps.core.overlay

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class OverlayModuleInfoTest {
    @Test
    fun `module identifier matches expected name`() {
        OverlayModuleInfo.MODULE_NAME shouldBe "core-overlay"
    }
}
