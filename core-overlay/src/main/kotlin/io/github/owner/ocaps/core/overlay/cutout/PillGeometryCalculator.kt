package io.github.owner.ocaps.core.overlay.cutout

import io.github.owner.ocaps.core.events.ClockHandlingMode
import io.github.owner.ocaps.core.events.IslandVisualState
import kotlin.math.max
import kotlin.math.min

/**
 * Computed pixel bounds and inner layout offsets for the Ocaps overlay window and capsule shape.
 *
 * All dimensions are in physical pixels so the capsule stays aligned to the display cutout
 * independently of font/display scaling.
 */
data class PillLayoutSpec(
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float,
    val cornerRadiusPx: Float,
    val holeCenterInPillXPx: Float,
    val holeCenterInPillYPx: Float,
    val holeRadiusPx: Float,
    val contentStartInPillXPx: Float,
    val clockGapWidthPx: Float,
) {
    val rightPx: Float get() = leftPx + widthPx
    val bottomPx: Float get() = topPx + heightPx
}

/**
 * Pure-math calculator for concentric top-left punch-hole pill and expanded card geometry.
 */
object PillGeometryCalculator {
    /**
     * Computes exact pixel bounds for [visualState] anchored around [cutout].
     */
    @Suppress("LongParameterList")
    fun calculate(
        cutout: CutoutGeometry,
        visualState: IslandVisualState,
        paddingPx: Float,
        compactContentWidthPx: Float,
        expandedWidthPx: Float,
        expandedHeightPx: Float,
        quickActionsHeightPx: Float,
        expandedCornerRadiusPx: Float,
        clockHandlingMode: ClockHandlingMode,
        clockReserveWidthPx: Float,
        screenEdgeMarginPx: Float,
        verticalOffsetPx: Float = 0f,
        horizontalOffsetPx: Float = 0f,
    ): PillLayoutSpec {
        if (visualState == IslandVisualState.HIDDEN) {
            return hiddenSpec(cutout)
        }

        val anchor =
            computeAnchor(
                cutout = cutout,
                paddingPx = paddingPx,
                screenEdgeMarginPx = screenEdgeMarginPx,
                verticalOffsetPx = verticalOffsetPx,
                horizontalOffsetPx = horizontalOffsetPx,
            )

        return when (visualState) {
            IslandVisualState.IDLE -> idleSpec(anchor)
            IslandVisualState.COMPACT ->
                compactSpec(
                    anchor = anchor,
                    compactContentWidthPx = compactContentWidthPx,
                    clockHandlingMode = clockHandlingMode,
                    clockReserveWidthPx = clockReserveWidthPx,
                )

            IslandVisualState.EXPANDED,
            IslandVisualState.QUICK_ACTIONS,
            ->
                expandedSpec(
                    anchor = anchor,
                    cutout = cutout,
                    targetHeight =
                        if (visualState == IslandVisualState.QUICK_ACTIONS) {
                            quickActionsHeightPx
                        } else {
                            expandedHeightPx
                        },
                    expandedWidthPx = expandedWidthPx,
                    expandedCornerRadiusPx = expandedCornerRadiusPx,
                    screenEdgeMarginPx = screenEdgeMarginPx,
                )

            IslandVisualState.HIDDEN -> hiddenSpec(cutout)
        }
    }

    private fun computeAnchor(
        cutout: CutoutGeometry,
        paddingPx: Float,
        screenEdgeMarginPx: Float,
        verticalOffsetPx: Float,
        horizontalOffsetPx: Float,
    ): AnchorMetrics {
        val safePadding = paddingPx.coerceAtLeast(2f)
        val pillRadius = cutout.radiusPx + safePadding
        val pillHeight = pillRadius * 2f
        val maxLeft = max(0f, cutout.screenWidthPx - pillHeight - screenEdgeMarginPx)
        val pillLeft = (cutout.centerXPx - pillRadius + horizontalOffsetPx).coerceIn(0f, maxLeft)
        val pillTop =
            (cutout.centerYPx - pillRadius + verticalOffsetPx)
                .coerceIn(0f, max(0f, cutout.screenHeightPx - pillHeight))
        val holeCenterInPillX = (cutout.centerXPx - pillLeft).coerceAtLeast(cutout.radiusPx)
        val holeCenterInPillY = (cutout.centerYPx - pillTop).coerceAtLeast(cutout.radiusPx)
        val holeSafeRight = holeCenterInPillX + cutout.radiusPx + safePadding
        val maxAvailableWidth = max(pillHeight, cutout.screenWidthPx - pillLeft - screenEdgeMarginPx)

        return AnchorMetrics(
            safePadding = safePadding,
            pillRadius = pillRadius,
            pillHeight = pillHeight,
            pillLeft = pillLeft,
            pillTop = pillTop,
            holeCenterInPillX = holeCenterInPillX,
            holeCenterInPillY = holeCenterInPillY,
            holeRadius = cutout.radiusPx,
            holeSafeRight = holeSafeRight,
            maxAvailableWidth = maxAvailableWidth,
        )
    }

