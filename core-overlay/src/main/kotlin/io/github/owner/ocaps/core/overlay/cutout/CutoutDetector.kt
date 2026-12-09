package io.github.owner.ocaps.core.overlay.cutout

import android.content.Context
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.DisplayCutout
import android.view.Surface
import android.view.WindowManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

/**
 * Resolves the active punch-hole camera geometry from user calibration, system
 * [DisplayCutout.getBoundingRects], or an OPPO A76-tuned fallback when OEM firmware omits cutouts.
 */
@Singleton
class CutoutDetector
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        /**
         * Reads current display metrics and resolves the active [CutoutGeometry].
         *
         * Priority:
         * 1. [calibration] when `calibration.isCalibrated == true`
         * 2. System [DisplayCutout.getBoundingRects]
         * 3. Default top-left punch-hole estimate scaled to display density
         */
        fun detect(calibration: CutoutCalibration): CutoutGeometry {
            val displayManager = context.getSystemService(DisplayManager::class.java)
            val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            val rotation = display?.rotation ?: Surface.ROTATION_0
            val density = context.resources.displayMetrics.density

            val windowManager = context.getSystemService(WindowManager::class.java)
            val metrics = windowManager?.currentWindowMetrics
            val bounds = metrics?.bounds
            val widthPx = bounds?.width()?.takeIf { it > 0 } ?: context.resources.displayMetrics.widthPixels
            val heightPx = bounds?.height()?.takeIf { it > 0 } ?: context.resources.displayMetrics.heightPixels

            if (calibration.isCalibrated) {
                return calibration.toCutoutGeometry(
                    screenWidthPx = widthPx,
                    screenHeightPx = heightPx,
                    rotation = rotation,
                )
            }

            val windowCutout = metrics?.windowInsets?.displayCutout
            val displayCutout = windowCutout ?: display?.cutout
            val rect = selectPunchHoleRect(displayCutout, widthPx, heightPx)

            return if (rect != null) {
                geometryFromRect(
                    rect = rect,
                    screenWidthPx = widthPx,
                    screenHeightPx = heightPx,
                    rotation = rotation,
                )
            } else {
                fallbackEstimate(
                    screenWidthPx = widthPx,
                    screenHeightPx = heightPx,
                    rotation = rotation,
                    density = density,
                )
            }
        }

        /**
         * Extracts circular camera hole center and radius from a [DisplayCutout] bounding rect.
         */
        internal fun geometryFromRect(
            rect: Rect,
            screenWidthPx: Int,
            screenHeightPx: Int,
            rotation: Int,
        ): CutoutGeometry {
            val halfWidth = rect.width() / 2f
            val halfHeight = rect.height() / 2f
            // Use the larger half-dimension so a slightly asymmetric OEM cutout rect never clips the lens.
            val radius = max(halfWidth, halfHeight).coerceAtLeast(MIN_RADIUS_PX)
            return CutoutGeometry(
                centerXPx = rect.exactCenterX(),
                centerYPx = rect.exactCenterY(),
                radiusPx = radius,
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
                rotation = rotation,
                source = CutoutSource.SYSTEM_DISPLAY_CUTOUT,
            )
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

            // Prefer compact punch-hole bounding rects near the top/left (OPPO A76 layout),
            // excluding wide bottom/navigation bars if any OEM quirk reports them.
            val candidates =
                rects.filter {
                    it.width() < screenWidthPx / 2 && it.height() < screenHeightPx / 3
                }
            val pool = candidates.ifEmpty { rects }
            return pool.minByOrNull { it.top * 2 + it.left }
        }

        /**
         * Provides an OPPO A76-aligned default estimate when an emulator or ColorOS build
         * reports an empty [DisplayCutout].
         */
        internal fun fallbackEstimate(
            screenWidthPx: Int,
            screenHeightPx: Int,
            rotation: Int,
            density: Float,
        ): CutoutGeometry {
            val portraitCenterX = FALLBACK_CENTER_X_DP * density
            val portraitCenterY = FALLBACK_CENTER_Y_DP * density
            val portraitRadius = FALLBACK_RADIUS_DP * density

            val (cx, cy) =
                when (rotation) {
                    Surface.ROTATION_90 -> portraitCenterY to (screenHeightPx - portraitCenterX)
                    Surface.ROTATION_180 -> (screenWidthPx - portraitCenterX) to (screenHeightPx - portraitCenterY)
                    Surface.ROTATION_270 -> (screenWidthPx - portraitCenterY) to portraitCenterX
                    else -> portraitCenterX to portraitCenterY
                }
            return CutoutGeometry(
                centerXPx = cx,
                centerYPx = cy,
                radiusPx = portraitRadius.coerceAtLeast(MIN_RADIUS_PX),
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
                rotation = rotation,
                source = CutoutSource.FALLBACK_ESTIMATE,
            )
        }

        companion object {
            private const val MIN_RADIUS_PX = 8f
            private const val FALLBACK_CENTER_X_DP = 32f
            private const val FALLBACK_CENTER_Y_DP = 28f
            private const val FALLBACK_RADIUS_DP = 14f
        }
    }
