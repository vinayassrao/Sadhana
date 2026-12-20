package com.vinay.routine.weekly_routine_widget

import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan

internal data class MotivationTextParts(
    val header: String?,
    val text: String,
    val headerLength: Int,
    val quoteStart: Int,
)

object MotivationTextFormatter
{
    internal fun composeParts(slide: MotivationSlide): MotivationTextParts
    {
        val header = slide.header?.takeIf(String::isNotBlank)
        val formattedText = if (header != null)
        {
            "$header\n\n${slide.quote}"
        }
        else
        {
            slide.quote
        }
        val headerLength = header?.length ?: 0
        val quoteStart = if (headerLength > 0) headerLength + 2 else 0
        return MotivationTextParts(
            header = header,
            text = formattedText,
            headerLength = headerLength,
            quoteStart = quoteStart,
        )
    }

    fun format(slide: MotivationSlide, theme: WidgetTheme): CharSequence
    {
        val parts = composeParts(slide)
        val styled = SpannableString(parts.text)
        if (parts.headerLength > 0)
        {
            styled.setSpan(
                ForegroundColorSpan(theme.accent),
                0,
                parts.headerLength,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            styled.setSpan(
                StyleSpan(Typeface.BOLD),
                0,
                parts.headerLength,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            styled.setSpan(
                RelativeSizeSpan(0.85f),
                0,
                parts.headerLength,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            styled.setSpan(
                RelativeSizeSpan(0.35f),
                parts.headerLength + 1,
                parts.headerLength + 2,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        if (parts.quoteStart < styled.length)
        {
            styled.setSpan(
                ForegroundColorSpan(theme.mutedText),
                parts.quoteStart,
                styled.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        return styled
    }
}
