package io.github.owner.ocaps.feature.media

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class MediaModuleInfoTest {
    @Test
    fun `module identifier matches expected name`() {
        MediaModuleInfo.MODULE_NAME shouldBe "feature-media"
    }
}
