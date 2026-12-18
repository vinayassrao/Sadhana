package com.vinay.routine.weekly_routine_widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.animation.ValueAnimator
import androidx.core.graphics.ColorUtils
import androidx.core.content.res.ResourcesCompat
import java.util.Locale

class WidgetPreviewView(context: Context) : View(context)
{
    private var theme = WidgetTheme.initial()
    private var photo: Bitmap? = null
    private var motivationSlides: List<MotivationSlide> = emptyList()
    private var motivationSlideIndex = 0
    private var motivationSlideProgress = 1f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val flipHandler = Handler(Looper.getMainLooper())
    private val flipRunnable = object : Runnable
    {
        override fun run()
        {
            if (motivationSlides.size > 1)
            {
                motivationSlideIndex = (motivationSlideIndex + 1) % motivationSlides.size
                motivationSlideProgress = 0f
                val animator = ValueAnimator.ofFloat(0f, 1f)
                animator.duration = 420
                animator.interpolator = DecelerateInterpolator()
                animator.addUpdateListener(
                    {
                        animation ->
                        motivationSlideProgress = animation.animatedValue as Float
                        invalidate()
                    },
                )
                animator.start()
            }
            flipHandler.postDelayed(this, 8000L)
        }
    }

    fun update(
        nextTheme: WidgetTheme,
        nextPhoto: Bitmap?,
        nextMotivationSlides: List<MotivationSlide>,
    )
    {
        theme = nextTheme
        photo = nextPhoto
        motivationSlides = nextMotivationSlides
        motivationSlideIndex = if (motivationSlides.isEmpty())
        {
            0
        }
        else
        {
            motivationSlideIndex.coerceAtMost(motivationSlides.lastIndex)
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas)
    {
        super.onDraw(canvas)
        val density = resources.displayMetrics.density
        val bounds = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val radius = 24f * density
        val clip = Path()
        clip.addRoundRect(bounds, radius, radius, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = theme.background
        canvas.drawRoundRect(bounds, radius, radius, paint)
        photo?.let(
            {
                drawCenterCrop(canvas, it, bounds)
            },
        )

        val left = 14f * density
        val right = width - 14f * density
        drawHeader(canvas, left, right, density)
        val hasMotivation = motivationSlides.isNotEmpty()
        if (hasMotivation)
        {
            drawMotivation(canvas, left, right, 58f * density, density)
        }
        val dividerY = if (hasMotivation) 128f * density else 55f * density
        paint.style = Paint.Style.FILL
        paint.color = alphaColor(theme.mutedText, 28)
        canvas.drawRect(left, dividerY, right, dividerY + density, paint)
        val weekTop = dividerY + 4f * density
        drawWeek(canvas, left, right, weekTop, density)
        val modesTop = weekTop + 37f * density
        drawModes(canvas, left, right, modesTop, density)
        val filtersTop = modesTop + 43f * density
        drawFilters(canvas, left, right, filtersTop, density)
        drawTasks(canvas, left, right, filtersTop + 32f * density, density)

        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = density
        paint.color = alphaColor(theme.mutedText, 82)
        canvas.drawRoundRect(
            RectF(
                density / 2f,
                density / 2f,
                width - density / 2f,
                height - density / 2f,
            ),
            radius,
            radius,
            paint,
        )
        paint.style = Paint.Style.FILL
        canvas.restore()
    }

    override fun onDetachedFromWindow()
    {
        flipHandler.removeCallbacks(flipRunnable)
        photo = null
        super.onDetachedFromWindow()
    }

    override fun onAttachedToWindow()
    {
        super.onAttachedToWindow()
        flipHandler.removeCallbacks(flipRunnable)
        flipHandler.postDelayed(flipRunnable, 8000L)
    }

    private fun drawHeader(canvas: Canvas, left: Float, right: Float, density: Float)
    {
        drawText(
            canvas,
            "FRI · 18 DEC · 3D",
            left + 3f * density,
            19f * density,
            9f * density,
            theme.mutedText,
            true,
            mono = true,
        )
        drawText(
            canvas,
            "Sadhana",
            left + 3f * density,
            43f * density,
            19f * density,
            theme.text,
            true,
            typeface = wordmarkTypeface(),
        )
        drawText(
            canvas,
            "44%",
            right - 3f * density,
            29f * density,
            21f * density,
            theme.accent,
            true,
            Paint.Align.RIGHT,
            true,
        )
        drawText(
            canvas,
            "4 OF 9",
            right - 3f * density,
            43f * density,
            9f * density,
            theme.mutedText,
            false,
            Paint.Align.RIGHT,
            true,
        )
    }

    private fun drawMotivation(
        canvas: Canvas,
        left: Float,
        right: Float,
        top: Float,
        density: Float,
    )
    {
        val slide = motivationSlides.getOrNull(motivationSlideIndex) ?: return
        val text = SpannableString(slide.formattedText)
        val headerLength = slide.header?.length ?: 0
        if (headerLength > 0)
        {
            text.setSpan(
                ForegroundColorSpan(theme.accent),
                0,
                headerLength,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            text.setSpan(
                StyleSpan(Typeface.BOLD),
                0,
                headerLength,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        if (headerLength < text.length)
        {
            text.setSpan(
                ForegroundColorSpan(theme.mutedText),
                headerLength,
                text.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        val textPaint = TextPaint(paint)
        textPaint.color = theme.mutedText
        textPaint.textSize = 10f * density
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val layout = StaticLayout.Builder.obtain(
            text,
            0,
            text.length,
            textPaint,
            (right - left - 8f * density).toInt().coerceAtLeast(1),
        )
            .setEllipsize(TextUtils.TruncateAt.END)
            .setMaxLines(5)
            .setIncludePad(false)
            .setLineSpacing(1f * density, 1f)
            .build()
        canvas.save()
        canvas.clipRect(left, top, right, top + 62f * density)
        canvas.translate(left + 4f * density + 8f * density * (1f - motivationSlideProgress), top)
        textPaint.alpha = (166 + 89 * motivationSlideProgress).toInt().coerceIn(0, 255)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawWeek(
        canvas: Canvas,
        left: Float,
        right: Float,
        top: Float,
        density: Float,
    )
    {
        val labels = arrayOf("S", "M", "T", "W", "T", "F", "S")
        val progress = intArrayOf(8, 6, 9, 3, 2, 4, 1)
        val totals = intArrayOf(9, 9, 9, 9, 9, 9, 9)
        val step = (right - left) / labels.size
        for (index in labels.indices)
        {
            val bitmap = WidgetIconRenderer.weekDashBitmap(
                context,
                labels[index],
                progress[index],
                totals[index],
                index == 5,
                theme,
            )
            val centerX = left + step * (index + 0.5f)
            val bitmapWidth = 42f * density
            val bitmapHeight = 36f * density
            canvas.drawBitmap(
                bitmap,
                null,
                RectF(
                    centerX - bitmapWidth / 2f,
                    top,
                    centerX + bitmapWidth / 2f,
                    59f * density + bitmapHeight,
                ),
                paint,
            )
        }
    }

    private fun drawModes(canvas: Canvas, left: Float, right: Float, top: Float, density: Float)
    {
        val modes = arrayOf(
            ModePreview("FAST", R.drawable.ic_vec_tulsi, false),
            ModePreview("SANKASHTI", R.drawable.ic_vec_temple, true),
            ModePreview("CONTEST", R.drawable.ic_vec_trophy, false),
        )
        val gap = 8f * density
        val pillWidth = ((right - left) - gap * 2f) / modes.size
        for (index in modes.indices)
        {
            val mode = modes[index]
            val start = left + index * (pillWidth + gap)
            val bounds = RectF(start, top, start + pillWidth, top + 32f * density)
            paint.style = if (mode.enabled) Paint.Style.FILL else Paint.Style.STROKE
            paint.strokeWidth = density
            paint.color = if (mode.enabled) theme.accent else alphaColor(theme.mutedText, 105)
            canvas.drawRoundRect(bounds, 99f * density, 99f * density, paint)
            val foreground = if (mode.enabled) contrastColor(theme.accent) else theme.mutedText
            val icon = WidgetIconRenderer.tintedIconBitmap(
                context,
                mode.iconRes,
                if (mode.enabled) foreground else theme.accent,
                14,
            )
            val iconSize = 14f * density
            val iconLeft = start + 7f * density
            val iconTop = top + 9f * density
            canvas.drawBitmap(
                icon,
                null,
                RectF(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize),
                paint,
            )
            drawText(
                canvas,
                mode.label,
                iconLeft + iconSize + 4f * density,
                top + 21f * density,
                8f * density,
                foreground,
                mode.enabled,
                mono = true,
            )
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawFilters(canvas: Canvas, left: Float, right: Float, top: Float, density: Float)
    {
        drawText(canvas, "REMAINING", left + 2f * density, top + 17f * density, 9f * density,
            theme.accent, true, mono = true)
        drawText(canvas, "ALL", left + 91f * density, top + 17f * density, 9f * density,
            theme.mutedText, false, mono = true)
        val size = 18f * density
        val addLeft = right - size
        val paletteLeft = addLeft - 15f * density - size
        drawActionIcon(canvas, paletteLeft, top + 1f * density, size, R.drawable.ic_vec_palette)
        drawActionIcon(canvas, addLeft, top + 1f * density, size, R.drawable.ic_add)
    }

    private fun drawActionIcon(canvas: Canvas, left: Float, top: Float, size: Float, iconRes: Int)
    {
        val icon = WidgetIconRenderer.tintedIconBitmap(context, iconRes, theme.text, 16)
        val iconSize = 16f * resources.displayMetrics.density
        val inset = (size - iconSize) / 2f
        canvas.drawBitmap(
            icon,
            null,
            RectF(left + inset, top + inset, left + inset + iconSize, top + inset + iconSize),
            paint,
        )
    }

    private fun drawTasks(canvas: Canvas, left: Float, right: Float, top: Float, density: Float)
    {
        val tasks = arrayOf(
            TaskPreview(
                "Morning Sandhyavandhane",
                "MORNING · SACRED",
                R.drawable.ic_vec_lotus,
                true,
                false,
            ),
            TaskPreview(
                "Evening Sandhyavandhane",
                "EVENING · SACRED",
                R.drawable.ic_vec_lotus,
                false,
                true,
            ),
            TaskPreview(
                "Morning Slokas",
                "MORNING · 2 OF 3",
                R.drawable.ic_vec_diya,
                false,
                false,
            ),
        )
        val rowHeight = 58f * density
        val rowGap = 7f * density
        val badgeSize = 32f * density
        val checkRadius = 11f * density
        for (index in tasks.indices)
        {
            val task = tasks[index]
            val rowTop = top + index * (rowHeight + rowGap)
            val bounds = RectF(left, rowTop, right, rowTop + rowHeight)
            val wash = if (task.completed)
            {
                ColorUtils.blendARGB(
                    theme.surface,
                    theme.accent,
                    if (theme.palette.isDark) 0.18f else 0.13f,
                )
            }
            else
            {
                theme.surface
            }
            paint.style = Paint.Style.FILL
            paint.color = if (theme.usesGalleryPhoto)
            {
                alphaColor(wash, if (task.completed) 240 else 218)
            }
            else
            {
                wash
            }
            canvas.drawRoundRect(bounds, 12f * density, 12f * density, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = density
            paint.color = alphaColor(
                if (task.completed) theme.accent else theme.mutedText,
                if (task.completed) 112 else 58,
            )
            canvas.drawRoundRect(bounds, 12f * density, 12f * density, paint)
            paint.style = Paint.Style.FILL

            val badge = WidgetIconRenderer.badgeBitmap(
                context,
                task.iconRes,
                theme,
                task.completed,
            )
            val badgeLeft = left + 10f * density
            val badgeTop = rowTop + (rowHeight - badgeSize) / 2f
            canvas.drawBitmap(
                badge,
                null,
                RectF(badgeLeft, badgeTop, badgeLeft + badgeSize, badgeTop + badgeSize),
                paint,
            )
            drawText(
                canvas,
                task.label,
                badgeLeft + badgeSize + 12f * density,
                rowTop + 26f * density,
                12f * density,
                theme.text,
                true,
            )
            drawText(
                canvas,
                task.subtitle,
                badgeLeft + badgeSize + 12f * density,
                rowTop + 42f * density,
                8f * density,
                theme.mutedText,
                false,
                mono = true,
            )
            if (task.reminder)
            {
                drawReminder(canvas, right - 46f * density, rowTop, density)
            }
            drawCheck(
                canvas,
                right - 17f * density,
                bounds.centerY(),
                checkRadius,
                task.completed,
                density,
            )
        }
    }

    private fun drawReminder(canvas: Canvas, left: Float, rowTop: Float, density: Float)
    {
        val color = alphaColor(theme.accent, 38)
        paint.style = Paint.Style.FILL
        paint.color = color
        val pill = RectF(left, rowTop + 19f * density, left + 38f * density, rowTop + 38f * density)
        canvas.drawRoundRect(pill, 99f * density, 99f * density, paint)
        drawText(
            canvas,
            "8:00",
            pill.centerX(),
            pill.centerY() + 3f * density,
            8f * density,
            theme.accent,
            true,
            Paint.Align.CENTER,
            true,
        )
    }

    private fun drawCheck(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        completed: Boolean,
        density: Float,
    )
    {
        paint.style = if (completed) Paint.Style.FILL else Paint.Style.STROKE
        paint.strokeWidth = 1.6f * density
        paint.color = theme.accent
        canvas.drawCircle(centerX, centerY, radius, paint)
        if (completed)
        {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f * density
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
            paint.color = contrastColor(theme.accent)
            val check = Path()
            check.moveTo(centerX - radius * 0.42f, centerY)
            check.lineTo(centerX - radius * 0.1f, centerY + radius * 0.32f)
            check.lineTo(centerX + radius * 0.45f, centerY - radius * 0.34f)
            canvas.drawPath(check, paint)
            paint.strokeCap = Paint.Cap.BUTT
            paint.strokeJoin = Paint.Join.MITER
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawCenterCrop(canvas: Canvas, bitmap: Bitmap, bounds: RectF)
    {
        val scale = maxOf(bounds.width() / bitmap.width, bounds.height() / bitmap.height)
        val drawWidth = bitmap.width * scale
        val drawHeight = bitmap.height * scale
        val destination = RectF(
            bounds.centerX() - drawWidth / 2f,
            bounds.centerY() - drawHeight / 2f,
            bounds.centerX() + drawWidth / 2f,
            bounds.centerY() + drawHeight / 2f,
        )
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        canvas.drawBitmap(bitmap, null, destination, paint)
    }

    private fun drawText(
        canvas: Canvas,
        text: String,
        x: Float,
        baseline: Float,
        size: Float,
        color: Int,
        bold: Boolean,
        align: Paint.Align = Paint.Align.LEFT,
        mono: Boolean = false,
        typeface: Typeface? = null,
    )
    {
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = color
        paint.textSize = size
        val style = if (bold) Typeface.BOLD else Typeface.NORMAL
        paint.typeface = if (mono)
        {
            Typeface.create("monospace", style)
        }
        else
        {
            typeface ?: Typeface.create(Typeface.DEFAULT, style)
        }
        paint.textAlign = align
        val displayText = if (mono) text.uppercase(Locale.US) else text
        canvas.drawText(displayText, x, baseline, paint)
        paint.textAlign = Paint.Align.LEFT
    }

    private fun alphaColor(color: Int, alpha: Int): Int
    {
        return ColorUtils.setAlphaComponent(color, alpha.coerceIn(0, 255))
    }

    private fun contrastColor(background: Int): Int
    {
        return if (ColorUtils.calculateLuminance(background) > 0.62)
        {
            Color.rgb(17, 24, 39)
        }
        else
        {
            Color.WHITE
        }
    }

    private fun wordmarkTypeface(): Typeface
    {
        return try
        {
            ResourcesCompat.getFont(context, R.font.cinzel_semibold)
                ?: Typeface.create("serif", Typeface.NORMAL)
        }
        catch (_: android.content.res.Resources.NotFoundException)
        {
            Typeface.create("serif", Typeface.NORMAL)
        }
    }

    private data class ModePreview(
        val label: String,
        val iconRes: Int,
        val enabled: Boolean,
    )

    private data class TaskPreview(
        val label: String,
        val subtitle: String,
        val iconRes: Int,
        val completed: Boolean,
        val reminder: Boolean,
    )
}
