package io.github.owner.ocaps.core.overlay.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import dagger.hilt.android.AndroidEntryPoint
import io.github.owner.ocaps.core.overlay.autohide.AutoHideMonitor
import io.github.owner.ocaps.core.overlay.host.AccessibilityOverlayHost
import javax.inject.Inject

/**
 * AccessibilityService providing `TYPE_ACCESSIBILITY_OVERLAY` window attachment (above the
 * ColorOS status bar) and lightweight foreground-window signals for auto-hide rules.
 *
 * Ocaps never reads screen text, keystrokes, or window contents.
 */
@AndroidEntryPoint
class OcapsAccessibilityService : AccessibilityService() {
    @Inject
    lateinit var accessibilityHost: AccessibilityOverlayHost

    @Inject
    lateinit var overlayController: OverlayController

    @Inject
    lateinit var autoHideMonitor: AutoHideMonitor

    override fun onServiceConnected() {
        super.onServiceConnected()
        accessibilityHost.bindService(this)
        autoHideMonitor.updateLandscape(
            resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
        )
        overlayController.reattachOrUpdate()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val type = event?.eventType ?: return
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) {
            return
        }
        evaluateWindowSignals(event.packageName?.toString())
    }

    override fun onInterrupt() {
        // No spoken/feedback stream used.
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        autoHideMonitor.updateLandscape(
            newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE,
        )
        overlayController.onDisplayChanged()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        accessibilityHost.unbindService(this)
        overlayController.reattachOrUpdate()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        accessibilityHost.unbindService(this)
        super.onDestroy()
    }

    private fun evaluateWindowSignals(eventPackage: String?) {
        val activeWindows = runCatching { windows }.getOrNull().orEmpty()
        val imeVisible = activeWindows.any { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }
        val appPackage =
            eventPackage ?: activeWindows
                .firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isActive }
                ?.root
                ?.packageName
                ?.toString()

        val hasStatusBar =
            activeWindows.any { window ->
                if (window.type != AccessibilityWindowInfo.TYPE_SYSTEM) return@any false
                val rect = android.graphics.Rect()
                window.getBoundsInScreen(rect)
                rect.top == 0 && rect.height() in 1..220
            }

        val windowBounds = getSystemService(WindowManager::class.java)?.currentWindowMetrics?.bounds
        val appCoversScreen =
            if (windowBounds != null) {
                activeWindows.any { window ->
                    if (window.type != AccessibilityWindowInfo.TYPE_APPLICATION) return@any false
                    val rect = android.graphics.Rect()
                    window.getBoundsInScreen(rect)
                    rect.top <= 0 && rect.height() >= windowBounds.height() - 10
                }
            } else {
                false
            }

        val isFullscreen = appCoversScreen && !hasStatusBar && activeWindows.isNotEmpty()
        val isGame = isGamePackage(appPackage)

        autoHideMonitor.updateWindowState(
            isFullscreen = isFullscreen,
            isGameForeground = isGame,
            isImeVisible = imeVisible,
            foregroundPackage = appPackage,
        )
    }

    private fun isGamePackage(packageName: String?): Boolean {
        if (packageName.isNullOrBlank() || packageName == this.packageName) return false
        return runCatching {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            appInfo.category == ApplicationInfo.CATEGORY_GAME
        }.getOrDefault(false)
    }
}
