package com.vinay.routine.weekly_routine_widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.util.LruCache
import androidx.core.content.ContextCompat

object WidgetIconRenderer
{
    private data class IconKey(
        val iconRes: Int,
        val color: Int,
        val sizeDp: Int,
        val iconDp: Int,
        val densityBits: Int,
        val badge: Boolean,
    )

    private val cache = object : LruCache<IconKey, Bitmap>(2 * 1024 * 1024)
    {
        override fun sizeOf(key: IconKey, value: Bitmap): Int
        {
            return value.byteCount
        }
    }

    fun badgeBitmap(
        context: Context,
        badgeColor: Int,
        iconRes: Int,
        sizeDp: Int = 32,
        iconDp: Int = 16,
    ): Bitmap
    {
        require(sizeDp > 0)
        require(iconDp > 0 && iconDp <= sizeDp)
        val density = context.resources.displayMetrics.density
        val key = IconKey(
            iconRes = iconRes,
            color = badgeColor,
            sizeDp = sizeDp,
            iconDp = iconDp,
            densityBits = java.lang.Float.floatToIntBits(density),
            badge = true,
        )
        return cache.get(key) ?: createBadgeBitmap(
            context.applicationContext,
            badgeColor,
            iconRes,
            sizeDp,
            iconDp,
            density,
        ).also(
            {
                cache.put(key, it)
            },
        )
    }

    fun tintedIconBitmap(
        context: Context,
        iconRes: Int,
        tintColor: Int,
        sizeDp: Int = 16,
    ): Bitmap
    {
        require(sizeDp > 0)
        val density = context.resources.displayMetrics.density
        val key = IconKey(
            iconRes = iconRes,
            color = tintColor,
            sizeDp = sizeDp,
            iconDp = sizeDp,
            densityBits = java.lang.Float.floatToIntBits(density),
            badge = false,
        )
        return cache.get(key) ?: createTintedBitmap(
            context.applicationContext,
            iconRes,
            tintColor,
            sizeDp,
            density,
        ).also(
            {
                cache.put(key, it)
            },
        )
    }

    private fun createBadgeBitmap(
        context: Context,
        badgeColor: Int,
        iconRes: Int,
        sizeDp: Int,
        iconDp: Int,
        density: Float,
    ): Bitmap
    {
        val sizePx = (sizeDp * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val center = sizePx / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = badgeColor
        canvas.drawCircle(center, center, center, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = density * 0.75f
        paint.color = Color.argb(48, 255, 255, 255)
        canvas.drawCircle(center, center, center - paint.strokeWidth, paint)
        drawTintedDrawable(
            context,
            canvas,
            iconRes,
            Color.WHITE,
            sizePx,
            (iconDp * density).toInt().coerceAtLeast(1),
        )
        return bitmap
    }

    private fun createTintedBitmap(
        context: Context,
        iconRes: Int,
        tintColor: Int,
        sizeDp: Int,
        density: Float,
    ): Bitmap
    {
        val sizePx = (sizeDp * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        drawTintedDrawable(
            context,
            Canvas(bitmap),
            iconRes,
            tintColor,
            sizePx,
            sizePx,
        )
        return bitmap
    }

    private fun drawTintedDrawable(
        context: Context,
        canvas: Canvas,
        iconRes: Int,
        tintColor: Int,
        bitmapSize: Int,
        iconSize: Int,
    )
    {
        val drawable = ContextCompat.getDrawable(context, iconRes)
            ?: throw IllegalArgumentException("Icon resource $iconRes could not be loaded")
        drawable.mutate()
        drawable.setTint(tintColor)
        val left = (bitmapSize - iconSize) / 2
        val top = (bitmapSize - iconSize) / 2
        drawable.bounds = Rect(left, top, left + iconSize, top + iconSize)
        drawable.draw(canvas)
    }
}
