package io.github.owner.ocaps.core.overlay.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import io.github.owner.ocaps.core.events.FeatureMonitor
import io.github.owner.ocaps.core.overlay.R
import io.github.owner.ocaps.core.overlay.autohide.AutoHideMonitor
import io.github.owner.ocaps.core.overlay.bridge.StateMachineOverlayBridge
import io.github.owner.ocaps.core.overlay.recovery.RecoveryNotificationHelper
import io.github.owner.ocaps.core.overlay.recovery.RecoveryStateStore
import io.github.owner.ocaps.core.overlay.recovery.ServiceWatchdogJobService
import javax.inject.Inject

/**
 * Restart-safe foreground service hosting the Ocaps overlay controller, rotation listener,
 * and lockscreen state observer.
 */
@AndroidEntryPoint
class OverlayForegroundService : Service() {
    @Inject
    lateinit var overlayController: OverlayController

    @Inject
    lateinit var stateMachineBridge: StateMachineOverlayBridge

    @Inject
    lateinit var autoHideMonitor: AutoHideMonitor

    @Inject
    lateinit var featureMonitors: Set<@JvmSuppressWildcards FeatureMonitor>

    private var displayListenerRegistered = false
    private var lockReceiverRegistered = false

    private val displayListener =
        object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit

            override fun onDisplayRemoved(displayId: Int) = Unit

            override fun onDisplayChanged(displayId: Int) {
                overlayController.onDisplayChanged()
            }
        }

    private val lockScreenReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?,
            ) {
                refreshKeyguardState()
            }
        }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        RecoveryStateStore.markServiceActive(this)
        RecoveryNotificationHelper.dismiss(this)
        ServiceWatchdogJobService.schedulePeriodic(this)
        ensureNotificationChannel()
        startAsForeground()
        registerListeners()
        refreshKeyguardState()
        autoHideMonitor.updateLandscape(
            resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
        )
        stateMachineBridge.start()
        overlayController.start()
        featureMonitors.forEach { it.start() }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                RecoveryStateStore.markCleanStop(this)
                ServiceWatchdogJobService.cancelAll(this)
                RecoveryNotificationHelper.dismiss(this)
                overlayController.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            else -> {
                RecoveryStateStore.markServiceActive(this)
                RecoveryNotificationHelper.dismiss(this)
                startAsForeground()
                overlayController.reattachOrUpdate()
                featureMonitors.forEach { it.refresh() }
            }
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (RecoveryStateStore.shouldBeRunning(this)) {
            ServiceWatchdogJobService.scheduleQuickCheck(this)
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        autoHideMonitor.updateLandscape(
            newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE,
        )
        overlayController.onDisplayChanged()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        isRunning = false
        if (RecoveryStateStore.shouldBeRunning(this)) {
            ServiceWatchdogJobService.scheduleQuickCheck(this)
        }
        unregisterListeners()
        featureMonitors.forEach { it.stop() }
        stateMachineBridge.stop()
        overlayController.stop()
        super.onDestroy()
    }

    private fun startAsForeground() {
        val notification = buildForegroundNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel =
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.ocaps_service_channel_name),
                    NotificationManager.IMPORTANCE_MIN,
                ).apply {
                    description = getString(R.string.ocaps_service_channel_desc)
                    setShowBadge(false)
                }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(): Notification =
        NotificationCompat
            .Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle(getString(R.string.ocaps_service_notif_title))
            .setContentText(getString(R.string.ocaps_service_notif_body))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()

    private fun registerListeners() {
        if (!displayListenerRegistered) {
            getSystemService(DisplayManager::class.java)
                ?.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
            displayListenerRegistered = true
        }
        if (!lockReceiverRegistered) {
            val filter =
                IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_OFF)
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_USER_PRESENT)
                }
            ContextCompat.registerReceiver(
                this,
                lockScreenReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            lockReceiverRegistered = true
        }
    }

    private fun unregisterListeners() {
        if (displayListenerRegistered) {
            getSystemService(DisplayManager::class.java)?.unregisterDisplayListener(displayListener)
            displayListenerRegistered = false
        }
        if (lockReceiverRegistered) {
            runCatching { unregisterReceiver(lockScreenReceiver) }
            lockReceiverRegistered = false
        }
    }

    private fun refreshKeyguardState() {
        val keyguard = getSystemService(KeyguardManager::class.java)
        autoHideMonitor.updateKeyguardLocked(keyguard?.isKeyguardLocked == true)
    }

    companion object {
        const val CHANNEL_ID = "ocaps_overlay_service"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "io.github.owner.ocaps.action.START_OVERLAY"
        const val ACTION_STOP = "io.github.owner.ocaps.action.STOP_OVERLAY"

        @Volatile
        var isRunning: Boolean = false
            private set

        fun start(context: Context) {
            val intent =
                Intent(context, OverlayForegroundService::class.java).apply {
                    action = ACTION_START
                }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent =
                Intent(context, OverlayForegroundService::class.java).apply {
                    action = ACTION_STOP
                }
            context.startService(intent)
        }
    }
}
