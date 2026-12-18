package com.vinay.routine.weekly_routine_widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.util.LruCache
import androidx.core.content.ContextCompat

object WidgetIconRenderer
{
    private sealed class BitmapKey

    private data class IconKey(
        val iconRes: Int,
        val color: Int,
        val sizeDp: Int,
        val iconDp: Int,
        val densityBits: Int,
        val badge: Boolean,
    ) : BitmapKey()

    private data class CheckRingKey(
        val color: Int,
        val completed: Boolean,
        val sizeDp: Int,
        val densityBits: Int,
    ) : BitmapKey()

    private data class ProgressRingKey(
        val dayLabel: String,
        val done: Int,
        val total: Int,
        val selected: Boolean,
        val accent: Int,
        val mutedText: Int,
        val sizeDp: Int,
        val densityBits: Int,
    ) : BitmapKey()

    private val cache = object : LruCache<BitmapKey, Bitmap>(6 * 1024 * 1024)
    {
        override fun sizeOf(key: BitmapKey, value: Bitmap): Int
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
        return cachedBitmap(key)
        {
            createBadgeBitmap(
                context.applicationContext,
                badgeColor,
                iconRes,
                sizeDp,
                iconDp,
                density,
            )
        }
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
        return cachedBitmap(key)
        {
            createTintedBitmap(
                context.applicationContext,
                iconRes,
                tintColor,
                sizeDp,
                density,
            )
        }
    }

    fun checkRingBitmap(
        context: Context,
        color: Int,
        completed: Boolean,
        sizeDp: Int = 24,
    ): Bitmap
    {
        require(sizeDp > 0)
        val density = context.resources.displayMetrics.density
        val key = CheckRingKey(
            color = color,
            completed = completed,
            sizeDp = sizeDp,
            densityBits = java.lang.Float.floatToIntBits(density),
        )
        return cachedBitmap(key)
        {
            createCheckRingBitmap(color, completed, sizeDp, density)
        }
    }

    fun progressRingBitmap(
        context: Context,
        dayLabel: String,
        done: Int,
        total: Int,
        selected: Boolean,
        theme: WidgetTheme,
        sizeDp: Int = 28,
    ): Bitmap
    {
        require(sizeDp > 0)
        val density = context.resources.displayMetrics.density
        val key = ProgressRingKey(
            dayLabel = dayLabel,
            done = done,
            total = total,
            selected = selected,
            accent = theme.accent,
            mutedText = theme.mutedText,
            sizeDp = sizeDp,
            densityBits = java.lang.Float.floatToIntBits(density),
        )
        return cachedBitmap(key)
        {
            createProgressRingBitmap(
                dayLabel,
                done,
                total,
                selected,
                theme.accent,
                theme.mutedText,
                sizeDp,
                density,
            )
        }
    }

    private fun cachedBitmap(key: BitmapKey, create: () -> Bitmap): Bitmap
    {
        synchronized(cache)
        {
            val cached = cache.get(key)
            if (cached != null)
            {
                return cached
            }
            val bitmap = create()
            cache.put(key, bitmap)
            return bitmap
        }
    }

    private fun createCheckRingBitmap(
        color: Int,
        completed: Boolean,
        sizeDp: Int,
        density: Float,
    ): Bitmap
    {
        val size = (sizeDp * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val center = size / 2f
        val stroke = 2f * density
        val radius = center - stroke
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (completed)
        {
            paint.style = Paint.Style.FILL
            paint.color = color
            canvas.drawCircle(center, center, radius, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f * density
            paint.color = Color.WHITE
            val check = Path()
            check.moveTo(size * 0.29f, size * 0.51f)
            check.lineTo(size * 0.44f, size * 0.66f)
            check.lineTo(size * 0.73f, size * 0.35f)
            canvas.drawPath(check, paint)
        }
        else
        {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = stroke
            paint.color = color
            canvas.drawCircle(center, center, radius, paint)
        }
        return bitmap
    }

    private fun createProgressRingBitmap(
        dayLabel: String,
        done: Int,
        total: Int,
        selected: Boolean,
        accent: Int,
        mutedText: Int,
        sizeDp: Int,
        density: Float,
    ): Bitmap
    {
        val size = (sizeDp * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = 1.8f * density
        val inset = stroke
        val bounds = RectF(inset, inset, size - inset, size - inset)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = stroke
        paint.color = Color.argb(
            51,
            Color.red(mutedText),
            Color.green(mutedText),
            Color.blue(mutedText),
        )
        canvas.drawArc(bounds, 0f, 360f, false, paint)
        if (total > 0 && done > 0)
        {
            paint.color = accent
            paint.strokeCap = Paint.Cap.ROUND
            canvas.drawArc(bounds, -90f, 360f * done.toFloat() / total, false, paint)
        }
        paint.style = Paint.Style.FILL
        paint.typeface = android.graphics.Typeface.create(
            android.graphics.Typeface.DEFAULT,
            android.graphics.Typeface.BOLD,
        )
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 10f * density
        paint.color = if (selected) accent else mutedText
        val baseline = size / 2f - (paint.ascent() + paint.descent()) / 2f
        canvas.drawText(dayLabel, size / 2f, baseline, paint)
        return bitmap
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
