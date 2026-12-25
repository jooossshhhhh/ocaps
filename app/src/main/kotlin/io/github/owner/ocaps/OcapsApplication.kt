package io.github.owner.ocaps

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import io.github.owner.ocaps.core.overlay.recovery.RecoveryStateStore
import io.github.owner.ocaps.core.overlay.recovery.ServiceWatchdogJobService
import io.github.owner.ocaps.core.overlay.service.IdleQuickActionExecutor
import io.github.owner.ocaps.core.overlay.service.IdleTimerStarter
import io.github.owner.ocaps.core.overlay.service.OverlayForegroundService
import io.github.owner.ocaps.feature.timer.TimerEngine
import javax.inject.Inject

/**
 * Application entry point for Ocaps, initializing the Hilt dependency graph, binding
 * idle capsule quick-timer triggers, and scheduling recovery checks if ColorOS killed the service.
 */
@HiltAndroidApp
class OcapsApplication : Application() {
    @Inject
    lateinit var timerEngine: TimerEngine

    @Inject
    lateinit var idleQuickActionExecutor: IdleQuickActionExecutor

    override fun onCreate() {
        super.onCreate()
        idleQuickActionExecutor.bindTimerStarter(
            object : IdleTimerStarter {
                override fun startQuickCountdown(durationMs: Long) {
                    timerEngine.startCountdown(durationMs, "Quick Timer")
                }

                override fun startQuickStopwatch() {
                    timerEngine.startStopwatch("Stopwatch")
                }
            },
        )
        if (RecoveryStateStore.wasKilledUnexpectedly(this, OverlayForegroundService.isRunning)) {
            ServiceWatchdogJobService.scheduleQuickCheck(this)
        }
    }
}
