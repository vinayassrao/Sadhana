package com.vinay.routine.weekly_routine_widget

import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object ThemedTimePickerDialog
{
    private enum class DialMode
    {
        HOUR,
        MINUTE,
    }

    fun show(
        context: Context,
        theme: WidgetTheme,
        initialHour24: Int,
        initialMinute: Int,
        onTimeSelected: (hour24: Int, minute: Int) -> Unit,
        onDismiss: () -> Unit,
    ): Dialog
    {
        val density = context.resources.displayMetrics.density
        var isPm = initialHour24 >= 12
        var selectedHour12 = when (val h = initialHour24 % 12)
        {
            0 -> 12
            else -> h
        }
        var selectedMinute = initialMinute.coerceIn(0, 59)
        var mode = DialMode.HOUR

        val card = LinearLayout(context)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(
            UiThemeKit.dp(context, 20),
            UiThemeKit.dp(context, 18),
            UiThemeKit.dp(context, 20),
            UiThemeKit.dp(context, 16),
        )
        card.background = UiThemeKit.roundedBackground(theme.background, 24, density)

        val headerRow = LinearLayout(context)
        headerRow.orientation = LinearLayout.HORIZONTAL
        headerRow.gravity = Gravity.CENTER

        val hourView = digitTile(context, theme)
        val colonView = TextView(context)
        colonView.text = ":"
        colonView.textSize = 32f
        colonView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
        colonView.setTextColor(theme.mutedText)
        colonView.gravity = Gravity.CENTER
        colonView.setPadding(UiThemeKit.dp(context, 6), 0, UiThemeKit.dp(context, 6), 0)

        val minuteView = digitTile(context, theme)

        val periodColumn = LinearLayout(context)
        periodColumn.orientation = LinearLayout.VERTICAL
        val periodParams = LinearLayout.LayoutParams(
            UiThemeKit.dp(context, 52),
            UiThemeKit.dp(context, 64),
        )
        periodParams.marginStart = UiThemeKit.dp(context, 12)

        val amButton = periodPill(context, "AM")
        val pmButton = periodPill(context, "PM")
        periodColumn.addView(amButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        val pmParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        pmParams.topMargin = UiThemeKit.dp(context, 4)
        periodColumn.addView(pmButton, pmParams)

        headerRow.addView(
            hourView,
            LinearLayout.LayoutParams(UiThemeKit.dp(context, 78), UiThemeKit.dp(context, 64)),
        )
        headerRow.addView(
            colonView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, UiThemeKit.dp(context, 64)),
        )
        headerRow.addView(
            minuteView,
            LinearLayout.LayoutParams(UiThemeKit.dp(context, 78), UiThemeKit.dp(context, 64)),
        )
        headerRow.addView(periodColumn, periodParams)
        card.addView(headerRow, UiThemeKit.matchWrap(context))

        val dial = ClockDialView(context, theme)
        val dialSize = UiThemeKit.dp(context, 236)
        val dialParams = LinearLayout.LayoutParams(dialSize, dialSize)
        dialParams.gravity = Gravity.CENTER_HORIZONTAL
        dialParams.topMargin = UiThemeKit.dp(context, 18)
        card.addView(dial, dialParams)

        fun renderState()
        {
            hourView.text = String.format(Locale.ROOT, "%02d", selectedHour12)
            minuteView.text = String.format(Locale.ROOT, "%02d", selectedMinute)
            val hourActive = mode == DialMode.HOUR
            hourView.setTextColor(if (hourActive) theme.accent else theme.text)
            hourView.background = UiThemeKit.roundedBackground(theme.surface, 14, density)
            minuteView.setTextColor(if (!hourActive) theme.accent else theme.text)
            minuteView.background = UiThemeKit.roundedBackground(theme.surface, 14, density)

            val contrast = UiThemeKit.contrastColor(theme.accent)
            amButton.background = UiThemeKit.roundedBackground(
                if (!isPm) theme.accent else theme.surface,
                10,
                density,
            )
            amButton.setTextColor(if (!isPm) contrast else theme.mutedText)
            pmButton.background = UiThemeKit.roundedBackground(
                if (isPm) theme.accent else theme.surface,
                10,
                density,
            )
            pmButton.setTextColor(if (isPm) contrast else theme.mutedText)

            dial.setState(
                hourMode = mode == DialMode.HOUR,
                value = if (mode == DialMode.HOUR) selectedHour12 else selectedMinute,
            )
        }

        hourView.setOnClickListener(
            {
                mode = DialMode.HOUR
                renderState()
            },
        )
        minuteView.setOnClickListener(
            {
                mode = DialMode.MINUTE
                renderState()
            },
        )
        amButton.setOnClickListener(
            {
                isPm = false
                renderState()
            },
        )
        pmButton.setOnClickListener(
            {
                isPm = true
                renderState()
            },
        )
        dial.onValueChanged =
        {
            value, finished ->
            if (mode == DialMode.HOUR)
            {
                selectedHour12 = value
                if (finished)
                {
                    mode = DialMode.MINUTE
                }
            }
            else
            {
                selectedMinute = value
            }
            renderState()
        }

        val dialog = AlertDialog.Builder(context)
            .setView(card)
            .create()

        val footer = LinearLayout(context)
        footer.orientation = LinearLayout.HORIZONTAL
        footer.gravity = Gravity.END

        val cancelButton = footerPill(
            context = context,
            label = "Cancel",
            bgColor = theme.surface,
            textColor = theme.mutedText,
            strokeColor = UiThemeKit.hairline(theme.mutedText),
        )
        cancelButton.setOnClickListener(
            {
                dialog.dismiss()
            },
        )
        footer.addView(
            cancelButton,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, UiThemeKit.dp(context, 40)),
        )

        val okButton = footerPill(
            context = context,
            label = "OK",
            bgColor = theme.accent,
            textColor = UiThemeKit.contrastColor(theme.accent),
            strokeColor = null,
        )
        okButton.setOnClickListener(
            {
                val hour24 = when
                {
                    !isPm && selectedHour12 == 12 -> 0
                    isPm && selectedHour12 < 12 -> selectedHour12 + 12
                    else -> selectedHour12
                }
                onTimeSelected(hour24, selectedMinute)
                dialog.dismiss()
            },
        )
        val okParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            UiThemeKit.dp(context, 40),
        )
        okParams.marginStart = UiThemeKit.dp(context, 10)
        footer.addView(okButton, okParams)
        card.addView(footer, UiThemeKit.matchWrap(context, topDp = 18))

        dialog.setOnDismissListener(
            {
                onDismiss()
            },
        )
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        renderState()
        dialog.show()
        return dialog
    }

    private fun digitTile(context: Context, theme: WidgetTheme): TextView
    {
        val view = TextView(context)
        view.gravity = Gravity.CENTER
        view.textSize = 34f
        view.setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
        view.setTextColor(theme.text)
        view.isClickable = true
        view.isFocusable = true
        return view
    }

    private fun periodPill(context: Context, label: String): TextView
    {
        val view = TextView(context)
        view.text = label
        view.gravity = Gravity.CENTER
        view.textSize = 11f
        view.setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
        view.isClickable = true
        view.isFocusable = true
        return view
    }

    private fun footerPill(
        context: Context,
        label: String,
        bgColor: Int,
        textColor: Int,
        strokeColor: Int?,
    ): TextView
    {
        val view = TextView(context)
        view.text = label
        view.gravity = Gravity.CENTER
        view.textSize = 13f
        view.setTypeface(view.typeface, Typeface.BOLD)
        view.setTextColor(textColor)
        view.setPadding(
            UiThemeKit.dp(context, 18),
            0,
            UiThemeKit.dp(context, 18),
            0,
        )
        val background = UiThemeKit.roundedBackground(
            bgColor,
            14,
            context.resources.displayMetrics.density,
        )
        if (strokeColor != null)
        {
            background.setStroke(UiThemeKit.dp(context, 1), strokeColor)
        }
        view.background = background
        view.isClickable = true
        view.isFocusable = true
        return view
    }

    private class ClockDialView(
        context: Context,
        private val theme: WidgetTheme,
    ) : View(context)
    {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var hourMode = true
        private var currentValue = 12
        var onValueChanged: ((Int, Boolean) -> Unit)? = null

        init
        {
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        fun setState(hourMode: Boolean, value: Int)
        {
            this.hourMode = hourMode
            this.currentValue = value
            invalidate()
        }

        override fun onDraw(canvas: Canvas)
        {
            super.onDraw(canvas)
            val density = resources.displayMetrics.density
            val cx = width / 2f
            val cy = height / 2f
            val outerRadius = (minOf(width, height) / 2f) - density * 2f
            val numberRadius = outerRadius - density * 28f
            val badgeRadius = density * 18f

            paint.style = Paint.Style.FILL
            paint.color = theme.surface
            canvas.drawCircle(cx, cy, outerRadius, paint)

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = density
            paint.color = UiThemeKit.hairline(theme.mutedText)
            canvas.drawCircle(cx, cy, outerRadius, paint)

            val angleDegrees = if (hourMode)
            {
                (currentValue % 12) * 30.0 - 90.0
            }
            else
            {
                currentValue * 6.0 - 90.0
            }
            val angleRad = angleDegrees * PI / 180.0
            val hx = cx + (numberRadius * cos(angleRad)).toFloat()
            val hy = cy + (numberRadius * sin(angleRad)).toFloat()

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = density * 2f
            paint.color = theme.accent
            canvas.drawLine(cx, cy, hx, hy, paint)

            paint.style = Paint.Style.FILL
            paint.color = theme.accent
            canvas.drawCircle(cx, cy, density * 4f, paint)
            canvas.drawCircle(hx, hy, badgeRadius, paint)

            textPaint.textSize = 13f * density
            val textOffset = -(textPaint.ascent() + textPaint.descent()) / 2f
            val contrast = UiThemeKit.contrastColor(theme.accent)

            for (index in 0 until 12)
            {
                val value = if (hourMode)
                {
                    if (index == 0) 12 else index
                }
                else
                {
                    index * 5
                }
                val label = if (hourMode)
                {
                    value.toString()
                }
                else
                {
                    String.format(Locale.ROOT, "%02d", value)
                }
                val deg = index * 30.0 - 90.0
                val rad = deg * PI / 180.0
                val tx = cx + (numberRadius * cos(rad)).toFloat()
                val ty = cy + (numberRadius * sin(rad)).toFloat() + textOffset
                val isSelected = value == currentValue
                textPaint.color = if (isSelected) contrast else theme.text
                canvas.drawText(label, tx, ty, textPaint)
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean
        {
            when (event.actionMasked)
            {
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_MOVE,
                MotionEvent.ACTION_UP ->
                {
                    val finished = event.actionMasked == MotionEvent.ACTION_UP
                    val value = valueAt(event.x, event.y)
                    currentValue = value
                    invalidate()
                    onValueChanged?.invoke(value, finished)
                    return true
                }
                else -> return super.onTouchEvent(event)
            }
        }

        private fun valueAt(x: Float, y: Float): Int
        {
            val cx = width / 2f
            val cy = height / 2f
            val dx = (x - cx).toDouble()
            val dy = (y - cy).toDouble()
            var deg = atan2(dy, dx) * 180.0 / PI + 90.0
            if (deg < 0.0)
            {
                deg += 360.0
            }
            return if (hourMode)
            {
                val hour = (deg / 30.0).roundToInt() % 12
                if (hour == 0) 12 else hour
            }
            else
            {
                (deg / 6.0).roundToInt() % 60
            }
        }
    }
}
