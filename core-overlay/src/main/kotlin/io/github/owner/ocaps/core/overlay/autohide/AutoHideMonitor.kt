package io.github.owner.ocaps.core.overlay.autohide

import io.github.owner.ocaps.core.overlay.preferences.AutoHideRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Snapshot of current device UI signals that may suppress the overlay.
 */
data class AutoHideSignals(
    val isLandscape: Boolean = false,
    val isFullscreen: Boolean = false,
    val isGameForeground: Boolean = false,
    val isImeVisible: Boolean = false,
    val isKeyguardLocked: Boolean = false,
    val foregroundPackage: String? = null,
)

/**
 * Specific active condition causing the capsule overlay to auto-hide.
 */
enum class AutoHideReason {
    LANDSCAPE,
    FULLSCREEN,
    GAME,
    KEYBOARD,
    LOCK_SCREEN,
}

/**
 * Aggregates orientation, lock screen, IME, fullscreen, and foreground-game signals
 * into a single deterministic auto-hide evaluation.
 */
@Singleton
class AutoHideMonitor
    @Inject
    constructor() {
        private val _signals = MutableStateFlow(AutoHideSignals())
        val signals: StateFlow<AutoHideSignals> = _signals.asStateFlow()

        fun updateLandscape(landscape: Boolean) {
            _signals.update { it.copy(isLandscape = landscape) }
        }

        fun updateKeyguardLocked(locked: Boolean) {
            _signals.update { it.copy(isKeyguardLocked = locked) }
        }

        fun updateWindowState(
            isFullscreen: Boolean,
            isGameForeground: Boolean,
            isImeVisible: Boolean,
            foregroundPackage: String?,
        ) {
            _signals.update {
                it.copy(
                    isFullscreen = isFullscreen,
                    isGameForeground = isGameForeground,
                    isImeVisible = isImeVisible,
                    foregroundPackage = foregroundPackage,
                )
            }
        }

        /**
         * Evaluates the highest-priority [AutoHideReason] active for [rules] and [snapshot],
         * or `null` when the capsule should remain visible.
         */
        fun evaluate(
            rules: AutoHideRules,
            snapshot: AutoHideSignals = _signals.value,
        ): AutoHideReason? =
            when {
                rules.hideOnLockScreen && snapshot.isKeyguardLocked -> AutoHideReason.LOCK_SCREEN
                rules.hideInLandscape && snapshot.isLandscape -> AutoHideReason.LANDSCAPE
                rules.hideOnKeyboard && snapshot.isImeVisible -> AutoHideReason.KEYBOARD
                rules.hideInGames && snapshot.isGameForeground -> AutoHideReason.GAME
                rules.hideInFullscreen && snapshot.isFullscreen -> AutoHideReason.FULLSCREEN
                else -> null
            }
    }
