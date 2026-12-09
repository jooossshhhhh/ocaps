package io.github.owner.ocaps.feature.charging

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ChargingModuleInfoTest {
    @Test
    fun `module identifier matches expected name`() {
        ChargingModuleInfo.MODULE_NAME shouldBe "feature-charging"
    }
}
