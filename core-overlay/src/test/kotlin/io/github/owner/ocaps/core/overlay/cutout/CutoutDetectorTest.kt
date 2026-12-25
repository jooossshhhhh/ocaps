package io.github.owner.ocaps.core.overlay.cutout

import android.content.Context
import android.graphics.Rect
import android.view.DisplayCutout
import android.view.Surface
import androidx.test.core.app.ApplicationProvider
import io.kotest.matchers.floats.shouldBeWithinPercentageOf
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CutoutDetectorTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val detector = CutoutDetector(context)

    @Test
    fun `extracts center and radius from top-left display cutout rect`() {
        val rect = Rect(24, 18, 72, 66)
        val geometry =
            detector.geometryFromRect(
                rect = rect,
                screenWidthPx = 720,
                screenHeightPx = 1612,
                rotation = Surface.ROTATION_0,
            )

        geometry.centerXPx.shouldBeWithinPercentageOf(48f, 0.01)
        geometry.centerYPx.shouldBeWithinPercentageOf(42f, 0.01)
        geometry.radiusPx.shouldBeWithinPercentageOf(24f, 0.01)
        geometry.source shouldBe CutoutSource.SYSTEM_DISPLAY_CUTOUT
    }

    @Test
    fun `corrects top-bezel-attached boundingRectTop where top is zero and height exceeds width`() {
        // Android DisplayCutout.boundingRectTop extends from y=0 to bottom of punch-hole (e.g. 70px)
        val topBezelRect = Rect(48, 0, 92, 70)
        val geometry =
            detector.geometryFromRect(
                rect = topBezelRect,
                screenWidthPx = 720,
                screenHeightPx = 1612,
                rotation = Surface.ROTATION_0,
            )

        // Lens diameter = 92 - 48 = 44px -> radius = 22px, centerX = 70px, centerY = 70 - 22 = 48px
        geometry.centerXPx.shouldBeWithinPercentageOf(70f, 0.01)
        geometry.centerYPx.shouldBeWithinPercentageOf(48f, 0.01)
        geometry.radiusPx.shouldBeWithinPercentageOf(22f, 0.01)
        geometry.source shouldBe CutoutSource.SYSTEM_DISPLAY_CUTOUT
    }

    @Test
    fun `parses oplus screenhole property format accurately`() {
        val parsed = detector.parseOplusScreenholeRect("48,26:92,70:6")
        parsed shouldBe Rect(48, 26, 92, 70)

        val geometry =
            detector.geometryFromOplusPortraitRect(
                portraitRect = parsed!!,
                screenWidthPx = 720,
                screenHeightPx = 1612,
                rotation = Surface.ROTATION_0,
            )
        geometry.centerXPx.shouldBeWithinPercentageOf(70f, 0.01)
        geometry.centerYPx.shouldBeWithinPercentageOf(48f, 0.01)
        geometry.radiusPx.shouldBeWithinPercentageOf(22f, 0.01)
        geometry.source shouldBe CutoutSource.OPLUS_SYSTEM_PROPERTY
    }

    @Test
    fun `selects top-left punch-hole when multiple rects are reported`() {
        val topLeft = Rect(24, 18, 72, 66)
        val bottomBar = Rect(0, 1550, 720, 1612)
        val cutout =
            DisplayCutout
                .Builder()
                .setBoundingRectTop(topLeft)
                .setBoundingRectBottom(bottomBar)
                .build()

        val selected = detector.selectPunchHoleRect(cutout, 720, 1612)
        selected shouldBe topLeft
    }

    @Test
    fun `uses calibrated geometry in preference to system cutout`() {
        val calibration =
            CutoutCalibration(
                isCalibrated = true,
                portraitCenterXPx = 61f,
                portraitCenterYPx = 53f,
                portraitRadiusPx = 27f,
                referenceWidthPx = 720,
                referenceHeightPx = 1612,
            )

        val geometry = detector.detect(calibration)
        geometry.source shouldBe CutoutSource.USER_CALIBRATION
    }

    @Test
    fun `falls back to resolution-proportional OPPO A76 estimate when no system cutout is present`() {
        val geometry =
            detector.fallbackEstimate(
                screenWidthPx = 720,
                screenHeightPx = 1612,
                rotation = Surface.ROTATION_0,
            )
        geometry.source shouldBe CutoutSource.FALLBACK_ESTIMATE
        geometry.centerXPx.shouldBeWithinPercentageOf(70f, 0.01)
        geometry.centerYPx.shouldBeWithinPercentageOf(48f, 0.01)
        geometry.radiusPx.shouldBeWithinPercentageOf(22f, 0.01)
    }
}
