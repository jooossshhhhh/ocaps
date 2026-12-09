package io.github.owner.ocaps.feature.notifications

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.util.Log
import androidx.core.graphics.createBitmap

/**
 * Safely decodes and downscales notification icons/bitmaps without risking OOM or crashes on
 * malformed OEM or third-party notification payloads.
 */
object SafeBitmapDecoder {
    private const val TAG = "OcapsSafeBitmap"
    const val DEFAULT_MAX_SIZE_PX = 96

    fun decodeIconSafely(
        context: Context,
        icon: Icon?,
        maxSizePx: Int = DEFAULT_MAX_SIZE_PX,
    ): Bitmap? {
        if (icon == null) return null
        return runCatching {
            val drawable = icon.loadDrawable(context) ?: return null
            drawableToBoundedBitmap(drawable, maxSizePx)
        }.onFailure { err ->
            Log.w(TAG, "Ignoring malformed notification icon", err)
        }.getOrNull()
    }

    fun downscaleSafely(
        source: Bitmap?,
        maxSizePx: Int = DEFAULT_MAX_SIZE_PX,
    ): Bitmap? {
        if (source == null || source.isRecycled) return null
        val w = source.width
        val h = source.height
        if (w <= 0 || h <= 0) return null
        return runCatching {
            val safeSource =
                if (source.config == Bitmap.Config.HARDWARE) {
                    source.copy(Bitmap.Config.ARGB_8888, false) ?: return null
                } else {
                    source
                }
            if (w <= maxSizePx && h <= maxSizePx) {
                if (safeSource === source) source.copy(Bitmap.Config.ARGB_8888, false) else safeSource
            } else {
                val scale = maxSizePx.toFloat() / maxOf(w, h).toFloat()
                val targetW = (w * scale).toInt().coerceAtLeast(1)
                val targetH = (h * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(safeSource, targetW, targetH, true)
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to downscale notification bitmap safely", err)
        }.getOrNull()
    }

    fun drawableToBoundedBitmap(
        drawable: Drawable,
        maxSizePx: Int = DEFAULT_MAX_SIZE_PX,
    ): Bitmap? {
        if (drawable is BitmapDrawable) {
            val bmp = drawable.bitmap
            if (bmp != null && !bmp.isRecycled) {
                return downscaleSafely(bmp, maxSizePx)
            }
        }
        return runCatching {
            val rawW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxSizePx
            val rawH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxSizePx
            val scale =
                if (maxOf(rawW, rawH) > maxSizePx) {
                    maxSizePx.toFloat() / maxOf(rawW, rawH).toFloat()
                } else {
                    1f
                }
            val targetW = (rawW * scale).toInt().coerceIn(1, maxSizePx)
            val targetH = (rawH * scale).toInt().coerceIn(1, maxSizePx)
            val output = createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            drawable.setBounds(0, 0, targetW, targetH)
            drawable.draw(canvas)
            output
        }.onFailure { err ->
            Log.w(TAG, "Failed to render notification drawable safely", err)
        }.getOrNull()
    }
}
