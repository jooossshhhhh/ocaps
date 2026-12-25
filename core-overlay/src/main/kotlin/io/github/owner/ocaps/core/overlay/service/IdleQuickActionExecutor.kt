package io.github.owner.ocaps.core.overlay.service

import android.accessibilityservice.AccessibilityService
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.owner.ocaps.core.events.ActionIconKey
import io.github.owner.ocaps.core.events.IdleQuickAction
import io.github.owner.ocaps.core.events.IslandAction
import io.github.owner.ocaps.core.events.IslandEvent
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandPayload
import io.github.owner.ocaps.core.events.IslandStateMachine
import io.github.owner.ocaps.core.overlay.host.AccessibilityOverlayHost
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Callback bridge allowing `:feature-timer` to handle quick timer/stopwatch launches from the Idle Panel.
 */
interface IdleTimerStarter {
    fun startQuickCountdown(durationMs: Long)

    fun startQuickStopwatch()
}

/**
 * Executes offline hardware and system quick actions triggered from the expanded Idle Capsule Panel
 * (flashlight toggle & brightness, ringer cycle, Do Not Disturb, screen lock, quick timer/stopwatch).
 */
@Singleton
class IdleQuickActionExecutor
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val accessibilityHost: AccessibilityOverlayHost,
        private val stateMachine: IslandStateMachine,
    ) {
        private val _torchEnabled = MutableStateFlow(false)
        val torchEnabled: StateFlow<Boolean> = _torchEnabled.asStateFlow()

        private var torchLevel = 1
        private var torchMaxLevel = 1
        private var timerStarter: IdleTimerStarter? = null

        fun bindTimerStarter(starter: IdleTimerStarter) {
            timerStarter = starter
        }

        fun execute(action: IdleQuickAction) {
            when (action) {
                IdleQuickAction.TIMER -> {
                    stateMachine.collapse()
                    timerStarter?.startQuickCountdown(DEFAULT_QUICK_TIMER_MS)
                }

                IdleQuickAction.STOPWATCH -> {
                    stateMachine.collapse()
                    timerStarter?.startQuickStopwatch()
                }

                IdleQuickAction.FLASHLIGHT -> toggleFlashlight()
                IdleQuickAction.RINGER -> cycleRingerMode()
                IdleQuickAction.DND -> toggleDnd()
                IdleQuickAction.LOCK_SCREEN -> {
                    stateMachine.collapse()
                    accessibilityHost.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                }
            }
        }

        fun toggleFlashlight() {
            val cameraManager = context.getSystemService(CameraManager::class.java) ?: return
            val cameraId = findFlashCameraId(cameraManager) ?: return
            val next = !_torchEnabled.value
            runCatching {
                cameraManager.setTorchMode(cameraId, next)
                _torchEnabled.value = next
                torchMaxLevel = readMaxTorchLevel(cameraManager, cameraId)
                torchLevel = torchMaxLevel.coerceAtLeast(1)
                if (next) {
                    emitFlashlightEvent()
                } else {
                    stateMachine.remove(FLASHLIGHT_EVENT_ID)
                }
            }.onFailure { err ->
                Log.w(TAG, "Unable to toggle flashlight", err)
            }
        }

        fun setFlashlightBrightness(fraction: Float) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
            val cameraManager = context.getSystemService(CameraManager::class.java) ?: return
            val cameraId = findFlashCameraId(cameraManager) ?: return
            val maxLvl = readMaxTorchLevel(cameraManager, cameraId)
            if (maxLvl <= 1) return
            val level = (fraction.coerceIn(0.05f, 1f) * maxLvl).toInt().coerceIn(1, maxLvl)
            runCatching {
                cameraManager.turnOnTorchWithStrengthLevel(cameraId, level)
                _torchEnabled.value = true
                torchMaxLevel = maxLvl
                torchLevel = level
                emitFlashlightEvent()
            }.onFailure { err ->
                Log.w(TAG, "Unable to set torch brightness", err)
            }
        }

        fun turnOffFlashlight() {
            if (!_torchEnabled.value) {
                stateMachine.remove(FLASHLIGHT_EVENT_ID)
                return
            }
            toggleFlashlight()
        }

        private fun emitFlashlightEvent() {
            stateMachine.submit(
                IslandEvent(
                    id = FLASHLIGHT_EVENT_ID,
                    type = IslandEventType.FLASHLIGHT,
                    ttlMs = null,
                    payload =
                        IslandPayload.Flashlight(
                            brightnessLevel = torchLevel,
                            maxBrightnessLevel = torchMaxLevel,
                        ),
                    actions =
                        listOf(
                            IslandAction(
                                id = ACTION_TORCH_OFF,
                                label = "Turn Off",
                                iconKey = ActionIconKey.FLASHLIGHT,
                                isPrimary = true,
                            ),
                        ),
                ),
            )
        }

        private fun cycleRingerMode() {
            val audio = context.getSystemService(AudioManager::class.java) ?: return
            val nm = context.getSystemService(NotificationManager::class.java)
            val canSilent = nm?.isNotificationPolicyAccessGranted == true
            val next =
                when (audio.ringerMode) {
                    AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
                    AudioManager.RINGER_MODE_VIBRATE ->
                        if (canSilent) AudioManager.RINGER_MODE_SILENT else AudioManager.RINGER_MODE_NORMAL

                    else -> AudioManager.RINGER_MODE_NORMAL
                }
            runCatching { audio.ringerMode = next }
            val (label, icon, color) =
                when (next) {
                    AudioManager.RINGER_MODE_SILENT -> Triple("Silent", ActionIconKey.VOLUME_OFF, 0xFFEF4444L)
                    AudioManager.RINGER_MODE_VIBRATE -> Triple("Vibrate", ActionIconKey.VOLUME_OFF, 0xFFF59E0BL)
                    else -> Triple("Ring", ActionIconKey.VOLUME_UP, 0xFF22C55EL)
                }
            stateMachine.submit(
                IslandEvent(
                    id = "system_ringer",
                    type = IslandEventType.SYSTEM_EVENT,
                    ttlMs = 3_000L,
                    payload =
                        IslandPayload.SystemNotice(
                            title = label,
                            subtitle = "Sound mode updated",
                            iconKey = icon,
                            accentColorArgb = color,
                            shakeCapsule = true,
                        ),
                ),
            )
        }

        private fun toggleDnd() {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (!nm.isNotificationPolicyAccessGranted) {
                runCatching {
                    val intent =
                        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
                return
            }
            val currentlyDnd = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            val target =
                if (currentlyDnd) {
                    NotificationManager.INTERRUPTION_FILTER_ALL
                } else {
                    NotificationManager.INTERRUPTION_FILTER_PRIORITY
                }
            runCatching { nm.setInterruptionFilter(target) }
            stateMachine.submit(
                IslandEvent(
                    id = "system_dnd",
                    type = IslandEventType.SYSTEM_EVENT,
                    ttlMs = 3_000L,
                    payload =
                        IslandPayload.SystemNotice(
                            title = if (currentlyDnd) "DND Off" else "Do Not Disturb",
                            subtitle = if (currentlyDnd) "Notifications resumed" else "Priority only",
                            iconKey = ActionIconKey.DND,
                            accentColorArgb = 0xFF818CF8L,
                        ),
                ),
            )
        }

        private fun findFlashCameraId(manager: CameraManager): String? =
            runCatching {
                manager.cameraIdList.firstOrNull { id ->
                    val chars = manager.getCameraCharacteristics(id)
                    chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                        chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                }
            }.getOrNull()

        private fun readMaxTorchLevel(
            manager: CameraManager,
            cameraId: String,
        ): Int {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return 1
            return runCatching {
                manager
                    .getCameraCharacteristics(cameraId)
                    .get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL)
                    ?.coerceAtLeast(1) ?: 1
            }.getOrDefault(1)
        }

        companion object {
            const val FLASHLIGHT_EVENT_ID = "flashlight_active"
            const val ACTION_TORCH_OFF = "torch_off"
            private const val DEFAULT_QUICK_TIMER_MS = 5 * 60_000L
            private const val TAG = "OcapsQuickActions"
        }
    }
