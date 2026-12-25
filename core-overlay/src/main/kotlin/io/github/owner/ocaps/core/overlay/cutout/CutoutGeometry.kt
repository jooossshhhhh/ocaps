package io.github.owner.ocaps.core.overlay.cutout

/**
 * Origin of the active camera cutout geometry.
 */
enum class CutoutSource {
    /** Manually aligned by the user in Position & Size / Calibration (highest precedence). */
    USER_CALIBRATION,

    /** Tight optical lens bounds extracted from API 31+ [android.view.DisplayCutout.getCutoutPath]. */
    SYSTEM_CUTOUT_PATH,

    /** Factory hardware lens coordinates read from Oplus/ColorOS screenhole system properties. */
    OPLUS_SYSTEM_PROPERTY,

    /** Derived from Android's [android.view.DisplayCutout.getBoundingRects] (with y=0 bezel correction). */
    SYSTEM_DISPLAY_CUTOUT,

    /** Resolution-proportional OPPO A76 (CPH2375) top-left estimate when firmware omits cutout data. */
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
 * @property statusBarBottomPx Safe bottom edge of the status bar / cutout strip in physical pixels.
 */
data class CutoutGeometry(
    val centerXPx: Float,
    val centerYPx: Float,
    val radiusPx: Float,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val rotation: Int,
    val source: CutoutSource,
    val statusBarBottomPx: Float = (centerYPx + radiusPx + 8f),
) {
    val diameterPx: Float get() = radiusPx * 2f
}

/**
 * Live diagnostic snapshot surfaced in About -> Cutout Diagnostics for verifying OPPO A76 alignment.
 */
data class CutoutDiagnostics(
    val deviceModel: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val densityDpi: Int,
    val density: Float,
    val rotation: Int,
    val cutoutPathBounds: String,
    val boundingRectsSummary: String,
    val oplusPropertyRaw: String,
    val resolvedGeometry: CutoutGeometry,
)

/**
 * User-calibrated cutout coordinates stored in portrait-orientation pixels so that
 * changing Display Size / DPI in ColorOS does not shift the physical lens position.
 */
data class CutoutCalibration(
    val isCalibrated: Boolean = false,
    val portraitCenterXPx: Float = OPPO_A76_CENTER_X_PX,
    val portraitCenterYPx: Float = OPPO_A76_CENTER_Y_PX,
    val portraitRadiusPx: Float = OPPO_A76_RADIUS_PX,
    val referenceWidthPx: Int = OPPO_A76_REF_WIDTH_PX,
    val referenceHeightPx: Int = OPPO_A76_REF_HEIGHT_PX,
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
            statusBarBottomPx = (ry + pr + 8f).coerceAtLeast(OPPO_A76_STATUS_BAR_BOTTOM_PX * scaleY),
        )
    }

    companion object {
        const val ROTATION_0 = 0
        const val ROTATION_90 = 1
        const val ROTATION_180 = 2
        const val ROTATION_270 = 3

        /** Verified OPPO A76 (CPH2375) 6.56" 720x1612 HD+ (269 PPI) portrait punch-hole reference metrics. */
        const val OPPO_A76_REF_WIDTH_PX = 720
        const val OPPO_A76_REF_HEIGHT_PX = 1612
        const val OPPO_A76_CENTER_X_PX = 70f
        const val OPPO_A76_CENTER_Y_PX = 48f
        const val OPPO_A76_RADIUS_PX = 22f
        const val OPPO_A76_STATUS_BAR_BOTTOM_PX = 78f

        /**
         * Returns a ready-to-apply calibration preset tuned to the OPPO A76 (CPH2375) top-left hole.
         */
        fun oppoA76Preset(): CutoutCalibration =
            CutoutCalibration(
                isCalibrated = true,
                portraitCenterXPx = OPPO_A76_CENTER_X_PX,
                portraitCenterYPx = OPPO_A76_CENTER_Y_PX,
                portraitRadiusPx = OPPO_A76_RADIUS_PX,
                referenceWidthPx = OPPO_A76_REF_WIDTH_PX,
                referenceHeightPx = OPPO_A76_REF_HEIGHT_PX,
            )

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
