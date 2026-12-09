package io.github.owner.ocaps.feature.notifications

import android.content.Context
import android.graphics.Bitmap
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SafeBitmapDecoderTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `null icon and recycled bitmap return null safely`() {
        SafeBitmapDecoder.decodeIconSafely(context, null) shouldBe null

        val recycled = createBitmap(32, 32)
        recycled.recycle()
        SafeBitmapDecoder.downscaleSafely(recycled) shouldBe null
    }

    @Test
    fun `oversized bitmap is downscaled within maximum bounds`() {
        val huge = createBitmap(512, 256)
        val scaled = SafeBitmapDecoder.downscaleSafely(huge, maxSizePx = 96)!!

        scaled.width shouldBe 96
        scaled.height shouldBe 48
        scaled.config shouldBe Bitmap.Config.ARGB_8888
    }
}
