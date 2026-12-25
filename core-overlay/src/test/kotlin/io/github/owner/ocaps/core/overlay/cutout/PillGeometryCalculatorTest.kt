package io.github.owner.ocaps.core.overlay.cutout

import io.github.owner.ocaps.core.events.ClockHandlingMode
import io.github.owner.ocaps.core.events.IslandVisualState
import io.kotest.matchers.floats.shouldBeWithinPercentageOf
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PillGeometryCalculatorTest {
    private val oppoA76Cutout =
        CutoutGeometry(
            centerXPx = 54f,
            centerYPx = 48f,
            radiusPx = 24f,
            screenWidthPx = 720,
            screenHeightPx = 1612,
            rotation = CutoutCalibration.ROTATION_0,
            source = CutoutSource.SYSTEM_DISPLAY_CUTOUT,
        )

    @Test
    fun `compact pill is concentric with top-left hole and wraps diameter plus padding`() {
        val padding = 6f
        val spec =
            PillGeometryCalculator.calculate(
                cutout = oppoA76Cutout,
                visualState = IslandVisualState.COMPACT,
                paddingPx = padding,
                compactContentWidthPx = 160f,
                expandedWidthPx = 460f,
                expandedHeightPx = 220f,
                quickActionsHeightPx = 170f,
                expandedCornerRadiusPx = 42f,
                clockHandlingMode = ClockHandlingMode.OVERLAP,
                clockReserveWidthPx = 78f,
                screenEdgeMarginPx = 18f,
            )

        val expectedRadius = oppoA76Cutout.radiusPx + padding
        spec.heightPx.shouldBeWithinPercentageOf(oppoA76Cutout.diameterPx + padding * 2f, 0.01)
        spec.cornerRadiusPx.shouldBeWithinPercentageOf(expectedRadius, 0.01)
        (spec.leftPx + spec.cornerRadiusPx).shouldBeWithinPercentageOf(oppoA76Cutout.centerXPx, 0.01)
        (spec.topPx + spec.cornerRadiusPx).shouldBeWithinPercentageOf(oppoA76Cutout.centerYPx, 0.01)
        spec.clockGapWidthPx shouldBe 0f
    }

    @Test
    fun `compact shift mode reserves clock gap to the right of hole safe zone`() {
        val overlap =
            PillGeometryCalculator.calculate(
                cutout = oppoA76Cutout,
                visualState = IslandVisualState.COMPACT,
                paddingPx = 6f,
                compactContentWidthPx = 140f,
                expandedWidthPx = 460f,
                expandedHeightPx = 220f,
                quickActionsHeightPx = 170f,
                expandedCornerRadiusPx = 42f,
                clockHandlingMode = ClockHandlingMode.OVERLAP,
                clockReserveWidthPx = 78f,
                screenEdgeMarginPx = 18f,
            )
        val shifted =
            PillGeometryCalculator.calculate(
                cutout = oppoA76Cutout,
                visualState = IslandVisualState.COMPACT,
                paddingPx = 6f,
                compactContentWidthPx = 140f,
                expandedWidthPx = 460f,
                expandedHeightPx = 220f,
                quickActionsHeightPx = 170f,
                expandedCornerRadiusPx = 42f,
                clockHandlingMode = ClockHandlingMode.SHIFT,
                clockReserveWidthPx = 78f,
                screenEdgeMarginPx = 18f,
            )

        shifted.leftPx shouldBe overlap.leftPx
        shifted.clockGapWidthPx shouldBe 78f
        shifted.contentStartInPillXPx shouldBe (overlap.contentStartInPillXPx + 78f)
        shifted.widthPx shouldBe (overlap.widthPx + 78f)
    }

    @Test
    fun `expanded card stays anchored left and expands right and downward within screen bounds`() {
        val spec =
            PillGeometryCalculator.calculate(
                cutout = oppoA76Cutout,
                visualState = IslandVisualState.EXPANDED,
                paddingPx = 6f,
                compactContentWidthPx = 140f,
                expandedWidthPx = 1000f,
                expandedHeightPx = 220f,
                quickActionsHeightPx = 170f,
                expandedCornerRadiusPx = 42f,
                clockHandlingMode = ClockHandlingMode.OVERLAP,
                clockReserveWidthPx = 78f,
                screenEdgeMarginPx = 18f,
            )

        spec.leftPx shouldBe 24f
        spec.topPx shouldBe 18f
        spec.rightPx shouldBe (720f - 18f)
        spec.heightPx shouldBe 220f
    }

    @Test
    fun `hidden state returns zero dimension bounds`() {
        val spec =
            PillGeometryCalculator.calculate(
                cutout = oppoA76Cutout,
                visualState = IslandVisualState.HIDDEN,
                paddingPx = 6f,
                compactContentWidthPx = 140f,
                expandedWidthPx = 460f,
                expandedHeightPx = 220f,
                quickActionsHeightPx = 170f,
                expandedCornerRadiusPx = 42f,
                clockHandlingMode = ClockHandlingMode.OVERLAP,
                clockReserveWidthPx = 78f,
                screenEdgeMarginPx = 18f,
            )
        spec.widthPx shouldBe 0f
        spec.heightPx shouldBe 0f
    }

    @Test
    fun `calibration round-trip preserves portrait camera position across rotations`() {
        val calibration =
            CutoutCalibration.fromActiveRotation(
                centerXPx = 48f,
                centerYPx = 666f,
                radiusPx = 24f,
                screenWidthPx = 1612,
                screenHeightPx = 720,
                rotation = CutoutCalibration.ROTATION_90,
            )

        calibration.referenceWidthPx shouldBe 720
        calibration.referenceHeightPx shouldBe 1612
        calibration.portraitCenterXPx.shouldBeWithinPercentageOf(54f, 0.01)
        calibration.portraitCenterYPx.shouldBeWithinPercentageOf(48f, 0.01)

        val restoredPortrait =
            calibration.toCutoutGeometry(
                screenWidthPx = 720,
                screenHeightPx = 1612,
                rotation = CutoutCalibration.ROTATION_0,
            )
        restoredPortrait.centerXPx.shouldBeWithinPercentageOf(54f, 0.01)
        restoredPortrait.centerYPx.shouldBeWithinPercentageOf(48f, 0.01)
        restoredPortrait.source shouldBe CutoutSource.USER_CALIBRATION

        val rotated270 =
            calibration.toCutoutGeometry(
                screenWidthPx = 1612,
                screenHeightPx = 720,
                rotation = CutoutCalibration.ROTATION_270,
            )
        rotated270.centerXPx.shouldBeWithinPercentageOf(1564f, 0.01)
        rotated270.centerYPx.shouldBeWithinPercentageOf(54f, 0.01)
    }

    @Test
    fun `secondary activity bubble spawns cleanly to the right of top-left compact pill`() {
        val spec =
            PillGeometryCalculator.calculate(
                cutout = oppoA76Cutout,
                visualState = IslandVisualState.COMPACT,
                paddingPx = 6f,
                compactContentWidthPx = 180f,
                expandedWidthPx = 640f,
                expandedHeightPx = 220f,
                quickActionsHeightPx = 170f,
                expandedCornerRadiusPx = 42f,
                clockHandlingMode = ClockHandlingMode.OVERLAP,
                clockReserveWidthPx = 78f,
                screenEdgeMarginPx = 18f,
                hasSecondaryBubble = true,
                bubbleGapPx = 12f,
            )

        spec.hasSecondaryBubble shouldBe true
        spec.bubbleSizePx shouldBe spec.heightPx
        (spec.bubbleLeftPx >= spec.rightPx + 11.9f) shouldBe true
        (spec.bubbleLeftPx + spec.bubbleSizePx <= 720f - 18f) shouldBe true
    }

    @Test
    fun `expanded card below status bar centers horizontally beneath cutout strip`() {
        val spec =
            PillGeometryCalculator.calculate(
                cutout = oppoA76Cutout,
                visualState = IslandVisualState.EXPANDED,
                paddingPx = 6f,
                compactContentWidthPx = 140f,
                expandedWidthPx = 640f,
                expandedHeightPx = 240f,
                quickActionsHeightPx = 170f,
                expandedCornerRadiusPx = 42f,
                clockHandlingMode = ClockHandlingMode.OVERLAP,
                clockReserveWidthPx = 78f,
                screenEdgeMarginPx = 18f,
                expandBelowStatusBar = true,
            )

        spec.isBelowStatusBar shouldBe true
        (spec.topPx > oppoA76Cutout.centerYPx + oppoA76Cutout.radiusPx) shouldBe true
        spec.contentStartInPillXPx shouldBe 0f
    }
}