    private fun hiddenSpec(cutout: CutoutGeometry): PillLayoutSpec =
        PillLayoutSpec(
            leftPx = cutout.centerXPx,
            topPx = cutout.centerYPx,
            widthPx = 0f,
            heightPx = 0f,
            cornerRadiusPx = 0f,
            holeCenterInPillXPx = 0f,
            holeCenterInPillYPx = 0f,
            holeRadiusPx = cutout.radiusPx,
            contentStartInPillXPx = 0f,
            clockGapWidthPx = 0f,
        )

    private fun idleSpec(anchor: AnchorMetrics): PillLayoutSpec =
        PillLayoutSpec(
            leftPx = anchor.pillLeft,
            topPx = anchor.pillTop,
            widthPx = anchor.pillHeight,
            heightPx = anchor.pillHeight,
            cornerRadiusPx = anchor.pillRadius,
            holeCenterInPillXPx = anchor.holeCenterInPillX,
            holeCenterInPillYPx = anchor.holeCenterInPillY,
            holeRadiusPx = anchor.holeRadius,
            contentStartInPillXPx = anchor.holeSafeRight,
            clockGapWidthPx = 0f,
        )

    private fun compactSpec(
        anchor: AnchorMetrics,
        compactContentWidthPx: Float,
        clockHandlingMode: ClockHandlingMode,
        clockReserveWidthPx: Float,
    ): PillLayoutSpec {
        val clockGap =
            if (clockHandlingMode == ClockHandlingMode.SHIFT) {
                clockReserveWidthPx.coerceAtLeast(0f)
            } else {
                0f
            }
        val contentStart = anchor.holeSafeRight + clockGap
        val rawWidth =
            if (compactContentWidthPx <= 0f) {
                anchor.pillHeight
            } else {
                contentStart + compactContentWidthPx + anchor.safePadding
            }
        val finalWidth = rawWidth.coerceIn(anchor.pillHeight, anchor.maxAvailableWidth)
        return PillLayoutSpec(
            leftPx = anchor.pillLeft,
            topPx = anchor.pillTop,
            widthPx = finalWidth,
            heightPx = anchor.pillHeight,
            cornerRadiusPx = anchor.pillRadius,
            holeCenterInPillXPx = anchor.holeCenterInPillX,
            holeCenterInPillYPx = anchor.holeCenterInPillY,
            holeRadiusPx = anchor.holeRadius,
            contentStartInPillXPx = contentStart,
            clockGapWidthPx = clockGap,
        )
    }

    private fun expandedSpec(
        anchor: AnchorMetrics,
        cutout: CutoutGeometry,
        targetHeight: Float,
        expandedWidthPx: Float,
        expandedCornerRadiusPx: Float,
        screenEdgeMarginPx: Float,
    ): PillLayoutSpec {
        val finalWidth = max(anchor.pillHeight, min(expandedWidthPx, anchor.maxAvailableWidth))
        val maxHeight = max(anchor.pillHeight, cutout.screenHeightPx - anchor.pillTop - screenEdgeMarginPx)
        val finalHeight = targetHeight.coerceIn(anchor.pillHeight, maxHeight)
        val corner = expandedCornerRadiusPx.coerceIn(anchor.pillRadius, finalHeight / 2f)
        return PillLayoutSpec(
            leftPx = anchor.pillLeft,
            topPx = anchor.pillTop,
            widthPx = finalWidth,
            heightPx = finalHeight,
            cornerRadiusPx = corner,
            holeCenterInPillXPx = anchor.holeCenterInPillX,
            holeCenterInPillYPx = anchor.holeCenterInPillY,
            holeRadiusPx = anchor.holeRadius,
            contentStartInPillXPx = anchor.holeSafeRight,
            clockGapWidthPx = 0f,
        )
    }

    private data class AnchorMetrics(
        val safePadding: Float,
        val pillRadius: Float,
        val pillHeight: Float,
        val pillLeft: Float,
        val pillTop: Float,
        val holeCenterInPillX: Float,
        val holeCenterInPillY: Float,
        val holeRadius: Float,
        val holeSafeRight: Float,
        val maxAvailableWidth: Float,
    )
}
