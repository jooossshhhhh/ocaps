package io.github.owner.ocaps.core.overlay.recovery

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.kotest.matchers.shouldBe
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RecoveryStateStoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun resetState() {
        RecoveryStateStore.markCleanStop(context)
    }

    @Test
    fun `fresh or cleanly stopped state does not report unexpected kill`() {
        RecoveryStateStore.shouldBeRunning(context) shouldBe false
        RecoveryStateStore.wasKilledUnexpectedly(context, isCurrentlyRunning = false) shouldBe false
    }

    @Test
    fun `active state with stopped service flags unexpected termination`() {
        RecoveryStateStore.markServiceActive(context)

        RecoveryStateStore.shouldBeRunning(context) shouldBe true
        RecoveryStateStore.wasKilledUnexpectedly(context, isCurrentlyRunning = false) shouldBe true
        RecoveryStateStore.wasKilledUnexpectedly(context, isCurrentlyRunning = true) shouldBe false
    }

    @Test
    fun `clean stop clears active recovery flag`() {
        RecoveryStateStore.markServiceActive(context)
        RecoveryStateStore.markCleanStop(context)

        RecoveryStateStore.shouldBeRunning(context) shouldBe false
        RecoveryStateStore.wasKilledUnexpectedly(context, isCurrentlyRunning = false) shouldBe false
    }
}
