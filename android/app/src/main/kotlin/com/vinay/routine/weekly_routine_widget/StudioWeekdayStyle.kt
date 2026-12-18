package com.vinay.routine.weekly_routine_widget

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import kotlin.math.roundToInt

internal object StudioWeekdayStyle
{
    fun background(
        context: Context,
        theme: WidgetTheme,
        selected: Boolean,
        pill: Boolean = false,
    ): GradientDrawable
    {
        val background = GradientDrawable()
        background.shape = if (pill)
        {
            GradientDrawable.RECTANGLE
        }
        else
        {
            GradientDrawable.OVAL
        }
        if (pill)
        {
            background.cornerRadius = 18f * context.resources.displayMetrics.density
        }
        background.setColor(if (selected) theme.accent else theme.surface)
        if (!selected)
        {
            val density = context.resources.displayMetrics.density
            background.setStroke(
                density.roundToInt().coerceAtLeast(1),
                hairline(theme.mutedText),
            )
        }
        return background
    }

    private fun hairline(color: Int): Int
    {
        return Color.argb(
            74,
            Color.red(color),
            Color.green(color),
            Color.blue(color),
        )
    }
}
