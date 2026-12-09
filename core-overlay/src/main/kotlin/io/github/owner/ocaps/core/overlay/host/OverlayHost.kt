package io.github.owner.ocaps.core.overlay.host

import android.view.View
import android.view.WindowManager
import kotlinx.coroutines.flow.StateFlow

/**
 * Active overlay hosting strategy.
 */
enum class OverlayHostMode {
    /** Draws via [android.view.WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY] over the status bar. */
    ACCESSIBILITY,

    /** Fallback using [android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY]. */
    APPLICATION_OVERLAY,

    /** Neither AccessibilityService nor SYSTEM_ALERT_WINDOW is currently active/granted. */
    UNAVAILABLE,
}

/**
 * Abstraction over Android overlay window hosting mechanisms.
 */
interface OverlayHost {
    val mode: OverlayHostMode
    val isReady: StateFlow<Boolean>

    fun attach(
        view: View,
        params: WindowManager.LayoutParams,
    ): Boolean

    fun updateLayout(
        view: View,
        params: WindowManager.LayoutParams,
    ): Boolean

    fun detach(view: View)
}
