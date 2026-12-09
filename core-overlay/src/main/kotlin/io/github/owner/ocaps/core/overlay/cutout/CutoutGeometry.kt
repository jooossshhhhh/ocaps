package io.github.owner.ocaps.core.overlay.cutout

/**
 * Origin of the active camera cutout geometry.
 */
enum class CutoutSource {
    /** Manually aligned by the user in the calibration screen (highest precedence). */
    USER_CALIBRATION,

    /** Derived directly from Android's [android.view.DisplayCutout.getBoundingRects]. */
    SYSTEM_DISPLAY_CUTOUT,

    /** Default OPPO A76 top-left estimate used when OEM firmware omits cutout rects. */
    FALLBACK_ESTIMATE,
}

/**
 * Screen-space circular camera cutout geometry in raw physical pixels for the current rotation.
 *
 * @property centerXPx Horizontal center of the camera hole in display pixels.
 * @property centerYPx Vertical center of the camera hole in display pixels.
 * @property radiusPx Outer radius of the camera hole in display pixels.
 * @property screenWidthPx Current display width in pixels.
 * @property screenHeightPx Current display height in pixels.
 * @property rotation Surface rotation constant (`Surface.ROTATION_0`..`Surface.ROTATION_270`).
 * @property source How this geometry was obtained.
 */
data class CutoutGeometry(
    val centerXPx: Float,
    val centerYPx: Float,
    val radiusPx: Float,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val rotation: Int,
    val source: CutoutSource,
) {
    val diameterPx: Float get() = radiusPx * 2f
}

/**
 * User-calibrated cutout coordinates stored in portrait-orientation pixels so that
 * changing Display Size / DPI in ColorOS does not shift the physical lens position.
 */
data class CutoutCalibration(
    val isCalibrated: Boolean = false,
    val portraitCenterXPx: Float = 54f,
    val portraitCenterYPx: Float = 48f,
    val portraitRadiusPx: Float = 24f,
    val referenceWidthPx: Int = 720,
    val referenceHeightPx: Int = 1612,
) {
    /**
     * Transforms calibrated portrait coordinates into the active [rotation] and display bounds.
     */
    fun toCutoutGeometry(
        screenWidthPx: Int,
        screenHeightPx: Int,
        rotation: Int,
    ): CutoutGeometry {
        val portraitWidth =
            if (rotation == ROTATION_90 || rotation == ROTATION_270) {
                screenHeightPx.toFloat()
            } else {
                screenWidthPx.toFloat()
            }
        val portraitHeight =
            if (rotation == ROTATION_90 || rotation == ROTATION_270) {
                screenWidthPx.toFloat()
            } else {
                screenHeightPx.toFloat()
            }
        val scaleX = portraitWidth / referenceWidthPx.coerceAtLeast(1).toFloat()
        val scaleY = portraitHeight / referenceHeightPx.coerceAtLeast(1).toFloat()
        val px = portraitCenterXPx * scaleX
        val py = portraitCenterYPx * scaleY
        val pr = portraitRadiusPx * minOf(scaleX, scaleY)

        val (rx, ry) =
            when (rotation) {
                ROTATION_90 -> py to (screenHeightPx - px)
                ROTATION_180 -> (screenWidthPx - px) to (screenHeightPx - py)
                ROTATION_270 -> (screenWidthPx - py) to px
                else -> px to py
            }
        return CutoutGeometry(
            centerXPx = rx,
            centerYPx = ry,
            radiusPx = pr.coerceAtLeast(1f),
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
            rotation = rotation,
            source = CutoutSource.USER_CALIBRATION,
        )
    }

    companion object {
        const val ROTATION_0 = 0
        const val ROTATION_90 = 1
        const val ROTATION_180 = 2
        const val ROTATION_270 = 3

        /**
         * Converts active-rotation pixel coordinates back into canonical portrait reference pixels
         * for storage in DataStore.
         */
        fun fromActiveRotation(
            centerXPx: Float,
            centerYPx: Float,
            radiusPx: Float,
            screenWidthPx: Int,
            screenHeightPx: Int,
            rotation: Int,
        ): CutoutCalibration {
            val (px, py) =
                when (rotation) {
                    ROTATION_90 -> (screenHeightPx - centerYPx) to centerXPx
                    ROTATION_180 -> (screenWidthPx - centerXPx) to (screenHeightPx - centerYPx)
                    ROTATION_270 -> centerYPx to (screenWidthPx - centerXPx)
                    else -> centerXPx to centerYPx
                }
            val portraitWidth =
                if (rotation == ROTATION_90 || rotation == ROTATION_270) {
                    screenHeightPx
                } else {
                    screenWidthPx
                }
            val portraitHeight =
                if (rotation == ROTATION_90 || rotation == ROTATION_270) {
                    screenWidthPx
                } else {
                    screenHeightPx
                }
            return CutoutCalibration(
                isCalibrated = true,
                portraitCenterXPx = px,
                portraitCenterYPx = py,
                portraitRadiusPx = radiusPx.coerceAtLeast(6f),
                referenceWidthPx = portraitWidth.coerceAtLeast(1),
                referenceHeightPx = portraitHeight.coerceAtLeast(1),
            )
        }
    }
}
