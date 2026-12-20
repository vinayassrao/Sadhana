package com.vinay.routine.weekly_routine_widget

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.ViewGroup
import android.widget.LinearLayout
import kotlin.math.pow
import kotlin.math.roundToInt

object UiThemeKit
{
    private const val CONTRAST_LUMINANCE_THRESHOLD = 0.62
    private const val DARK_TEXT_COLOR = 0xFF111827.toInt()
    private const val LIGHT_TEXT_COLOR = 0xFFFFFFFF.toInt()

    internal fun relativeLuminance(color: Int): Double
    {
        val red = linearizeChannel(((color ushr 16) and 0xFF) / 255.0)
        val green = linearizeChannel(((color ushr 8) and 0xFF) / 255.0)
        val blue = linearizeChannel((color and 0xFF) / 255.0)
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue
    }

    private fun linearizeChannel(channel: Double): Double
    {
        return if (channel < 0.04045)
        {
            channel / 12.92
        }
        else
        {
            ((channel + 0.055) / 1.055).pow(2.4)
        }
    }

    fun contrastColor(background: Int): Int
    {
        return if (relativeLuminance(background) > CONTRAST_LUMINANCE_THRESHOLD)
        {
            DARK_TEXT_COLOR
        }
        else
        {
            LIGHT_TEXT_COLOR
        }
    }

    fun hairline(color: Int, alpha: Int = 74): Int
    {
        return Color.argb(
            alpha,
            Color.red(color),
            Color.green(color),
            Color.blue(color),
        )
    }

    fun roundedBackground(color: Int, radiusDp: Int, density: Float): GradientDrawable
    {
        val background = GradientDrawable()
        background.shape = GradientDrawable.RECTANGLE
        background.cornerRadius = (radiusDp * density).toInt().toFloat()
        background.setColor(color)
        return background
    }

    fun circleBackground(color: Int): GradientDrawable
    {
        val background = GradientDrawable()
        background.shape = GradientDrawable.OVAL
        background.setColor(color)
        return background
    }

    fun circleOutline(color: Int, strokeWidthPx: Int): GradientDrawable
    {
        val background = GradientDrawable()
        background.shape = GradientDrawable.OVAL
        background.setColor(Color.TRANSPARENT)
        background.setStroke(strokeWidthPx, color)
        return background
    }

    fun dp(context: Context, value: Int): Int
    {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    fun dp(context: Context, value: Float): Int
    {
        return (value * context.resources.displayMetrics.density).roundToInt()
    }

    fun matchWrap(context: Context, topDp: Int = 0): LinearLayout.LayoutParams
    {
        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        params.topMargin = dp(context, topDp)
        return params
    }
}
