package com.vinay.routine.weekly_routine_widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

class WidgetPreviewView(context: Context) : View(context)
{
    private var theme = WidgetTheme.initial()
    private var photo: Bitmap? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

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
        paint.color = theme.background
        canvas.drawRoundRect(bounds, 20f * density, 20f * density, paint)
        val bitmap = photo
        if (bitmap != null)
        {
            canvas.save()
            val clip = Path()
            clip.addRoundRect(
                bounds,
                20f * density,
                20f * density,
                Path.Direction.CW,
            )
            canvas.clipPath(clip)
            paint.color = Color.WHITE
            canvas.drawBitmap(bitmap, null, bounds, paint)
            canvas.restore()
        }

        val left = 16f * density
        val right = width - 16f * density
        paint.color = translucent(theme.surface, if (bitmap == null) 255 else 205)
        canvas.drawRoundRect(
            RectF(left, 12f * density, right, 45f * density),
            12f * density,
            12f * density,
            paint,
        )
        paint.color = theme.text
        paint.textSize = 14f * density
        paint.typeface = android.graphics.Typeface.create(
            android.graphics.Typeface.DEFAULT,
            android.graphics.Typeface.BOLD,
        )
        canvas.drawText("Today", left + 10f * density, 33f * density, paint)
        paint.color = theme.accent
        paint.textSize = 11f * density
        canvas.drawText("6 / 14", right - 52f * density, 33f * density, paint)

        drawWeek(canvas, left, right, 68f * density, density)
        drawModes(canvas, left, right, 105f * density, density)
        drawTasks(canvas, left, right, 145f * density, density)
    }

    private fun drawWeek(canvas: Canvas, left: Float, right: Float, top: Float, density: Float)
    {
        val labels = arrayOf("S", "M", "T", "W", "T", "F", "S")
        val step = (right - left) / labels.size
        for (index in labels.indices)
        {
            val centerX = left + step * (index + 0.5f)
            val centerY = top + 13f * density
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f * density
            paint.color = translucent(theme.mutedText, 85)
            canvas.drawCircle(centerX, centerY, 11f * density, paint)
            paint.color = theme.accent
            canvas.drawArc(
                RectF(
                    centerX - 11f * density,
                    centerY - 11f * density,
                    centerX + 11f * density,
                    centerY + 11f * density,
                ),
                -90f,
                if (index < 3) 245f else 0f,
                false,
                paint,
            )
            paint.style = Paint.Style.FILL
            paint.color = theme.text
            paint.textSize = 8f * density
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(labels[index], centerX, centerY + 3f * density, paint)
        }
        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawModes(canvas: Canvas, left: Float, right: Float, top: Float, density: Float)
    {
        val names = arrayOf("☾ Fasting", "♧ Sankashti", "♜ Contest")
        val gap = 5f * density
        val widthPerPill = ((right - left) - gap * 2f) / 3f
        for (index in names.indices)
        {
            val start = left + index * (widthPerPill + gap)
            paint.color = translucent(theme.surface, if (index == 1) 230 else 205)
            canvas.drawRoundRect(
                RectF(start, top, start + widthPerPill, top + 24f * density),
                8f * density,
                8f * density,
                paint,
            )
            paint.color = if (index == 1) theme.accent else theme.mutedText
            paint.textSize = 8f * density
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(
                names[index],
                start + widthPerPill / 2f,
                top + 16f * density,
                paint,
            )
        }
        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawTasks(canvas: Canvas, left: Float, right: Float, top: Float, density: Float)
    {
        val labels = arrayOf(
            "Sandhyavandhane",
            "Morning Slokas",
            "10km Jog",
            "Coding Platforms",
        )
        val colors = intArrayOf(
            Color.rgb(235, 134, 125),
            Color.rgb(229, 154, 60),
            Color.rgb(125, 181, 98),
            Color.rgb(94, 132, 171),
        )
        for (index in labels.indices)
        {
            val rowTop = top + index * 34f * density
            paint.color = translucent(theme.surface, if (photo == null) 255 else 210)
            canvas.drawRoundRect(
                RectF(left, rowTop, right, rowTop + 29f * density),
                8f * density,
                8f * density,
                paint,
            )
            paint.color = colors[index]
            canvas.drawCircle(left + 17f * density, rowTop + 14.5f * density, 11f * density, paint)
            paint.color = Color.WHITE
            paint.textSize = 9f * density
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(
                "✓",
                right - 13f * density,
                rowTop + 18f * density,
                paint,
            )
            paint.color = theme.text
            paint.textAlign = Paint.Align.LEFT
            paint.textSize = 10f * density
            canvas.drawText(
                labels[index],
                left + 34f * density,
                rowTop + 18f * density,
                paint,
            )
        }
    }

    private fun translucent(color: Int, alpha: Int): Int
    {
        return Color.argb(
            alpha.coerceIn(0, 255),
            Color.red(color),
            Color.green(color),
            Color.blue(color),
        )
    }
}
