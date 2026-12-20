package com.vinay.routine.weekly_routine_widget

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.util.LruCache
import android.util.TypedValue
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.PathParser
import java.util.Locale
import kotlin.math.ceil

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

    private data class SymbolBitmapKey(
        val symbolKey: String,
        val color: Int,
        val sizeDp: Int,
        val iconDp: Int,
        val densityBits: Int,
    ) : BitmapKey()

    private data class CheckRingKey(
        val color: Int,
        val completed: Boolean,
        val foreground: Int,
        val sizeDp: Int,
        val densityBits: Int,
    ) : BitmapKey()

    private data class WeekDashKey(
        val dayLabel: String,
        val done: Int,
        val total: Int,
        val selected: Boolean,
        val accent: Int,
        val text: Int,
        val mutedText: Int,
        val densityBits: Int,
    ) : BitmapKey()

    private data class TitleKey(
        val text: String,
        val color: Int,
        val textSizeBits: Int,
        val textSizePxBits: Int,
        val densityBits: Int,
    ) : BitmapKey()

    private val cache = object : LruCache<BitmapKey, Bitmap>(6 * 1024 * 1024)
    {
        override fun sizeOf(key: BitmapKey, value: Bitmap): Int
        {
            return value.byteCount
        }
    }

    val featuredSymbolKeys: List<String>
        get() = builtInSymbolDrawables.keys.toList()

    private val builtInSymbolDrawables = linkedMapOf(
        "lotus" to R.drawable.ic_vec_lotus,
        "diya" to R.drawable.ic_vec_diya,
        "tulsi" to R.drawable.ic_vec_tulsi,
        "runner" to R.drawable.ic_vec_runner,
        "temple" to R.drawable.ic_vec_temple,
        "laptop" to R.drawable.ic_vec_laptop,
        "dumbbell" to R.drawable.ic_vec_dumbbell,
        "book" to R.drawable.ic_vec_book,
        "trophy" to R.drawable.ic_vec_trophy,
        "terminal" to R.drawable.ic_vec_terminal,
        "journal" to R.drawable.ic_vec_journal,
        "game" to R.drawable.ic_vec_game,
        "spark" to R.drawable.ic_vec_spark,
    )

    fun badgeBitmap(
        context: Context,
        iconRes: Int,
        theme: WidgetTheme,
        completed: Boolean,
        sizeDp: Int = 32,
        iconDp: Int = 16,
    ): Bitmap
    {
        require(sizeDp > 0)
        require(iconDp > 0 && iconDp <= sizeDp)
        val density = context.resources.displayMetrics.density
        val tintColor = if (completed) theme.accent else theme.text
        val key = IconKey(
            iconRes = iconRes,
            color = tintColor,
            sizeDp = sizeDp,
            iconDp = iconDp,
            densityBits = java.lang.Float.floatToIntBits(density),
            badge = true,
        )
        return cachedBitmap(key)
        {
            createBadgeBitmap(
                context.applicationContext,
                tintColor,
                iconRes,
                sizeDp,
                iconDp,
                density,
            )
        }
    }

    fun symbolBadgeBitmap(
        context: Context,
        symbolKey: String,
        theme: WidgetTheme,
        completed: Boolean,
        sizeDp: Int = 32,
        iconDp: Int = 16,
    ): Bitmap
    {
        require(sizeDp > 0)
        require(iconDp > 0 && iconDp <= sizeDp)
        val builtInDrawable = builtInSymbolDrawables[symbolKey]
        if (builtInDrawable != null)
        {
            return badgeBitmap(
                context,
                builtInDrawable,
                theme,
                completed,
                sizeDp,
                iconDp,
            )
        }
        val symbol = SymbolCatalog.byKey(symbolKey)
            ?: return badgeBitmap(context, R.drawable.ic_vec_spark, theme, completed, sizeDp, iconDp)
        val density = context.resources.displayMetrics.density
        val tintColor = if (completed) theme.accent else theme.text
        val key = SymbolBitmapKey(
            symbolKey = symbol.key,
            color = tintColor,
            sizeDp = sizeDp,
            iconDp = iconDp,
            densityBits = java.lang.Float.floatToIntBits(density),
        )
        return cachedBitmap(key)
        {
            createSymbolBadgeBitmap(
                symbol,
                tintColor,
                sizeDp,
                iconDp,
                density,
            )
        }
    }

    fun tintedSymbolBitmap(
        context: Context,
        symbolKey: String,
        tintColor: Int,
        sizeDp: Int = 14,
    ): Bitmap
    {
        require(sizeDp > 0)
        val builtInDrawable = builtInSymbolDrawables[symbolKey]
        if (builtInDrawable != null)
        {
            return tintedIconBitmap(context, builtInDrawable, tintColor, sizeDp)
        }
        val symbol = SymbolCatalog.byKey(symbolKey)
            ?: return tintedIconBitmap(context, R.drawable.ic_vec_spark, tintColor, sizeDp)
        val density = context.resources.displayMetrics.density
        val key = SymbolBitmapKey(
            symbolKey = symbol.key,
            color = tintColor,
            sizeDp = sizeDp,
            iconDp = sizeDp,
            densityBits = java.lang.Float.floatToIntBits(density),
        )
        return cachedBitmap(key)
        {
            createTintedSymbolBitmap(
                symbol,
                tintColor,
                sizeDp,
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

    fun renderTitleBitmap(
        context: Context,
        text: String,
        color: Int,
        textSizeSp: Float,
    ): Bitmap
    {
        require(textSizeSp > 0f && textSizeSp.isFinite())
        val metrics = context.resources.displayMetrics
        val textSizePx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            textSizeSp,
            metrics,
        )
        val density = metrics.density
        val key = TitleKey(
            text = text,
            color = color,
            textSizeBits = java.lang.Float.floatToIntBits(textSizeSp),
            textSizePxBits = java.lang.Float.floatToIntBits(textSizePx),
            densityBits = java.lang.Float.floatToIntBits(density),
        )
        return cachedBitmap(key)
        {
            createTitleBitmap(
                context.applicationContext,
                text,
                color,
                textSizePx,
                density,
            )
        }
    }

    fun checkRingBitmap(
        context: Context,
        color: Int,
        completed: Boolean,
        sizeDp: Int = 24,
        foreground: Int = Color.WHITE,
    ): Bitmap
    {
        require(sizeDp > 0)
        val density = context.resources.displayMetrics.density
        val key = CheckRingKey(
            color = color,
            completed = completed,
            foreground = foreground,
            sizeDp = sizeDp,
            densityBits = java.lang.Float.floatToIntBits(density),
        )
        return cachedBitmap(key)
        {
            createCheckRingBitmap(color, completed, foreground, sizeDp, density)
        }
    }

    fun weekDashBitmap(
        context: Context,
        dayLabel: String,
        done: Int,
        total: Int,
        selected: Boolean,
        theme: WidgetTheme,
    ): Bitmap
    {
        val density = context.resources.displayMetrics.density
        val key = WeekDashKey(
            dayLabel = dayLabel,
            done = done,
            total = total,
            selected = selected,
            accent = theme.accent,
            text = theme.text,
            mutedText = theme.mutedText,
            densityBits = java.lang.Float.floatToIntBits(density),
        )
        return cachedBitmap(key)
        {
            createWeekDashBitmap(
                dayLabel,
                done,
                total,
                selected,
                theme.accent,
                theme.text,
                theme.mutedText,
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
        foreground: Int,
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
            paint.color = foreground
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

    private fun createTitleBitmap(
        context: Context,
        text: String,
        color: Int,
        textSizePx: Float,
        density: Float,
    ): Bitmap
    {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
        paint.color = color
        paint.textSize = textSizePx
        paint.typeface = try
        {
            ResourcesCompat.getFont(context, R.font.cinzel_semibold) ?: android.graphics.Typeface.SERIF
        }
        catch (_: Resources.NotFoundException)
        {
            android.graphics.Typeface.SERIF
        }
        val padding = 2f * density
        val fontMetrics = paint.fontMetrics
        val width = ceil(paint.measureText(text) + padding * 2f).toInt().coerceAtLeast(1)
        val height = ceil(fontMetrics.bottom - fontMetrics.top + padding * 2f)
            .toInt()
            .coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawText(text, padding, padding - fontMetrics.top, paint)
        return bitmap
    }

    private fun createWeekDashBitmap(
        dayLabel: String,
        done: Int,
        total: Int,
        selected: Boolean,
        accent: Int,
        text: Int,
        mutedText: Int,
        density: Float,
    ): Bitmap
    {
        val width = (42f * density).toInt().coerceAtLeast(1)
        val height = (36f * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.FILL
        paint.typeface = android.graphics.Typeface.create(
            "monospace",
            android.graphics.Typeface.BOLD,
        )
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 9f * density
        paint.color = if (selected) accent else mutedText
        val baseline = 11f * density - (paint.ascent() + paint.descent()) / 2f
        canvas.drawText(dayLabel.uppercase(Locale.ROOT), width / 2f, baseline, paint)
        val barColor = when
        {
            selected -> accent
            total > 0 && done.toFloat() / total >= 0.8f -> ColorUtils.setAlphaComponent(text, 140)
            else -> ColorUtils.setAlphaComponent(mutedText, 31)
        }
        paint.color = barColor
        val bar = RectF(
            (width - 20f * density) / 2f,
            26f * density,
            (width + 20f * density) / 2f,
            29f * density,
        )
        canvas.drawRoundRect(bar, 1.5f * density, 1.5f * density, paint)
        return bitmap
    }

    private fun createBadgeBitmap(
        context: Context,
        tintColor: Int,
        iconRes: Int,
        sizeDp: Int,
        iconDp: Int,
        density: Float,
    ): Bitmap
    {
        val sizePx = (sizeDp * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = density * 1.5f
        paint.color = tintColor
        val center = sizePx / 2f
        canvas.drawCircle(center, center, center - paint.strokeWidth, paint)
        drawTintedDrawable(
            context,
            canvas,
            iconRes,
            tintColor,
            sizePx,
            (iconDp * density).toInt().coerceAtLeast(1),
        )
        return bitmap
    }

    private fun createSymbolBadgeBitmap(
        symbol: RoutineSymbol,
        tintColor: Int,
        sizeDp: Int,
        iconDp: Int,
        density: Float,
    ): Bitmap
    {
        val sizePx = (sizeDp * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = density * 1.5f
        paint.color = tintColor
        val center = sizePx / 2f
        canvas.drawCircle(center, center, center - paint.strokeWidth, paint)

        val iconSizePx = (iconDp * density).toInt().coerceAtLeast(1)
        canvas.save()
        canvas.translate((sizePx - iconSizePx) / 2f, (sizePx - iconSizePx) / 2f)
        canvas.scale(iconSizePx / 24f, iconSizePx / 24f)
        paint.strokeWidth = 1.7f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        for (pathData in symbol.paths)
        {
            val path = PathParser.createPathFromPathData(pathData) ?: continue
            canvas.drawPath(path, paint)
        }
        canvas.restore()
        return bitmap
    }

    private fun createTintedSymbolBitmap(
        symbol: RoutineSymbol,
        tintColor: Int,
        sizeDp: Int,
        density: Float,
    ): Bitmap
    {
        val sizePx = (sizeDp * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.STROKE
        paint.color = tintColor
        paint.strokeWidth = 1.9f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        canvas.save()
        canvas.scale(sizePx / 24f, sizePx / 24f)
        for (pathData in symbol.paths)
        {
            val path = PathParser.createPathFromPathData(pathData) ?: continue
            canvas.drawPath(path, paint)
        }
        canvas.restore()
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
