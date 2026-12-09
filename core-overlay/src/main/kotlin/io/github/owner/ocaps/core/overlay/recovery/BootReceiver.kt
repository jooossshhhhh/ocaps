package io.github.owner.ocaps.core.overlay.recovery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettingsRepository
import io.github.owner.ocaps.core.overlay.service.OverlayForegroundService
import javax.inject.Inject

/**
 * Restarts [OverlayForegroundService] after device reboot or app update when enabled,
 * falling back to the recovery notification if Android restricts background FGS startup.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {
    @Inject
    lateinit var settingsRepository: OverlaySettingsRepository

    override fun onReceive(
        context: Context,
        intent: Intent?,
    ) {
        val action = intent?.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val shouldRun =
            RecoveryStateStore.shouldBeRunning(context) ||
                settingsRepository.settings.value.overlayEnabled
        if (!shouldRun) return

        val started =
            runCatching {
                OverlayForegroundService.start(context)
                true
            }.getOrDefault(false)

        if (!started) {
            RecoveryNotificationHelper.showServiceStoppedNotification(context)
        }
        ServiceWatchdogJobService.schedulePeriodic(context)
    }

    private companion object {
        val SUPPORTED_ACTIONS =
            setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                "android.intent.action.QUICKBOOT_POWERON",
            )
    }
}
