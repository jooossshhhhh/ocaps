package io.github.owner.ocaps.core.overlay.cutout

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.graphics.RectF
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.DisplayCutout
import android.view.Surface
import android.view.WindowManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

/**
 * Resolves the active punch-hole camera geometry using a 4-tier precision pipeline:
 * 1. Manual [CutoutCalibration] (highest precedence, DPI-independent portrait pixels)
 * 2. API 31+ [DisplayCutout.getCutoutPath] tight optical bounds (avoids y=0 bezel inflation)
 * 3. Oplus/ColorOS `ro.oplus.display.screenhole.positon` / `ro.oppo.screenhole.positon` hardware rect
 * 4. [DisplayCutout.getBoundingRects] with bottom-aligned circular correction when `top == 0`
 * 5. Resolution-proportional OPPO A76 (CPH2375, 720x1612) fallback profile
 */
@Singleton
class CutoutDetector
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        /**
         * Reads current display metrics and resolves the active [CutoutGeometry].
         */
        fun detect(calibration: CutoutCalibration): CutoutGeometry = inspectDiagnostics(calibration).resolvedGeometry

        /**
         * Captures full display and cutout telemetry alongside the resolved [CutoutGeometry]
         * for verification on physical OPPO A76 / ColorOS hardware.
         */
        fun inspectDiagnostics(calibration: CutoutCalibration): CutoutDiagnostics {
            val dm = context.resources.displayMetrics
            val displayManager = context.getSystemService(DisplayManager::class.java)
            val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            val rotation = display?.rotation ?: Surface.ROTATION_0
            val windowManager = context.getSystemService(WindowManager::class.java)
            val metrics = windowManager?.currentWindowMetrics
            val bounds = metrics?.bounds
            val widthPx = bounds?.width()?.takeIf { it > 0 } ?: dm.widthPixels
            val heightPx = bounds?.height()?.takeIf { it > 0 } ?: dm.heightPixels

            val displayCutout = metrics?.windowInsets?.displayCutout ?: display?.cutout
            val pathBounds = extractCutoutPathBounds(displayCutout, widthPx, heightPx)
            val boundingRect = selectPunchHoleRect(displayCutout, widthPx, heightPx)
            val oplusRaw = readOplusScreenholeProperty()
            val oplusPortraitRect = oplusRaw?.let(::parseOplusScreenholeRect)

            val resolved =
                resolveGeometry(
                    calibration = calibration,
                    pathBounds = pathBounds,
                    oplusPortraitRect = oplusPortraitRect,
                    boundingRect = boundingRect,
                    screenWidthPx = widthPx,
                    screenHeightPx = heightPx,
                    rotation = rotation,
                )

            return CutoutDiagnostics(
                deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
                screenWidthPx = widthPx,
                screenHeightPx = heightPx,
                densityDpi = dm.densityDpi,
                density = dm.density,
                rotation = rotation,
                cutoutPathBounds = pathBounds?.let { formatRectF(it) } ?: "Unavailable",
                boundingRectsSummary = boundingRect?.toShortString() ?: "None",
                oplusPropertyRaw = oplusRaw ?: "Unavailable",
                resolvedGeometry = resolved,
            )
        }

        private fun resolveGeometry(
            calibration: CutoutCalibration,
            pathBounds: RectF?,
            oplusPortraitRect: Rect?,
            boundingRect: Rect?,
            screenWidthPx: Int,
            screenHeightPx: Int,
            rotation: Int,
        ): CutoutGeometry =
            when {
                calibration.isCalibrated ->
                    calibration.toCutoutGeometry(
                        screenWidthPx = screenWidthPx,
                        screenHeightPx = screenHeightPx,
                        rotation = rotation,
                    )

                pathBounds != null ->
                    geometryFromCutoutPath(
                        bounds = pathBounds,
                        screenWidthPx = screenWidthPx,
                        screenHeightPx = screenHeightPx,
                        rotation = rotation,
                    )

                oplusPortraitRect != null ->
                    geometryFromOplusPortraitRect(
                        portraitRect = oplusPortraitRect,
                        screenWidthPx = screenWidthPx,
                        screenHeightPx = screenHeightPx,
                        rotation = rotation,
                    )

                boundingRect != null ->
                    geometryFromRect(
                        rect = boundingRect,
                        screenWidthPx = screenWidthPx,
                        screenHeightPx = screenHeightPx,
                        rotation = rotation,
                    )

                else ->
                    fallbackEstimate(
                        screenWidthPx = screenWidthPx,
                        screenHeightPx = screenHeightPx,
                        rotation = rotation,
                    )
            }

        /**
         * Extracts circular camera hole center and radius from a [DisplayCutout] bounding rect.
         *
         * On Android, `boundingRectTop` always extends from `y = 0` down to the bottom of the lens
         * (e.g. `Rect(48, 0, 92, 70)`). When `top == 0` and `height > width`, the physical circular
         * camera hole sits at the bottom of the rect (`diameter = width`, `centerY = bottom - radius`).
         */
        internal fun geometryFromRect(
            rect: Rect,
            screenWidthPx: Int,
            screenHeightPx: Int,
            rotation: Int,
        ): CutoutGeometry {
            val rectW = rect.width().toFloat()
            val rectH = rect.height().toFloat()
            val isTopBezelAttached = rect.top == 0 && rectH > rectW * TOP_BEZEL_ASPECT_THRESHOLD && rectW > 0f
            val radius: Float
            val centerX: Float
            val centerY: Float

            if (isTopBezelAttached) {
                radius = (rectW / 2f).coerceAtLeast(MIN_RADIUS_PX)
                centerX = rect.exactCenterX()
                centerY = (rect.bottom - radius).coerceAtLeast(radius)
            } else {
                radius = max(rectW / 2f, rectH / 2f).coerceAtLeast(MIN_RADIUS_PX)
                centerX = rect.exactCenterX()
                centerY = rect.exactCenterY()
            }

            return CutoutGeometry(
                centerXPx = centerX,
                centerYPx = centerY,
                radiusPx = radius,
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
                rotation = rotation,
                source = CutoutSource.SYSTEM_DISPLAY_CUTOUT,
                statusBarBottomPx = max(rect.bottom.toFloat(), centerY + radius + STATUS_BAR_MARGIN_PX),
            )
        }

        internal fun geometryFromCutoutPath(
            bounds: RectF,
            screenWidthPx: Int,
            screenHeightPx: Int,
            rotation: Int,
        ): CutoutGeometry {
            val radius = (min(bounds.width(), bounds.height()) / 2f).coerceAtLeast(MIN_RADIUS_PX)
            val centerX = bounds.centerX()
            val centerY =
                if (bounds.top <= 1f && bounds.height() > bounds.width() * TOP_BEZEL_ASPECT_THRESHOLD) {
                    (bounds.bottom - radius).coerceAtLeast(radius)
                } else {
                    bounds.centerY()
                }
            return CutoutGeometry(
                centerXPx = centerX,
                centerYPx = centerY,
                radiusPx = radius,
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
                rotation = rotation,
                source = CutoutSource.SYSTEM_CUTOUT_PATH,
                statusBarBottomPx = max(bounds.bottom, centerY + radius + STATUS_BAR_MARGIN_PX),
            )
        }

        internal fun geometryFromOplusPortraitRect(
            portraitRect: Rect,
            screenWidthPx: Int,
            screenHeightPx: Int,
            rotation: Int,
        ): CutoutGeometry {
            val portraitCenterX = portraitRect.exactCenterX()
            val portraitCenterY = portraitRect.exactCenterY()
            val portraitRadius =
                (max(portraitRect.width(), portraitRect.height()) / 2f).coerceAtLeast(MIN_RADIUS_PX)

            val (cx, cy) =
                rotatePortraitPoint(
                    portraitX = portraitCenterX,
                    portraitY = portraitCenterY,
                    screenWidthPx = screenWidthPx,
                    screenHeightPx = screenHeightPx,
                    rotation = rotation,
                )
            return CutoutGeometry(
                centerXPx = cx,
                centerYPx = cy,
                radiusPx = portraitRadius,
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
                rotation = rotation,
                source = CutoutSource.OPLUS_SYSTEM_PROPERTY,
                statusBarBottomPx = max(cy + portraitRadius + STATUS_BAR_MARGIN_PX, portraitRect.bottom.toFloat()),
            )
        }

        /**
         * Parses Oplus/ColorOS screenhole system property format `left,top:right,bottom[:pad]`.
         */
        internal fun parseOplusScreenholeRect(raw: String): Rect? {
            val parts = raw.trim().split(':')
            val coords =
                if (parts.size >= 2) {
                    (parts[0].split(',') + parts[1].split(',')).mapNotNull { it.trim().toIntOrNull() }
                } else {
                    emptyList()
                }
            if (coords.size != 4) return null
            val nonNegative = coords[0] >= 0 && coords[1] >= 0
            val ordered = coords[2] > coords[0] && coords[3] > coords[1]
            return if (nonNegative && ordered) {
                Rect(coords[0], coords[1], coords[2], coords[3])
            } else {
                null
            }
        }

        internal fun selectPunchHoleRect(
            displayCutout: DisplayCutout?,
            screenWidthPx: Int,
            screenHeightPx: Int,
        ): Rect? {
            val rects =
                displayCutout
                    ?.boundingRects
                    .orEmpty()
                    .filter { !it.isEmpty && it.width() > 0 && it.height() > 0 }
            if (rects.isEmpty()) return null

            val candidates =
                rects.filter {
                    it.width() < screenWidthPx / 2 && it.height() < screenHeightPx / 3
                }
            val pool = candidates.ifEmpty { rects }
            return pool.minByOrNull { it.top * 2 + it.left }
        }

        /**
         * Provides a DPI-independent, resolution-proportional OPPO A76 (720x1612) estimate
         * when an emulator or ColorOS build reports no cutout metadata.
         */
        internal fun fallbackEstimate(
            screenWidthPx: Int,
            screenHeightPx: Int,
            rotation: Int,
        ): CutoutGeometry {
            val portraitWidth =
                if (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270) {
                    screenHeightPx.toFloat()
                } else {
                    screenWidthPx.toFloat()
                }
            val portraitHeight =
                if (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270) {
                    screenWidthPx.toFloat()
                } else {
                    screenHeightPx.toFloat()
                }

            val scaleX = portraitWidth / CutoutCalibration.OPPO_A76_REF_WIDTH_PX.toFloat()
            val scaleY = portraitHeight / CutoutCalibration.OPPO_A76_REF_HEIGHT_PX.toFloat()
            val portraitCenterX = CutoutCalibration.OPPO_A76_CENTER_X_PX * scaleX
            val portraitCenterY = CutoutCalibration.OPPO_A76_CENTER_Y_PX * scaleY
            val portraitRadius = CutoutCalibration.OPPO_A76_RADIUS_PX * min(scaleX, scaleY)

            val (cx, cy) =
                rotatePortraitPoint(
                    portraitX = portraitCenterX,
                    portraitY = portraitCenterY,
                    screenWidthPx = screenWidthPx,
                    screenHeightPx = screenHeightPx,
                    rotation = rotation,
                )
            return CutoutGeometry(
                centerXPx = cx,
                centerYPx = cy,
                radiusPx = portraitRadius.coerceAtLeast(MIN_RADIUS_PX),
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
                rotation = rotation,
                source = CutoutSource.FALLBACK_ESTIMATE,
                statusBarBottomPx = CutoutCalibration.OPPO_A76_STATUS_BAR_BOTTOM_PX * scaleY,
            )
        }

        private fun extractCutoutPathBounds(
            displayCutout: DisplayCutout?,
            screenWidthPx: Int,
            screenHeightPx: Int,
        ): RectF? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || displayCutout == null) return null
            val path = displayCutout.cutoutPath ?: return null
            val bounds = RectF()
            @Suppress("DEPRECATION")
            path.computeBounds(bounds, true)
            val validSize =
                !bounds.isEmpty &&
                    bounds.width() in MIN_PATH_DIM_PX..(screenWidthPx / 2f) &&
                    bounds.height() in MIN_PATH_DIM_PX..(screenHeightPx / 3f)
            return bounds.takeIf { validSize }
        }

        @SuppressLint("PrivateApi")
        private fun readOplusScreenholeProperty(): String? {
            val keys = listOf("ro.oplus.display.screenhole.positon", "ro.oppo.screenhole.positon")
            return runCatching {
                val sysProps = Class.forName("android.os.SystemProperties")
                val getter = sysProps.getMethod("get", String::class.java, String::class.java)
                keys
                    .asSequence()
                    .mapNotNull { key -> (getter.invoke(null, key, "") as? String)?.trim() }
                    .firstOrNull { it.isNotEmpty() }
            }.getOrNull()
        }

        private fun rotatePortraitPoint(
            portraitX: Float,
            portraitY: Float,
            screenWidthPx: Int,
            screenHeightPx: Int,
            rotation: Int,
        ): Pair<Float, Float> =
            when (rotation) {
                Surface.ROTATION_90 -> portraitY to (screenHeightPx - portraitX)
                Surface.ROTATION_180 -> (screenWidthPx - portraitX) to (screenHeightPx - portraitY)
                Surface.ROTATION_270 -> (screenWidthPx - portraitY) to portraitX
                else -> portraitX to portraitY
            }

        private fun formatRectF(rect: RectF): String =
            "[${rect.left.toInt()},${rect.top.toInt()} - ${rect.right.toInt()},${rect.bottom.toInt()}]"

        companion object {
            private const val MIN_RADIUS_PX = 8f
            private const val MIN_PATH_DIM_PX = 12f
            private const val STATUS_BAR_MARGIN_PX = 8f
            private const val TOP_BEZEL_ASPECT_THRESHOLD = 1.15f
        }
    }
