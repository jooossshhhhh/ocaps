package io.github.owner.ocaps.feature.notifications

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class NotificationsModuleInfoTest {
    @Test
    fun `module identifier matches expected name`() {
        NotificationsModuleInfo.MODULE_NAME shouldBe "feature-notifications"
    }
}
