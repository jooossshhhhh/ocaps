package io.github.owner.ocaps.core.overlay.autohide

import app.cash.turbine.test
import io.github.owner.ocaps.core.overlay.preferences.AutoHideRules
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class AutoHideMonitorTest {
    @Test
    fun `evaluates active auto-hide conditions respecting rule toggles`() =
        runTest {
            val monitor = AutoHideMonitor()

            monitor.signals.test {
                awaitItem() shouldBe AutoHideSignals()

                monitor.updateLandscape(true)
                val landscapeSignals = awaitItem()
                monitor.evaluate(AutoHideRules(hideInLandscape = true), landscapeSignals) shouldBe
                    AutoHideReason.LANDSCAPE
                monitor.evaluate(AutoHideRules(hideInLandscape = false), landscapeSignals) shouldBe null

                monitor.updateWindowState(
                    isFullscreen = true,
                    isGameForeground = true,
                    isImeVisible = true,
                    foregroundPackage = "com.example.game",
                )
                val richSignals = awaitItem()
                monitor.evaluate(
                    AutoHideRules(
                        hideInLandscape = false,
                        hideOnKeyboard = true,
                        hideInGames = true,
                        hideInFullscreen = true,
                    ),
                    richSignals,
                ) shouldBe AutoHideReason.KEYBOARD

                monitor.updateKeyguardLocked(true)
                val lockedSignals = awaitItem()
                monitor.evaluate(AutoHideRules(), lockedSignals) shouldBe AutoHideReason.LOCK_SCREEN
            }
        }
}
