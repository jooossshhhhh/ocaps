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
    val bubbleLeftPx: Float = 0f,
    val bubbleTopPx: Float = 0f,
    val bubbleSizePx: Float = 0f,
    val isBelowStatusBar: Boolean = false,
) {
    val rightPx: Float get() = leftPx + widthPx
    val bottomPx: Float get() = topPx + heightPx
    val hasSecondaryBubble: Boolean get() = bubbleSizePx > 0f
}

/**
 * Pure-math calculator for concentric top-left punch-hole pill, right-side secondary bubble,
 * and expanded card geometry tailored to the OPPO A76 display.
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
        activeExtraWidthPx: Float = 0f,
        activeExtraHeightPx: Float = 0f,
        hasSecondaryBubble: Boolean = false,
        bubbleGapPx: Float = 12f,
        expandBelowStatusBar: Boolean = false,
        customCompactCornerRadiusPx: Float = -1f,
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
                    cutout = cutout,
                    compactContentWidthPx = compactContentWidthPx,
                    clockHandlingMode = clockHandlingMode,
                    clockReserveWidthPx = clockReserveWidthPx,
                    activeExtraWidthPx = activeExtraWidthPx,
                    activeExtraHeightPx = activeExtraHeightPx,
                    hasSecondaryBubble = hasSecondaryBubble,
                    bubbleGapPx = bubbleGapPx,
                    screenEdgeMarginPx = screenEdgeMarginPx,
                    customCompactCornerRadiusPx = customCompactCornerRadiusPx,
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
                    expandBelowStatusBar = expandBelowStatusBar,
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

    @Suppress("LongParameterList")
    private fun compactSpec(
        anchor: AnchorMetrics,
        cutout: CutoutGeometry,
        compactContentWidthPx: Float,
        clockHandlingMode: ClockHandlingMode,
        clockReserveWidthPx: Float,
        activeExtraWidthPx: Float,
        activeExtraHeightPx: Float,
        hasSecondaryBubble: Boolean,
        bubbleGapPx: Float,
        screenEdgeMarginPx: Float,
        customCompactCornerRadiusPx: Float,
    ): PillLayoutSpec {
        val extraH = activeExtraHeightPx.coerceAtLeast(0f)
        val pillHeight = anchor.pillHeight + extraH
        val pillTop = (anchor.pillTop - extraH / 2f).coerceIn(0f, max(0f, cutout.screenHeightPx - pillHeight))
        val holeCenterInPillY = (cutout.centerYPx - pillTop).coerceAtLeast(anchor.holeRadius)

        val clockGap =
            if (clockHandlingMode == ClockHandlingMode.SHIFT) {
                clockReserveWidthPx.coerceAtLeast(0f)
            } else {
                0f
            }
        val contentStart = anchor.holeSafeRight + clockGap
        val bubbleReserve =
            if (hasSecondaryBubble) {
                pillHeight + bubbleGapPx.coerceAtLeast(4f)
            } else {
                0f
            }
        val maxMainWidth = max(pillHeight, anchor.maxAvailableWidth - bubbleReserve)
        val rawWidth =
            if (compactContentWidthPx <= 0f) {
                pillHeight
            } else {
                contentStart + compactContentWidthPx + activeExtraWidthPx.coerceAtLeast(0f) + anchor.safePadding
            }
        val finalWidth = rawWidth.coerceIn(pillHeight, maxMainWidth)
        val cornerRadius =
            if (customCompactCornerRadiusPx >= 0f) {
                customCompactCornerRadiusPx.coerceIn(0f, pillHeight / 2f)
            } else {
                pillHeight / 2f
            }

        val bubbleLeft =
            if (hasSecondaryBubble) {
                (anchor.pillLeft + finalWidth + bubbleGapPx.coerceAtLeast(4f))
                    .coerceAtMost(max(0f, cutout.screenWidthPx - pillHeight - screenEdgeMarginPx))
            } else {
                0f
            }

        return PillLayoutSpec(
            leftPx = anchor.pillLeft,
            topPx = pillTop,
            widthPx = finalWidth,
            heightPx = pillHeight,
            cornerRadiusPx = cornerRadius,
            holeCenterInPillXPx = anchor.holeCenterInPillX,
            holeCenterInPillYPx = holeCenterInPillY,
            holeRadiusPx = anchor.holeRadius,
            contentStartInPillXPx = contentStart,
            clockGapWidthPx = clockGap,
            bubbleLeftPx = bubbleLeft,
            bubbleTopPx = if (hasSecondaryBubble) pillTop else 0f,
            bubbleSizePx = if (hasSecondaryBubble) pillHeight else 0f,
        )
    }

    @Suppress("LongParameterList")
    private fun expandedSpec(
        anchor: AnchorMetrics,
        cutout: CutoutGeometry,
        targetHeight: Float,
        expandedWidthPx: Float,
        expandedCornerRadiusPx: Float,
        screenEdgeMarginPx: Float,
        expandBelowStatusBar: Boolean,
    ): PillLayoutSpec {
        val cardLeft =
            if (expandBelowStatusBar) {
                val maxWidth = max(anchor.pillHeight, cutout.screenWidthPx - screenEdgeMarginPx * 2f)
                val resolvedW = min(expandedWidthPx, maxWidth)
                ((cutout.screenWidthPx - resolvedW) / 2f).coerceAtLeast(screenEdgeMarginPx)
            } else {
                anchor.pillLeft
            }
        val cardTop =
            if (expandBelowStatusBar) {
                max(cutout.statusBarBottomPx + 8f, anchor.pillTop + anchor.pillHeight + 8f)
            } else {
                anchor.pillTop
            }
        val maxCardWidth =
            if (expandBelowStatusBar) {
                max(anchor.pillHeight, cutout.screenWidthPx - screenEdgeMarginPx * 2f)
            } else {
                anchor.maxAvailableWidth
            }
        val finalWidth = max(anchor.pillHeight, min(expandedWidthPx, maxCardWidth))
        val maxHeight = max(anchor.pillHeight, cutout.screenHeightPx - cardTop - screenEdgeMarginPx)
        val finalHeight = targetHeight.coerceIn(anchor.pillHeight, maxHeight)
        val corner = expandedCornerRadiusPx.coerceIn(anchor.pillRadius, finalHeight / 2f)
        val contentStart = if (expandBelowStatusBar) 0f else anchor.holeSafeRight

        return PillLayoutSpec(
            leftPx = cardLeft,
            topPx = cardTop,
            widthPx = finalWidth,
            heightPx = finalHeight,
            cornerRadiusPx = corner,
            holeCenterInPillXPx = if (expandBelowStatusBar) 0f else anchor.holeCenterInPillX,
            holeCenterInPillYPx = if (expandBelowStatusBar) 0f else anchor.holeCenterInPillY,
            holeRadiusPx = anchor.holeRadius,
            contentStartInPillXPx = contentStart,
            clockGapWidthPx = 0f,
            isBelowStatusBar = expandBelowStatusBar,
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
