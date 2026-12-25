package io.github.owner.ocaps.core.overlay.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.view.GestureDetector
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.owner.ocaps.core.events.IdleDisplayMode
import io.github.owner.ocaps.core.events.IslandVisualState
import io.github.owner.ocaps.core.overlay.autohide.AutoHideMonitor
import io.github.owner.ocaps.core.overlay.autohide.SystemAnimatorObserver
import io.github.owner.ocaps.core.overlay.cutout.CutoutDetector
import io.github.owner.ocaps.core.overlay.cutout.CutoutDiagnostics
import io.github.owner.ocaps.core.overlay.cutout.CutoutGeometry
import io.github.owner.ocaps.core.overlay.cutout.PillGeometryCalculator
import io.github.owner.ocaps.core.overlay.cutout.PillLayoutSpec
import io.github.owner.ocaps.core.overlay.host.OverlayHostCoordinator
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettings
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettingsRepository
import io.github.owner.ocaps.core.overlay.ui.CapsuleActionItem
import io.github.owner.ocaps.core.overlay.ui.CapsuleCallbacks
import io.github.owner.ocaps.core.overlay.ui.CapsuleOverlayContent
import io.github.owner.ocaps.core.overlay.ui.CapsuleRenderModel
import io.github.owner.ocaps.core.overlay.ui.CapsuleStyleConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Bundle of interaction callbacks wired from [io.github.owner.ocaps.core.overlay.bridge.StateMachineOverlayBridge].
 */
data class OverlayInteractionCallbacks(
    val onTap: () -> Unit = {},
    val onDoubleTap: () -> Unit = {},
    val onLongPress: () -> Unit = {},
    val onSwipeDismiss: () -> Unit = {},
    val onPullDownExpand: () -> Unit = {},
    val onHorizontalSwipe: (isNext: Boolean) -> Unit = {},
    val onSecondaryBubbleTap: () -> Unit = {},
    val onOutsideTouch: () -> Unit = {},
    val onAction: (CapsuleActionItem) -> Unit = {},
    val onReplySubmit: (String) -> Unit = {},
    val onSeek: (Float) -> Unit = {},
)

/**
 * Coordinates the jitter-free two-window capsule overlay (full-width non-touchable draw band +
 * synchronized touch window during Idle/Compact, and tight interactive window during Expanded/Reply),
 * live OPPO A76 red calibration mode, schedule gating, and auto-hide rules.
 */
