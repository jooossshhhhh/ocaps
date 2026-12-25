package io.github.owner.ocaps.core.overlay.host

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.util.Log
import android.view.View
import android.view.WindowManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Primary [OverlayHost] backed by [AccessibilityService] using `TYPE_ACCESSIBILITY_OVERLAY`
 * so the capsule can render directly over the status bar and top-left camera hole on ColorOS.
 * Supports multiple concurrent overlay windows (draw canvas + touch target).
 */
@Singleton
class AccessibilityOverlayHost
    @Inject
    constructor() : OverlayHost {
        override val mode: OverlayHostMode = OverlayHostMode.ACCESSIBILITY

        private val _isReady = MutableStateFlow(false)
        override val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

        private var serviceRef: WeakReference<AccessibilityService>? = null
        private val attachedViews: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())

        fun bindService(service: AccessibilityService) {
            serviceRef = WeakReference(service)
            _isReady.value = true
        }

        fun unbindService(service: AccessibilityService) {
            if (serviceRef?.get() === service) {
                attachedViews.toList().forEach { detach(it) }
                attachedViews.clear()
                serviceRef = null
                _isReady.value = false
            }
        }

        /**
         * Performs an Android global accessibility action (such as locking the screen or taking a screenshot)
         * triggered from the expanded Idle Quick Panel.
         */
        fun performGlobalAction(action: Int): Boolean =
            runCatching {
                serviceRef?.get()?.performGlobalAction(action) == true
            }.getOrDefault(false)

        override fun attach(
            view: View,
            params: WindowManager.LayoutParams,
        ): Boolean {
            val windowManager = currentWindowManager() ?: return false
            val a11yParams =
                WindowManager.LayoutParams().apply {
                    copyFrom(params)
                    type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                }
            return runCatching {
                if (view.isAttachedToWindow) {
                    windowManager.updateViewLayout(view, a11yParams)
                } else {
                    windowManager.addView(view, a11yParams)
                }
                attachedViews.add(view)
                true
            }.onFailure { err ->
                Log.w(TAG, "Failed to attach accessibility overlay", err)
            }.getOrDefault(false)
        }

        override fun updateLayout(
            view: View,
            params: WindowManager.LayoutParams,
        ): Boolean {
            val windowManager = currentWindowManager() ?: return false
            if (!view.isAttachedToWindow) return false
            val a11yParams =
                WindowManager.LayoutParams().apply {
                    copyFrom(params)
                    type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                }
            return runCatching {
                windowManager.updateViewLayout(view, a11yParams)
                true
            }.onFailure { err ->
                Log.w(TAG, "Failed to update accessibility overlay layout", err)
            }.getOrDefault(false)
        }

        override fun detach(view: View) {
            val windowManager = currentWindowManager()
            runCatching {
                if (view.isAttachedToWindow) {
                    windowManager?.removeViewImmediate(view)
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed to detach accessibility overlay", err)
            }
            attachedViews.remove(view)
        }

        private fun currentWindowManager(): WindowManager? {
            val service = serviceRef?.get() ?: return null
            return service.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        }

        private companion object {
            const val TAG = "OcapsA11yHost"
        }
    }
