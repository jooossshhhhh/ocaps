package io.github.owner.ocaps.core.overlay.recovery

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import io.github.owner.ocaps.core.overlay.service.OverlayForegroundService

/**
 * Lightweight [JobService] watchdog verifying that [OverlayForegroundService] remains alive
 * when enabled, restarting it or raising the recovery notification if ColorOS terminated it.
 */
class ServiceWatchdogJobService : JobService() {
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onStartJob(params: JobParameters?): Boolean {
        val killed =
            RecoveryStateStore.wasKilledUnexpectedly(
                context = applicationContext,
                isCurrentlyRunning = OverlayForegroundService.isRunning,
            )
        if (!killed) return false

        val started =
            runCatching {
                OverlayForegroundService.start(applicationContext)
                true
            }.getOrDefault(false)

        if (!started) {
            RecoveryNotificationHelper.showServiceStoppedNotification(applicationContext)
            return false
        }

        mainHandler.postDelayed(
            {
                if (!OverlayForegroundService.isRunning) {
                    RecoveryNotificationHelper.showServiceStoppedNotification(applicationContext)
                }
                jobFinished(params, false)
            },
            CONFIRM_DELAY_MS,
        )
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        mainHandler.removeCallbacksAndMessages(null)
        return false
    }

    companion object {
        private const val PERIODIC_JOB_ID = 4101
        private const val ONESHOT_JOB_ID = 4102
        private const val WATCHDOG_INTERVAL_MS = 15 * 60_000L
        private const val ONESHOT_DELAY_MS = 2_000L
        private const val CONFIRM_DELAY_MS = 1_500L

        fun schedulePeriodic(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            val info =
                JobInfo
                    .Builder(
                        PERIODIC_JOB_ID,
                        ComponentName(context, ServiceWatchdogJobService::class.java),
                    ).setPeriodic(WATCHDOG_INTERVAL_MS)
                    .setPersisted(true)
                    .build()
            runCatching { scheduler.schedule(info) }
        }

        fun scheduleQuickCheck(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            val info =
                JobInfo
                    .Builder(
                        ONESHOT_JOB_ID,
                        ComponentName(context, ServiceWatchdogJobService::class.java),
                    ).setMinimumLatency(ONESHOT_DELAY_MS)
                    .setOverrideDeadline(ONESHOT_DELAY_MS * 3)
                    .build()
            runCatching { scheduler.schedule(info) }
        }

        fun cancelAll(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            runCatching {
                scheduler.cancel(PERIODIC_JOB_ID)
                scheduler.cancel(ONESHOT_JOB_ID)
            }
        }
    }
}
