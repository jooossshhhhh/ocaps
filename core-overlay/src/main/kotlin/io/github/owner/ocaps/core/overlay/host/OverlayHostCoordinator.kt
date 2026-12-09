package io.github.owner.ocaps.core.overlay.host

import android.view.View
import android.view.WindowManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates overlay attachment across [AccessibilityOverlayHost] (preferred) and
 * [WindowOverlayHost] (fallback), handling seamless handoff if permissions change at runtime.
 */
@Singleton
class OverlayHostCoordinator
    @Inject
    constructor(
        val accessibilityHost: AccessibilityOverlayHost,
        val windowHost: WindowOverlayHost,
    ) {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        private var activeHost: OverlayHost? = null
        private val _attachedMode = MutableStateFlow(OverlayHostMode.UNAVAILABLE)
        val attachedMode: StateFlow<OverlayHostMode> = _attachedMode.asStateFlow()

        val preferredMode: StateFlow<OverlayHostMode> =
            combine(
                accessibilityHost.isReady,
                windowHost.isReady,
            ) { a11yReady, windowReady ->
                when {
                    a11yReady -> OverlayHostMode.ACCESSIBILITY
                    windowReady -> OverlayHostMode.APPLICATION_OVERLAY
                    else -> OverlayHostMode.UNAVAILABLE
                }
            }.stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = resolvePreferredHost()?.mode ?: OverlayHostMode.UNAVAILABLE,
            )

        fun refreshCapabilities() {
            windowHost.refreshPermissionState()
        }

        fun attachOrUpdate(
            view: View,
            params: WindowManager.LayoutParams,
        ): Boolean {
            windowHost.refreshPermissionState()
            val targetHost = resolvePreferredHost()
            if (targetHost == null) {
                detach(view)
                return false
            }

            if (activeHost != null && activeHost !== targetHost) {
                activeHost?.detach(view)
                activeHost = null
            }

            val attached =
                if (activeHost === targetHost && view.isAttachedToWindow) {
                    targetHost.updateLayout(view, params)
                } else {
                    targetHost.attach(view, params)
                }

            if (attached) {
                activeHost = targetHost
                _attachedMode.value = targetHost.mode
            } else {
                activeHost = null
                _attachedMode.value = OverlayHostMode.UNAVAILABLE
            }
            return attached
        }

        fun detach(view: View) {
            activeHost?.detach(view)
            accessibilityHost.detach(view)
            windowHost.detach(view)
            activeHost = null
            _attachedMode.value = OverlayHostMode.UNAVAILABLE
        }

        private fun resolvePreferredHost(): OverlayHost? =
            when {
                accessibilityHost.isReady.value -> accessibilityHost
                windowHost.isReady.value -> windowHost
                else -> null
            }
    }
