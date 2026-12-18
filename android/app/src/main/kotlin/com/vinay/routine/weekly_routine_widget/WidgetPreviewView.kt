package com.vinay.routine.weekly_routine_widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View

class WidgetPreviewView(context: Context) : View(context)
{
    private var theme = WidgetTheme.initial()
    private var photo: Bitmap? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun update(nextTheme: WidgetTheme, nextPhoto: Bitmap?)
    {
        photo?.recycle()
        theme = nextTheme
        photo = nextPhoto
        invalidate()
    }

    override fun onDraw(canvas: Canvas)
    {
        super.onDraw(canvas)
        val density = resources.displayMetrics.density
        val bounds = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val cornerRadius = 24f * density
        val clip = Path()
        clip.addRoundRect(bounds, cornerRadius, cornerRadius, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = theme.background
        canvas.drawRoundRect(bounds, cornerRadius, cornerRadius, paint)
        photo?.let(
            {
                drawCenterCrop(canvas, it, bounds)
            },
        )

        val left = 14f * density
        val right = width - 14f * density
        drawHeader(canvas, left, right, density)
        drawProgressBar(canvas, left, right, 54f * density, density)
        drawWeek(canvas, left, right, 64f * density, density)
        drawModes(canvas, left, right, 108f * density, density)
        drawFilters(canvas, left, right, 143f * density, density)
        drawTasks(canvas, left, right, 178f * density, density)

        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = density
        paint.color = alphaColor(theme.mutedText, 82)
        val border = RectF(
            density / 2f,
            density / 2f,
            width - density / 2f,
            height - density / 2f,
        )
        canvas.drawRoundRect(border, cornerRadius, cornerRadius, paint)
        paint.style = Paint.Style.FILL
        canvas.restore()
    }

    override fun onDetachedFromWindow()
    {
        photo?.recycle()
        photo = null
        super.onDetachedFromWindow()
    }

    private fun drawHeader(canvas: Canvas, left: Float, right: Float, density: Float)
    {
        val top = 12f * density
        val height = 35f * density
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = alphaColor(theme.surface, if (photo == null) 255 else 224)
        canvas.drawRoundRect(
            RectF(left, top, right, top + height),
            12f * density,
            12f * density,
            paint,
        )
        drawText(
            canvas,
            "Today",
            left + 11f * density,
            top + 23f * density,
            14f * density,
            theme.text,
            true,
        )
        val pillWidth = 63f * density
        val pill = RectF(
            right - pillWidth - 7f * density,
            top + 6f * density,
            right - 7f * density,
            top + 29f * density,
        )
        paint.color = alphaColor(theme.background, 120)
        canvas.drawRoundRect(pill, 12f * density, 12f * density, paint)
        drawText(
            canvas,
            "6 / 14",
            pill.centerX(),
            top + 21.5f * density,
            10f * density,
            theme.accent,
            true,
            Paint.Align.CENTER,
        )
    }

    private fun drawProgressBar(
        canvas: Canvas,
        left: Float,
        right: Float,
        top: Float,
        density: Float,
    )
    {
        val bounds = RectF(left + 2f * density, top, right - 2f * density, top + 3f * density)
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = alphaColor(theme.mutedText, 55)
        canvas.drawRoundRect(bounds, 2f * density, 2f * density, paint)
        val progress = RectF(bounds.left, bounds.top, bounds.left + bounds.width() * 0.43f, bounds.bottom)
        paint.shader = LinearGradient(
            progress.left,
            progress.top,
            progress.right,
            progress.bottom,
            theme.accent,
            theme.secondaryAccent,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(progress, 2f * density, 2f * density, paint)
        paint.shader = null
    }

    private fun drawWeek(canvas: Canvas, left: Float, right: Float, top: Float, density: Float)
    {
        val labels = arrayOf("S", "M", "T", "W", "T", "F", "S")
        val progress = floatArrayOf(0.82f, 0.64f, 1f, 0.34f, 0.18f, 0.42f, 0.08f)
        val step = (right - left) / labels.size
        val diameter = 25f * density
        val stroke = 2f * density
        for (index in labels.indices)
        {
            val centerX = left + step * (index + 0.5f)
            val centerY = top + 14f * density
            val ring = RectF(
                centerX - diameter / 2f,
                centerY - diameter / 2f,
                centerX + diameter / 2f,
                centerY + diameter / 2f,
            )
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = stroke
            paint.color = alphaColor(theme.mutedText, 92)
            canvas.drawArc(ring, 0f, 360f, false, paint)
            paint.color = theme.accent
            paint.strokeCap = Paint.Cap.ROUND
            canvas.drawArc(ring, -90f, 360f * progress[index], false, paint)
            paint.style = Paint.Style.FILL
            paint.strokeCap = Paint.Cap.BUTT
            drawText(
                canvas,
                labels[index],
                centerX,
                centerY + 3f * density,
                9f * density,
                theme.text,
                true,
                Paint.Align.CENTER,
            )
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawModes(canvas: Canvas, left: Float, right: Float, top: Float, density: Float)
    {
        val modes = arrayOf(
            ModePreview("Fasting", R.drawable.ic_vec_moon, theme.mutedText),
            ModePreview("Sankashti", R.drawable.ic_vec_temple, theme.accent),
            ModePreview("Contest", R.drawable.ic_vec_trophy, theme.mutedText),
        )
        val gap = 5f * density
        val pillWidth = ((right - left) - gap * 2f) / modes.size
        for (index in modes.indices)
        {
            val mode = modes[index]
            val start = left + index * (pillWidth + gap)
            val pill = RectF(start, top, start + pillWidth, top + 28f * density)
            paint.color = alphaColor(theme.surface, if (photo == null) 255 else 224)
            canvas.drawRoundRect(pill, 9f * density, 9f * density, paint)
            val icon = WidgetIconRenderer.tintedIconBitmap(
                context,
                mode.iconRes,
                mode.color,
                14,
            )
            val iconSize = 14f * density
            val iconLeft = start + 7f * density
            val iconTop = top + 7f * density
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
                top + 18.5f * density,
                8.2f * density,
                if (mode.color == theme.accent) theme.text else theme.mutedText,
                true,
            )
        }
    }

    private fun drawFilters(canvas: Canvas, left: Float, right: Float, top: Float, density: Float)
    {
        drawChip(
            canvas,
            RectF(left, top, left + 77f * density, top + 25f * density),
            "Remaining",
            theme.accent,
            theme.background,
            density,
        )
        drawChip(
            canvas,
            RectF(left + 82f * density, top, left + 126f * density, top + 25f * density),
            "All",
            alphaColor(theme.surface, if (photo == null) 255 else 224),
            theme.mutedText,
            density,
        )
        val buttonSize = 25f * density
        val gap = 5f * density
        val addLeft = right - buttonSize
        val paletteLeft = addLeft - gap - buttonSize
        drawActionIcon(
            canvas,
            paletteLeft,
            top,
            buttonSize,
            R.drawable.ic_vec_palette,
            theme.accent,
            density,
        )
        drawActionIcon(
            canvas,
            addLeft,
            top,
            buttonSize,
            R.drawable.ic_add,
            theme.accent,
            density,
        )
    }

    private fun drawChip(
        canvas: Canvas,
        bounds: RectF,
        label: String,
        background: Int,
        textColor: Int,
        density: Float,
    )
    {
        paint.style = Paint.Style.FILL
        paint.color = background
        canvas.drawRoundRect(bounds, 9f * density, 9f * density, paint)
        drawText(
            canvas,
            label,
            bounds.centerX(),
            bounds.centerY() + 3.5f * density,
            9f * density,
            textColor,
            true,
            Paint.Align.CENTER,
        )
    }

    private fun drawActionIcon(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        iconRes: Int,
        color: Int,
        density: Float,
    )
    {
        paint.style = Paint.Style.FILL
        paint.color = alphaColor(theme.surface, if (photo == null) 255 else 224)
        canvas.drawRoundRect(
            RectF(left, top, left + size, top + size),
            8f * density,
            8f * density,
            paint,
        )
        val icon = WidgetIconRenderer.tintedIconBitmap(context, iconRes, color, 16)
        val iconSize = 16f * density
        val inset = (size - iconSize) / 2f
        canvas.drawBitmap(
            icon,
            null,
            RectF(
                left + inset,
                top + inset,
                left + inset + iconSize,
                top + inset + iconSize,
            ),
            paint,
        )
    }

    private fun drawTasks(canvas: Canvas, left: Float, right: Float, top: Float, density: Float)
    {
        val tasks = arrayOf(
            TaskPreview(
                "Sandhyavandhane",
                R.drawable.ic_vec_lotus,
                Color.rgb(235, 134, 125),
                true,
            ),
            TaskPreview(
                "Morning Slokas",
                R.drawable.ic_vec_diya,
                Color.rgb(229, 154, 60),
                true,
            ),
            TaskPreview(
                "10km Jog",
                R.drawable.ic_vec_runner,
                Color.rgb(125, 181, 98),
                false,
            ),
            TaskPreview(
                "Coding Platforms",
                R.drawable.ic_vec_terminal,
                Color.rgb(94, 132, 171),
                false,
            ),
        )
        val rowHeight = 39f * density
        val rowGap = 3f * density
        val badgeSize = 32f * density
        val checkSize = 21f * density
        for (index in tasks.indices)
        {
            val task = tasks[index]
            val rowTop = top + index * (rowHeight + rowGap)
            val row = RectF(left, rowTop, right, rowTop + rowHeight)
            paint.style = Paint.Style.FILL
            paint.color = alphaColor(theme.surface, if (photo == null) 255 else 226)
            canvas.drawRoundRect(row, 9f * density, 9f * density, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = density
            paint.color = alphaColor(theme.mutedText, 54)
            canvas.drawRoundRect(row, 9f * density, 9f * density, paint)
            paint.style = Paint.Style.FILL

            val badge = WidgetIconRenderer.badgeBitmap(
                context,
                task.badgeColor,
                task.iconRes,
            )
            val badgeLeft = left + 5f * density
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
                badgeLeft + badgeSize + 7f * density,
                rowTop + 24f * density,
                10.5f * density,
                theme.text,
                false,
            )
            drawCheckRing(
                canvas,
                right - checkSize / 2f - 8f * density,
                row.centerY(),
                checkSize / 2f,
                task.badgeColor,
                task.completed,
                density,
            )
        }
    }

    private fun drawCheckRing(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        color: Int,
        completed: Boolean,
        density: Float,
    )
    {
        paint.style = if (completed) Paint.Style.FILL else Paint.Style.STROKE
        paint.strokeWidth = 1.8f * density
        paint.color = color
        canvas.drawCircle(centerX, centerY, radius - density, paint)
        if (completed)
        {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f * density
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
            paint.color = Color.WHITE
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
        val scale = maxOf(
            bounds.width() / bitmap.width,
            bounds.height() / bitmap.height,
        )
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
    )
    {
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = color
        paint.textSize = size
        paint.typeface = Typeface.create(
            Typeface.DEFAULT,
            if (bold) Typeface.BOLD else Typeface.NORMAL,
        )
        paint.textAlign = align
        canvas.drawText(text, x, baseline, paint)
        paint.textAlign = Paint.Align.LEFT
    }

    private fun alphaColor(color: Int, alpha: Int): Int
    {
        return Color.argb(
            alpha.coerceIn(0, 255),
            Color.red(color),
            Color.green(color),
            Color.blue(color),
        )
    }

    private data class ModePreview(
        val label: String,
        val iconRes: Int,
        val color: Int,
    )

    private data class TaskPreview(
        val label: String,
        val iconRes: Int,
        val badgeColor: Int,
        val completed: Boolean,
    )
}
