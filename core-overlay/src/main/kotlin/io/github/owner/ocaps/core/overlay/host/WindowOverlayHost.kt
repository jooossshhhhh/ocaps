package io.github.owner.ocaps.core.overlay.host

import android.content.Context
import android.hardware.display.DisplayManager
import android.provider.Settings
import android.util.Log
import android.view.Display
import android.view.View
import android.view.WindowManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Collections
import java.util.WeakHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fallback [OverlayHost] using `TYPE_APPLICATION_OVERLAY` via `SYSTEM_ALERT_WINDOW`.
 * Supports multiple concurrent overlay windows (draw canvas + touch target).
 */
@Singleton
class WindowOverlayHost
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : OverlayHost {
        override val mode: OverlayHostMode = OverlayHostMode.APPLICATION_OVERLAY

        private val _isReady = MutableStateFlow(Settings.canDrawOverlays(context))
        override val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

        private var windowContext: Context? = null
        private val attachedViews: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())

        fun refreshPermissionState(): Boolean {
            val granted = Settings.canDrawOverlays(context)
            _isReady.value = granted
            return granted
        }

        fun overlayContext(): Context {
            windowContext?.let { return it }
            val displayManager = context.getSystemService(DisplayManager::class.java)
            val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            val created =
                if (display != null) {
                    context
                        .createDisplayContext(display)
                        .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
                } else {
                    context
                }
            windowContext = created
            return created
        }

        override fun attach(
            view: View,
            params: WindowManager.LayoutParams,
        ): Boolean {
            if (!refreshPermissionState()) return false
            val windowManager = overlayContext().getSystemService(WindowManager::class.java) ?: return false
            val appOverlayParams =
                WindowManager.LayoutParams().apply {
                    copyFrom(params)
                    type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                }
            return runCatching {
                if (view.isAttachedToWindow) {
                    windowManager.updateViewLayout(view, appOverlayParams)
                } else {
                    windowManager.addView(view, appOverlayParams)
                }
                attachedViews.add(view)
                true
            }.onFailure { err ->
                Log.w(TAG, "Failed to attach application overlay", err)
            }.getOrDefault(false)
        }

        override fun updateLayout(
            view: View,
            params: WindowManager.LayoutParams,
        ): Boolean {
            val windowManager = overlayContext().getSystemService(WindowManager::class.java) ?: return false
            if (!view.isAttachedToWindow) return false
            val appOverlayParams =
                WindowManager.LayoutParams().apply {
                    copyFrom(params)
                    type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                }
            return runCatching {
                windowManager.updateViewLayout(view, appOverlayParams)
                true
            }.onFailure { err ->
                Log.w(TAG, "Failed to update application overlay layout", err)
            }.getOrDefault(false)
        }

        override fun detach(view: View) {
            val windowManager = overlayContext().getSystemService(WindowManager::class.java)
            runCatching {
                if (view.isAttachedToWindow) {
                    windowManager?.removeViewImmediate(view)
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed to detach application overlay", err)
            }
            attachedViews.remove(view)
        }

        private companion object {
            const val TAG = "OcapsWindowHost"
        }
    }
