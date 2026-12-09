package io.github.owner.ocaps.core.overlay.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.owner.ocaps.core.events.IslandVisualState
import io.github.owner.ocaps.core.overlay.autohide.AutoHideMonitor
import io.github.owner.ocaps.core.overlay.autohide.SystemAnimatorObserver
import io.github.owner.ocaps.core.overlay.cutout.CutoutDetector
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
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Coordinates the single capsule overlay window lifecycle, cutout layout calculation,
 * auto-hide gating, and state-driven Compose rendering across Accessibility/Window hosts.
 */
@Singleton
class OverlayController
    @Inject
    constructor(
        @param:ApplicationContext private val appContext: Context,
        private val hostCoordinator: OverlayHostCoordinator,
        private val cutoutDetector: CutoutDetector,
        private val settingsRepository: OverlaySettingsRepository,
        private val autoHideMonitor: AutoHideMonitor,
        private val animatorObserver: SystemAnimatorObserver,
    ) {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        private val _renderModel = MutableStateFlow(CapsuleRenderModel(visualState = IslandVisualState.IDLE))
        val renderModel: StateFlow<CapsuleRenderModel> = _renderModel.asStateFlow()

        private val _iconBitmap = MutableStateFlow<Bitmap?>(null)
        val iconBitmap: StateFlow<Bitmap?> = _iconBitmap.asStateFlow()

        private val _cutoutGeometry =
            MutableStateFlow(
                cutoutDetector.detect(settingsRepository.settings.value.calibration),
            )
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

        private var onTapHandler: (() -> Unit)? = null
        private var onLongPressHandler: (() -> Unit)? = null
        private var onSwipeDismissHandler: (() -> Unit)? = null
        private var onActionHandler: ((CapsuleActionItem) -> Unit)? = null

        private var overlayView: ComposeView? = null
        private var lifecycleOwner: OverlayLifecycleOwner? = null
        private var observationJob: Job? = null
        private var isStarted = false

        fun setInteractionCallbacks(
            onTap: () -> Unit,
            onLongPress: () -> Unit,
            onSwipeDismiss: () -> Unit,
            onAction: (CapsuleActionItem) -> Unit,
        ) {
            onTapHandler = onTap
            onLongPressHandler = onLongPress
            onSwipeDismissHandler = onSwipeDismiss
            onActionHandler = onAction
        }

        fun updateContent(
            model: CapsuleRenderModel,
            bitmap: Bitmap? = null,
        ) {
            _renderModel.value = model
            _iconBitmap.value = bitmap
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
                    ) { settings, model, signals, _ ->
                        SyncSnapshot(settings, model, signals)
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
            detachView()
        }

        fun onDisplayChanged() {
            val currentSettings = settingsRepository.settings.value
            _cutoutGeometry.value = cutoutDetector.detect(currentSettings.calibration)
            applySnapshot(
                SyncSnapshot(
                    settings = currentSettings,
                    model = _renderModel.value,
                    signals = autoHideMonitor.signals.value,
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
            val effectiveState =
                when {
                    !settings.overlayEnabled -> IslandVisualState.HIDDEN
                    hideReason != null -> IslandVisualState.HIDDEN
                    snapshot.model.visualState == IslandVisualState.IDLE && !settings.idleIndicatorEnabled ->
                        IslandVisualState.HIDDEN

                    else -> snapshot.model.visualState
                }

            val effectiveModel = snapshot.model.copy(visualState = effectiveState)
            val spec = computeLayout(cutout, effectiveModel, settings)
            _layoutSpec.value = spec

            if (effectiveState == IslandVisualState.HIDDEN || spec.widthPx <= 0f) {
                detachView()
                return
            }

            val view = ensureOverlayView()
            val params = buildWindowParams(spec)
            val attached = hostCoordinator.attachOrUpdate(view, params)
            if (!attached) {
                Log.d(TAG, "Overlay host unavailable; waiting for accessibility or overlay permission")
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
                setContent {
                    val settings by settingsRepository.settings.collectAsState()
                    val model by renderModel.collectAsState()
                    val spec by layoutSpec.collectAsState()
                    val animationsDisabled by animatorObserver.animationsDisabled.collectAsState()
                    val bitmap by iconBitmap.collectAsState()

                    CapsuleOverlayContent(
                        model = model,
                        layoutSpec = spec,
                        styleConfig =
                            CapsuleStyleConfig(
                                themeMode = settings.themeMode,
                                animationStyle = settings.animationStyle,
                                animationSpeed = settings.animationSpeed,
                                animationsDisabled = animationsDisabled,
                                clockHandlingMode = settings.clockHandlingMode,
                            ),
                        iconBitmap = bitmap,
                        callbacks =
                            CapsuleCallbacks(
                                onTap = { handleDefaultOrCustomTap() },
                                onLongPress = { handleDefaultOrCustomLongPress() },
                                onSwipeUpDismiss = { handleDefaultOrCustomSwipeDismiss() },
                                onActionClick = { action -> onActionHandler?.invoke(action) },
                            ),
                    )
                }
                overlayView = this
            }
        }

        private fun detachView() {
            overlayView?.let { view ->
                hostCoordinator.detach(view)
            }
            lifecycleOwner?.onDestroy()
            lifecycleOwner = null
            overlayView = null
        }

        private fun handleDefaultOrCustomTap() {
            val custom = onTapHandler
            if (custom != null) {
                custom()
                return
            }
            val current = _renderModel.value
            val next =
                when (current.visualState) {
                    IslandVisualState.IDLE -> IslandVisualState.COMPACT
                    IslandVisualState.COMPACT -> IslandVisualState.EXPANDED
                    IslandVisualState.EXPANDED, IslandVisualState.QUICK_ACTIONS -> IslandVisualState.COMPACT
                    IslandVisualState.HIDDEN -> IslandVisualState.HIDDEN
                }
            _renderModel.value = current.copy(visualState = next)
        }

        private fun handleDefaultOrCustomLongPress() {
            val custom = onLongPressHandler
            if (custom != null) {
                custom()
                return
            }
            val current = _renderModel.value
            val next =
                if (current.visualState == IslandVisualState.QUICK_ACTIONS) {
                    IslandVisualState.COMPACT
                } else {
                    IslandVisualState.QUICK_ACTIONS
                }
            _renderModel.value = current.copy(visualState = next)
        }

        private fun handleDefaultOrCustomSwipeDismiss() {
            val custom = onSwipeDismissHandler
            if (custom != null) {
                custom()
                return
            }
            val current = _renderModel.value
            _renderModel.value = current.copy(visualState = IslandVisualState.IDLE)
        }

        private fun computeLayout(
            cutout: CutoutGeometry,
            model: CapsuleRenderModel,
            settings: OverlaySettings,
        ): PillLayoutSpec {
            val density = appContext.resources.displayMetrics.density
            val titleCharsWidthPx = (model.title.length * 7.5f + (model.badgeText?.length ?: 0) * 7f) * density
            val compactContentWidthPx = (titleCharsWidthPx + 34f * density).coerceIn(88f * density, 185f * density)

            return PillGeometryCalculator.calculate(
                cutout = cutout,
                visualState = model.visualState,
                paddingPx = settings.pillPaddingDp * density,
                compactContentWidthPx = compactContentWidthPx,
                expandedWidthPx = 310f * density,
                expandedHeightPx = 148f * density,
                quickActionsHeightPx = 116f * density,
                expandedCornerRadiusPx = 28f * density,
                clockHandlingMode = settings.clockHandlingMode,
                clockReserveWidthPx = settings.clockReserveWidthDp * density,
                screenEdgeMarginPx = 12f * density,
                verticalOffsetPx = settings.verticalOffsetDp * density,
                horizontalOffsetPx = settings.horizontalOffsetDp * density,
            )
        }

        private fun buildWindowParams(spec: PillLayoutSpec): WindowManager.LayoutParams {
            val params =
                WindowManager
                    .LayoutParams(
                        spec.widthPx.roundToInt().coerceAtLeast(1),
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
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            // Keep zero blur on Snapdragon 680 LCD to hit 90fps cleanly.
                            setBlurBehindRadius(0)
                        }
                    }
            return params
        }

        private data class SyncSnapshot(
            val settings: OverlaySettings,
            val model: CapsuleRenderModel,
            val signals: io.github.owner.ocaps.core.overlay.autohide.AutoHideSignals,
        )

        private companion object {
            const val TAG = "OcapsOverlayCtrl"
        }
    }
