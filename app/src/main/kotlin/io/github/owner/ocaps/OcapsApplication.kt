package io.github.owner.ocaps

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import io.github.owner.ocaps.core.overlay.recovery.RecoveryStateStore
import io.github.owner.ocaps.core.overlay.recovery.ServiceWatchdogJobService
import io.github.owner.ocaps.core.overlay.service.OverlayForegroundService

/**
 * Application entry point for Ocaps, initializing the Hilt dependency graph and scheduling
 * recovery checks if the overlay service was killed unexpectedly between process launches.
 */
@HiltAndroidApp
class OcapsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (RecoveryStateStore.wasKilledUnexpectedly(this, OverlayForegroundService.isRunning)) {
            ServiceWatchdogJobService.scheduleQuickCheck(this)
        }
    }
}
