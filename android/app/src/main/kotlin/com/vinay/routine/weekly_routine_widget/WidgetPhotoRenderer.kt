package com.vinay.routine.weekly_routine_widget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.LruCache
import java.io.File
import kotlin.math.roundToInt

object WidgetPhotoRenderer
{
    private const val MAX_SHARP_PHOTO_EDGE = 1280

    private data class PhotoKey(
        val path: String,
        val blurRadius: Int,
        val scrimOpacityBits: Int,
    )

    private val cache = object : LruCache<PhotoKey, Bitmap>(12 * 1024 * 1024)
    {
        override fun sizeOf(key: PhotoKey, value: Bitmap): Int
        {
            return value.byteCount
        }
    }

    private val backdropCache = LruCache<Int, Bitmap>(16)

    fun renderBackdrop(color: Int): Bitmap
    {
        synchronized(backdropCache)
        {
            val cached = backdropCache.get(color)
            if (cached != null)
            {
                return cached
            }
            val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            bitmap.setPixel(0, 0, color)
            backdropCache.put(color, bitmap)
            return bitmap
        }
    }

    fun render(theme: WidgetTheme): Bitmap?
    {
        val fullResolutionPath = if (theme.blurRadius <= 0)
        {
            theme.photoPath?.takeIf(
                {
                    path -> File(path).isFile
                },
            )
        }
        else
        {
            null
        }
        val path = fullResolutionPath ?: theme.widgetPhotoPath ?: return null
        val key = PhotoKey(
            path = path,
            blurRadius = theme.blurRadius,
            scrimOpacityBits = java.lang.Float.floatToIntBits(theme.scrimOpacity),
        )
        synchronized(cache)
        {
            val cached = cache.get(key)
            if (cached != null)
            {
                return cached
            }
            val rendered = renderUncached(
                path,
                theme,
                if (fullResolutionPath != null) MAX_SHARP_PHOTO_EDGE else null,
            ) ?: return null
            cache.put(key, rendered)
            return rendered
        }
    }

    private fun renderUncached(
        path: String,
        theme: WidgetTheme,
        maxEdge: Int?,
    ): Bitmap?
    {
        val source = decodeSource(path, maxEdge) ?: return null
        val output: Bitmap
        if (theme.blurRadius <= 0)
        {
            val sharpCopy = source.copy(Bitmap.Config.ARGB_8888, true)
            if (sharpCopy == null)
            {
                source.recycle()
                return null
            }
            output = sharpCopy
        }
        else
        {
            val pixels = IntArray(source.width * source.height)
            val scratch = IntArray(pixels.size)
            source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
            val radius = (theme.blurRadius / 3).coerceAtLeast(1)
            for (pass in 0 until 3)
            {
                blurPass(
                    pixels = pixels,
                    scratch = scratch,
                    width = source.width,
                    height = source.height,
                    radius = radius,
                )
            }
            output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            output.setPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        }
        source.recycle()

        val compact = Bitmap.createBitmap(
            output.width,
            output.height,
            Bitmap.Config.RGB_565,
        )
        val canvas = Canvas(compact)
        canvas.drawColor(theme.background)
        canvas.drawBitmap(
            output,
            0f,
            0f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )
        val scrim = Paint(Paint.ANTI_ALIAS_FLAG)
        scrim.color = Color.argb(
            (theme.scrimOpacity * 255f).toInt().coerceIn(0, 255),
            0,
            0,
            0,
        )
        canvas.drawRect(0f, 0f, compact.width.toFloat(), compact.height.toFloat(), scrim)
        output.recycle()
        return compact
    }