@Singleton
@Suppress("TooManyFunctions")
class OverlayController
    @Inject
    constructor(
        @param:ApplicationContext private val appContext: Context,
        private val hostCoordinator: OverlayHostCoordinator,
        private val cutoutDetector: CutoutDetector,
        private val settingsRepository: OverlaySettingsRepository,
        private val autoHideMonitor: AutoHideMonitor,
        private val animatorObserver: SystemAnimatorObserver,
        private val idleQuickActionExecutor: IdleQuickActionExecutor,
    ) {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        private val _renderModel = MutableStateFlow(CapsuleRenderModel(visualState = IslandVisualState.IDLE))
        val renderModel: StateFlow<CapsuleRenderModel> = _renderModel.asStateFlow()

        private val _iconBitmap = MutableStateFlow<Bitmap?>(null)
        val iconBitmap: StateFlow<Bitmap?> = _iconBitmap.asStateFlow()

        private val _secondaryBitmap = MutableStateFlow<Bitmap?>(null)
        val secondaryBitmap: StateFlow<Bitmap?> = _secondaryBitmap.asStateFlow()

        private val _calibratingLive = MutableStateFlow(false)
        val calibratingLive: StateFlow<Boolean> = _calibratingLive.asStateFlow()

        private val replyInputFocused = MutableStateFlow(false)

        private val _cutoutGeometry =
            MutableStateFlow(cutoutDetector.detect(settingsRepository.settings.value.calibration))
        val cutoutGeometry: StateFlow<CutoutGeometry> = _cutoutGeometry.asStateFlow()

        private val _layoutSpec =
            MutableStateFlow(
                computeLayout(
                    cutout = _cutoutGeometry.value,
                    model = _renderModel.value,
                    settings = settingsRepository.settings.value,
                ),
            )
        val layoutSpec: StateFlow<PillLayoutSpec> = _layoutSpec.asStateFlow()

        private var callbacks = OverlayInteractionCallbacks()
        private var overlayView: ComposeView? = null
        private var touchView: View? = null
        private var lifecycleOwner: OverlayLifecycleOwner? = null
        private var observationJob: Job? = null
        private var isStarted = false
        private var usingFullBandWindow = false

        fun setInteractionCallbacks(newCallbacks: OverlayInteractionCallbacks) {
            callbacks = newCallbacks
        }

        fun setLiveCalibrationMode(enabled: Boolean) {
            _calibratingLive.value = enabled
            onDisplayChanged()
        }

        fun inspectCutoutDiagnostics(): CutoutDiagnostics =
            cutoutDetector.inspectDiagnostics(settingsRepository.settings.value.calibration)

        fun updateContent(
            model: CapsuleRenderModel,
            bitmap: Bitmap? = null,
            secondaryBitmap: Bitmap? = null,
        ) {
            _renderModel.value = model
            _iconBitmap.value = bitmap
            _secondaryBitmap.value = secondaryBitmap
            if (model.visualState != IslandVisualState.EXPANDED) {
                replyInputFocused.value = false
            }
        }

        fun start() {
            if (isStarted) {
                reattachOrUpdate()
                return
            }
            isStarted = true
            animatorObserver.start()

            observationJob =
                scope.launch {
                    combine(
                        settingsRepository.settings,
                        _renderModel,
                        autoHideMonitor.signals,
                        hostCoordinator.preferredMode,
                        _calibratingLive,
                    ) { settings, model, signals, _, calibrating ->
                        SyncSnapshot(settings, model, signals, calibrating)
                    }.collect { snapshot ->
                        applySnapshot(snapshot)
                    }
                }
        }

        fun stop() {
            isStarted = false
            observationJob?.cancel()
            observationJob = null
            animatorObserver.stop()
            detachViews()
        }

        fun onDisplayChanged() {
            val currentSettings = settingsRepository.settings.value
            _cutoutGeometry.value = cutoutDetector.detect(currentSettings.calibration)
            applySnapshot(
                SyncSnapshot(
                    settings = currentSettings,
                    model = _renderModel.value,
                    signals = autoHideMonitor.signals.value,
                    calibrating = _calibratingLive.value,
                ),
            )
        }

        fun reattachOrUpdate() {
            onDisplayChanged()
        }

        private fun applySnapshot(snapshot: SyncSnapshot) {
            val settings = snapshot.settings
            val cutout = cutoutDetector.detect(settings.calibration)
            _cutoutGeometry.value = cutout

            val hideReason = autoHideMonitor.evaluate(settings.autoHide, snapshot.signals)
            val outsideSchedule = isOutsideSchedule(settings)
            val effectiveState =
                when {
                    snapshot.calibrating -> IslandVisualState.IDLE
                    !settings.overlayEnabled -> IslandVisualState.HIDDEN
                    outsideSchedule -> IslandVisualState.HIDDEN
                    hideReason != null -> IslandVisualState.HIDDEN
                    snapshot.model.visualState == IslandVisualState.IDLE &&
                        settings.behavior.idleDisplayMode == IdleDisplayMode.HIDDEN -> IslandVisualState.HIDDEN

                    else -> snapshot.model.visualState
                }

            val effectiveModel = snapshot.model.copy(visualState = effectiveState)
            val spec = computeLayout(cutout, effectiveModel, settings)
            _layoutSpec.value = spec

            if (effectiveState == IslandVisualState.HIDDEN || spec.widthPx <= 0f) {
                detachViews()
                return
            }

            val drawView = ensureOverlayView()
            val isInteractiveCard =
                effectiveState == IslandVisualState.EXPANDED || effectiveState == IslandVisualState.QUICK_ACTIONS

            if (isInteractiveCard && !snapshot.calibrating) {
                usingFullBandWindow = false
                detachTouchView()
                val cardParams = buildInteractiveCardParams(spec, focusable = replyInputFocused.value)
                hostCoordinator.attachOrUpdate(drawView, cardParams)
            } else {
                usingFullBandWindow = true
                val bandParams = buildFullBandDrawParams(cutout, spec)
                val attached = hostCoordinator.attachOrUpdate(drawView, bandParams)
                if (attached && !snapshot.calibrating) {
                    val catcher = ensureTouchView()
                    val touchParams = buildTouchWindowParams(spec)
                    hostCoordinator.attachOrUpdate(catcher, touchParams)
                } else {
                    detachTouchView()
                }
            }
        }

        private fun ensureOverlayView(): ComposeView {
            overlayView?.let { return it }
            val hostContext = hostCoordinator.windowHost.overlayContext()
            val owner =
                OverlayLifecycleOwner().also {
                    it.onCreate()
                    it.onResume()
                }
            lifecycleOwner = owner

            return ComposeView(hostContext).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                setViewTreeLifecycleOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
                setOnTouchListener { _, event ->
                    if (event.action == MotionEvent.ACTION_OUTSIDE) {
                        callbacks.onOutsideTouch()
                        true
                    } else {
                        false
                    }
                }
                setContent {
                    val settings by settingsRepository.settings.collectAsState()
                    val model by renderModel.collectAsState()
                    val spec by layoutSpec.collectAsState()
                    val animationsDisabled by animatorObserver.animationsDisabled.collectAsState()
                    val bitmap by iconBitmap.collectAsState()
                    val secBitmap by secondaryBitmap.collectAsState()
                    val liveCalibrating by calibratingLive.collectAsState()
                    val batterySaverActive = isBatterySaverActive() && settings.motion.batterySaverEffects

                    CapsuleOverlayContent(
                        model = model,
                        layoutSpec = spec,
                        styleConfig =
                            buildStyleConfig(
                                settings = settings,
                                animationsDisabled = animationsDisabled,
                                batterySaverActive = batterySaverActive,
                                liveCalibrating = liveCalibrating,
                            ),
                        iconBitmap = bitmap,
                        secondaryBitmap = secBitmap,
                        useWindowSpaceOffset = usingFullBandWindow,
                        callbacks = buildComposeCallbacks(),
                    )
                }
                overlayView = this
            }
        }

        private fun buildStyleConfig(
            settings: OverlaySettings,
            animationsDisabled: Boolean,
            batterySaverActive: Boolean,
            liveCalibrating: Boolean,
        ): CapsuleStyleConfig =
            CapsuleStyleConfig(
                themeMode = settings.appearance.themeMode,
                animationStyle = settings.motion.animationStyle,
                animationSpeed = settings.motion.animationSpeed,
                animationsDisabled = animationsDisabled,
                clockHandlingMode = settings.placement.clockHandlingMode,
                capsuleMaterial = settings.appearance.capsuleMaterial,
                glassAlpha = settings.appearance.glassAlpha,
                borderStyle = settings.appearance.borderStyle,
                borderWidthDp = settings.appearance.borderWidthDp,
                customBorderColorArgb = settings.appearance.customBorderColorArgb,
                shadowEnabled = settings.appearance.shadowEnabled,
                playerStyle = settings.appearance.playerStyle,
                vinylArtworkEnabled = settings.appearance.vinylArtworkEnabled,
                glowEnabled = settings.appearance.glowEnabled,
                glowColorMode = settings.appearance.glowColorMode,
                glowColorArgb = settings.appearance.glowColorArgb,
                glowStrength = settings.appearance.glowStrength,
                fontChoice = settings.appearance.fontChoice,
                fontWeightShift = settings.appearance.fontWeightShift,
                contentScalePercent = settings.placement.contentScalePercent,
                reduceEffects = settings.motion.reduceEffects || batterySaverActive,
                liveEqualizer = settings.motion.liveEqualizer,
                equalizerRate = settings.motion.equalizerRate,
                shakeEffects = settings.motion.shakeEffects,
                idleDisplayMode = settings.behavior.idleDisplayMode,
                idleQuickActions = settings.behavior.idleQuickActions,
                notificationMaxLines = settings.notificationRules.maxTextLines,
                batteryPercent = readBatteryPercent(),
                isLiveCalibrating = liveCalibrating,
            )

        private fun buildComposeCallbacks(): CapsuleCallbacks =
            CapsuleCallbacks(
                onTap = {
                    triggerHapticIfEnabled()
                    callbacks.onTap()
                },
                onDoubleTap = {
                    triggerHapticIfEnabled()
                    callbacks.onDoubleTap()
                },
                onLongPress = {
                    triggerHapticIfEnabled()
                    callbacks.onLongPress()
                },
                onSwipeUpDismiss = {
                    triggerHapticIfEnabled()
                    callbacks.onSwipeDismiss()
                },
                onPullDownExpand = {
                    triggerHapticIfEnabled()
                    callbacks.onPullDownExpand()
                },
                onHorizontalSwipe = { isNext ->
                    triggerHapticIfEnabled()
                    callbacks.onHorizontalSwipe(isNext)
                },
                onSecondaryBubbleTap = {
                    triggerHapticIfEnabled()
                    callbacks.onSecondaryBubbleTap()
                },
                onActionClick = { action ->
                    triggerHapticIfEnabled()
                    if (action.id == IdleQuickActionExecutor.ACTION_TORCH_OFF) {
                        idleQuickActionExecutor.turnOffFlashlight()
                    } else {
                        callbacks.onAction(action)
                    }
                },
                onReplySubmit = callbacks.onReplySubmit,
                onReplyFocusChange = { focused ->
                    replyInputFocused.value = focused
                    onDisplayChanged()
                },
                onSeek = callbacks.onSeek,
                onFlashlightBrightness = { frac -> idleQuickActionExecutor.setFlashlightBrightness(frac) },
                onIdleQuickAction = { quick ->
                    triggerHapticIfEnabled()
                    idleQuickActionExecutor.execute(quick)
                },
            )

        @SuppressLint("ClickableViewAccessibility")
        private fun ensureTouchView(): View {
            touchView?.let { return it }
            val hostContext = hostCoordinator.windowHost.overlayContext()
            val gestureDetector =
                GestureDetector(
                    hostContext,
                    object : GestureDetector.SimpleOnGestureListener() {
                        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                            val spec = _layoutSpec.value
                            val tappedBubble =
                                spec.hasSecondaryBubble && e.x >= (spec.bubbleLeftPx - spec.leftPx - 6f)
                            triggerHapticIfEnabled()
                            if (tappedBubble) {
                                callbacks.onSecondaryBubbleTap()
                            } else {
                                callbacks.onTap()
                            }
                            return true
                        }

                        override fun onDoubleTap(e: MotionEvent): Boolean {
                            triggerHapticIfEnabled()
                            callbacks.onDoubleTap()
                            return true
                        }

                        override fun onLongPress(e: MotionEvent) {
                            triggerHapticIfEnabled()
                            callbacks.onLongPress()
                        }

                        override fun onFling(
                            e1: MotionEvent?,
                            e2: MotionEvent,
                            velocityX: Float,
                            velocityY: Float,
                        ): Boolean {
                            val dx = e2.x - (e1?.x ?: e2.x)
                            val dy = e2.y - (e1?.y ?: e2.y)
                            return when {
                                abs(dy) > abs(dx) && dy < -24f -> {
                                    triggerHapticIfEnabled()
                                    callbacks.onSwipeDismiss()
                                    true
                                }

                                abs(dy) > abs(dx) && dy > 28f -> {
                                    triggerHapticIfEnabled()
                                    callbacks.onPullDownExpand()
                                    true
                                }

                                abs(dx) > 36f -> {
                                    triggerHapticIfEnabled()
                                    callbacks.onHorizontalSwipe(dx > 0f)
                                    true
                                }

                                else -> false
                            }
                        }
                    },
                )

            return View(hostContext).apply {
                setOnTouchListener { _, event ->
                    gestureDetector.onTouchEvent(event)
                    true
                }
                touchView = this
            }
        }

        private fun detachTouchView() {
            touchView?.let { hostCoordinator.detach(it) }
            touchView = null
        }

        private fun detachViews() {
            detachTouchView()
            overlayView?.let { view -> hostCoordinator.detach(view) }
            lifecycleOwner?.onDestroy()
            lifecycleOwner = null
            overlayView = null
        }

        private fun computeLayout(
            cutout: CutoutGeometry,
            model: CapsuleRenderModel,
            settings: OverlaySettings,
        ): PillLayoutSpec {
            val density = appContext.resources.displayMetrics.density
            val placement = settings.placement
            val idleClockMode =
                model.visualState == IslandVisualState.IDLE &&
                    settings.behavior.idleDisplayMode == IdleDisplayMode.CLOCK_BATTERY
            val titleCharsWidthPx = (model.title.length * 7.5f + (model.badgeText?.length ?: 0) * 7f) * density
            val compactContentWidthPx =
                if (idleClockMode) {
                    68f * density
                } else {
                    (titleCharsWidthPx + 34f * density).coerceIn(88f * density, 185f * density)
                }

            val expandedWidthPx = (cutout.screenWidthPx * (placement.expandedWidthPercent / 100f))
            val baseExpandedHeightDp =
                when {
                    model.isIdlePanel -> 152f
                    model.canReply -> 178f
                    model.isRingProgress -> 156f
                    else -> 164f
                }
            val expandedHeightPx =
                baseExpandedHeightDp.coerceAtMost(placement.expandedMaxHeightDp.toFloat()) * density
            val showBubble =
                settings.behavior.secondActivityBubble &&
                    model.secondaryBubble != null &&
                    model.visualState == IslandVisualState.COMPACT

            val effectiveState =
                if (idleClockMode) IslandVisualState.COMPACT else model.visualState

            return PillGeometryCalculator.calculate(
                cutout = cutout,
                visualState = effectiveState,
                paddingPx = placement.pillPaddingDp * density,
                compactContentWidthPx = compactContentWidthPx,
                expandedWidthPx = expandedWidthPx,
                expandedHeightPx = expandedHeightPx,
                quickActionsHeightPx = 118f * density,
                expandedCornerRadiusPx = placement.expandedCornerRadiusDp * density,
                clockHandlingMode = placement.clockHandlingMode,
                clockReserveWidthPx = placement.clockReserveWidthDp * density,
                screenEdgeMarginPx = 12f * density,
                verticalOffsetPx = placement.verticalOffsetDp * density,
                horizontalOffsetPx = placement.horizontalOffsetDp * density,
                activeExtraWidthPx = if (idleClockMode) 0f else placement.activeExtraWidthDp * density,
                activeExtraHeightPx = if (idleClockMode) 0f else placement.activeExtraHeightDp * density,
                hasSecondaryBubble = showBubble,
                bubbleGapPx = 8f * density,
                expandBelowStatusBar = placement.expandBelowStatusBar,
                customCompactCornerRadiusPx =
                    if (placement.compactCornerRadiusDp >= 0f) placement.compactCornerRadiusDp * density else -1f,
            )
        }

        private fun buildFullBandDrawParams(
            cutout: CutoutGeometry,
            spec: PillLayoutSpec,
        ): WindowManager.LayoutParams {
            val density = appContext.resources.displayMetrics.density
            val bandHeight = max((spec.bottomPx + 24f * density).roundToInt(), (110f * density).roundToInt())
            return WindowManager
                .LayoutParams(
                    cutout.screenWidthPx.coerceAtLeast(1),
                    bandHeight,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT,
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = 0
                    y = 0
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setBlurBehindRadius(0)
                }
        }

        private fun buildTouchWindowParams(spec: PillLayoutSpec): WindowManager.LayoutParams {
            val totalRight =
                if (spec.hasSecondaryBubble) {
                    max(spec.rightPx, spec.bubbleLeftPx + spec.bubbleSizePx)
                } else {
                    spec.rightPx
                }
            val totalWidth = (totalRight - spec.leftPx).roundToInt().coerceAtLeast(1)
            return WindowManager
                .LayoutParams(
                    totalWidth,
                    spec.heightPx.roundToInt().coerceAtLeast(1),
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT,
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = spec.leftPx.roundToInt()
                    y = spec.topPx.roundToInt()
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                }
        }

        private fun buildInteractiveCardParams(
            spec: PillLayoutSpec,
            focusable: Boolean,
        ): WindowManager.LayoutParams {
            var flags =
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            if (!focusable) {
                flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            }
            return WindowManager
                .LayoutParams(
                    spec.widthPx.roundToInt().coerceAtLeast(1),
                    spec.heightPx.roundToInt().coerceAtLeast(1),
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    flags,
                    PixelFormat.TRANSLUCENT,
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = spec.leftPx.roundToInt()
                    y = spec.topPx.roundToInt()
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setBlurBehindRadius(0)
                }
        }

        private fun triggerHapticIfEnabled() {
            if (!settingsRepository.settings.value.gestures.hapticsEnabled) return
            overlayView?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }

        private fun isOutsideSchedule(settings: OverlaySettings): Boolean {
            if (!settings.behavior.scheduleEnabled) return false
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val from = settings.behavior.scheduleFromHour
            val to = settings.behavior.scheduleToHour
            val inWindow =
                if (from <= to) {
                    hour in from until to
                } else {
                    hour >= from || hour < to
                }
            return !inWindow
        }

        private fun isBatterySaverActive(): Boolean =
            runCatching {
                appContext.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
            }.getOrDefault(false)

        private fun readBatteryPercent(): Int =
            runCatching {
                appContext
                    .getSystemService(BatteryManager::class.java)
                    ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    ?.coerceIn(0, 100) ?: 100
            }.getOrDefault(100)

        private data class SyncSnapshot(
            val settings: OverlaySettings,
            val model: CapsuleRenderModel,
            val signals: io.github.owner.ocaps.core.overlay.autohide.AutoHideSignals,
            val calibrating: Boolean,
        )

        private companion object {
            const val TAG = "OcapsOverlayCtrl"
        }
    }