    private fun decodeSource(path: String, maxEdge: Int?): Bitmap?
    {
        if (maxEdge == null)
        {
            return BitmapFactory.decodeFile(path)
        }
        val bounds = BitmapFactory.Options()
        bounds.inJustDecodeBounds = true
        BitmapFactory.decodeFile(path, bounds)
        val sourceEdge = maxOf(bounds.outWidth, bounds.outHeight)
        if (sourceEdge <= 0)
        {
            return null
        }

        var sampleSize = 1
        while (sourceEdge / sampleSize > maxEdge)
        {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options()
        options.inSampleSize = sampleSize
        options.inPreferredConfig = Bitmap.Config.ARGB_8888
        val decoded = BitmapFactory.decodeFile(path, options) ?: return null
        val decodedEdge = maxOf(decoded.width, decoded.height)
        if (decodedEdge <= maxEdge)
        {
            return decoded
        }

        val scale = maxEdge.toFloat() / decodedEdge
        val targetWidth = (decoded.width * scale).roundToInt().coerceAtLeast(1)
        val targetHeight = (decoded.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, targetWidth, targetHeight, true)
        if (scaled !== decoded)
        {
            decoded.recycle()
        }
        return scaled
    }

    private fun blurPass(
        pixels: IntArray,
        scratch: IntArray,
        width: Int,
        height: Int,
        radius: Int,
    )
    {
        for (y in 0 until height)
        {
            var alpha = 0
            var red = 0
            var green = 0
            var blue = 0
            val windowSize = radius * 2 + 1
            for (offset in -radius..radius)
            {
                val color = pixels[y * width + offset.coerceIn(0, width - 1)]
                alpha += color ushr 24 and 0xff
                red += color ushr 16 and 0xff
                green += color ushr 8 and 0xff
                blue += color and 0xff
            }
            for (x in 0 until width)
            {
                scratch[y * width + x] = packedColor(
                    alpha / windowSize,
                    red / windowSize,
                    green / windowSize,
                    blue / windowSize,
                )
                val removeX = (x - radius).coerceIn(0, width - 1)
                val addX = (x + radius + 1).coerceIn(0, width - 1)
                val removeColor = pixels[y * width + removeX]
                val addColor = pixels[y * width + addX]
                alpha += (addColor ushr 24 and 0xff) - (removeColor ushr 24 and 0xff)
                red += (addColor ushr 16 and 0xff) - (removeColor ushr 16 and 0xff)
                green += (addColor ushr 8 and 0xff) - (removeColor ushr 8 and 0xff)
                blue += (addColor and 0xff) - (removeColor and 0xff)
            }
        }
        for (x in 0 until width)
        {
            var alpha = 0
            var red = 0
            var green = 0
            var blue = 0
            val windowSize = radius * 2 + 1
            for (offset in -radius..radius)
            {
                val color = scratch[offset.coerceIn(0, height - 1) * width + x]
                alpha += color ushr 24 and 0xff
                red += color ushr 16 and 0xff
                green += color ushr 8 and 0xff
                blue += color and 0xff
            }
            for (y in 0 until height)
            {
                pixels[y * width + x] = packedColor(
                    alpha / windowSize,
                    red / windowSize,
                    green / windowSize,
                    blue / windowSize,
                )
                val removeY = (y - radius).coerceIn(0, height - 1)
                val addY = (y + radius + 1).coerceIn(0, height - 1)
                val removeColor = scratch[removeY * width + x]
                val addColor = scratch[addY * width + x]
                alpha += (addColor ushr 24 and 0xff) - (removeColor ushr 24 and 0xff)
                red += (addColor ushr 16 and 0xff) - (removeColor ushr 16 and 0xff)
                green += (addColor ushr 8 and 0xff) - (removeColor ushr 8 and 0xff)
                blue += (addColor and 0xff) - (removeColor and 0xff)
            }
        }
    }

    private fun packedColor(alpha: Int, red: Int, green: Int, blue: Int): Int
    {
        return (alpha.coerceIn(0, 255) shl 24) or
            (red.coerceIn(0, 255) shl 16) or
            (green.coerceIn(0, 255) shl 8) or
            blue.coerceIn(0, 255)
    }
}
