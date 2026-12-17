package com.vinay.routine.weekly_routine_widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService

class RoutineWidgetService : RemoteViewsService()
{
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory
    {
        return RoutineRowsFactory(applicationContext)
    }
}

class RoutineRowsFactory(
    private val context: Context,
) : RemoteViewsService.RemoteViewsFactory
{
    private var rows: List<WidgetRow> = emptyList()

    override fun onCreate()
    {
    }

    override fun onDataSetChanged()
    {
        val repo = RoutineRepository.create(context)
        rows = WidgetRowProjector.rows(repo, InputSanitizer.todayKey())
    }

    override fun onDestroy()
    {
    }

    override fun getCount(): Int
    {
        return rows.size
    }

    override fun getViewAt(position: Int): RemoteViews
    {
        val views = RemoteViews(context.packageName, R.layout.widget_row)
        if (position < 0 || position >= rows.size)
        {
            return views
        }
        val row = rows[position]
        val accent = if (row.sacred) COLOR_AMBER else COLOR_BLUE

        if (row.kind == WidgetRowProjector.ROW_ADD_SUB)
        {
            views.setInt(R.id.row_root, "setBackgroundResource", R.drawable.widget_row_bg)
            views.setTextViewText(R.id.row_check, "＋")
            views.setTextColor(R.id.row_check, COLOR_BLUE)
            views.setTextViewText(R.id.row_title, row.title)
            views.setTextColor(R.id.row_title, COLOR_BLUE)
            views.setInt(R.id.row_title, "setPaintFlags", Paint.ANTI_ALIAS_FLAG)
            views.setTextViewText(R.id.row_tag, "")
            views.setViewPadding(R.id.row_main, dp(28), dp(6), dp(6), dp(6))
            views.setViewVisibility(R.id.row_bell, View.GONE)

            val addSubFill = Intent()
            addSubFill.putExtra("id", row.id)
            addSubFill.putExtra("date", row.date)
            addSubFill.putExtra("kind", "add_sub")
            views.setOnClickFillInIntent(R.id.row_main, addSubFill)
            return views
        }

        views.setViewVisibility(R.id.row_bell, View.VISIBLE)
        views.setTextViewText(R.id.row_title, row.title)
        views.setTextViewText(R.id.row_tag, row.tag)

        val glyph: String
        var strike = false
        if (row.kind == WidgetRowProjector.ROW_GROUP)
        {
            // Group rows store expanded state in row.checked
            val groupBg = if (row.sacred) R.drawable.widget_row_bg_sacred else R.drawable.widget_row_bg
            views.setInt(R.id.row_root, "setBackgroundResource", groupBg)
            glyph = if (row.checked) "▾" else "▸"
            views.setTextColor(R.id.row_title, Color.WHITE)
            views.setTextColor(R.id.row_check, accent)
            views.setTextColor(R.id.row_tag, accent)
            views.setViewPadding(R.id.row_main, dp(8), dp(8), dp(6), dp(8))
        }
        else
        {
            val rowBg = if (row.checked)
            {
                R.drawable.widget_row_bg_done
            }
            else if (row.sacred)
            {
                R.drawable.widget_row_bg_sacred
            }
            else
            {
                R.drawable.widget_row_bg
            }
            views.setInt(R.id.row_root, "setBackgroundResource", rowBg)
            glyph = if (row.checked) "☑" else "☐"
            strike = row.checked
            val titleColor = if (row.checked) COLOR_MUTED else Color.WHITE
            val checkColor = if (row.checked) COLOR_GREEN else accent
            val leftPad = if (row.kind == WidgetRowProjector.ROW_SUB) dp(26) else dp(8)
            views.setTextColor(R.id.row_title, titleColor)
            views.setTextColor(R.id.row_check, checkColor)
            views.setTextColor(R.id.row_tag, COLOR_MUTED)
            views.setViewPadding(R.id.row_main, leftPad, dp(8), dp(6), dp(8))
        }

        views.setTextViewText(R.id.row_check, glyph)
        val paintFlags = if (strike)
        {
            Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG
        }
        else
        {
            Paint.ANTI_ALIAS_FLAG
        }
        views.setInt(R.id.row_title, "setPaintFlags", paintFlags)

        val mainFill = Intent()
        mainFill.putExtra("id", row.id)
        mainFill.putExtra("date", row.date)
        val mainKind = if (row.kind == WidgetRowProjector.ROW_GROUP) "group" else "task"
        mainFill.putExtra("kind", mainKind)
        views.setOnClickFillInIntent(R.id.row_main, mainFill)

        val bellText: String
        val bellColor: Int
        if (row.remindTime != null && row.remindOn)
        {
            bellText = "🔔 ${row.remindTime}"
            bellColor = COLOR_AMBER
        }
        else if (row.remindTime != null)
        {
            bellText = "🔕 ${row.remindTime}"
            bellColor = COLOR_BELL_OFF
        }
        else
        {
            bellText = "⏰"
            bellColor = COLOR_BELL_IDLE
        }
        views.setTextViewText(R.id.row_bell, bellText)
        views.setTextColor(R.id.row_bell, bellColor)

        val remindFill = Intent()
        remindFill.putExtra("id", row.id)
        remindFill.putExtra("date", row.date)
        remindFill.putExtra("kind", "remind")
        views.setOnClickFillInIntent(R.id.row_bell, remindFill)
        return views
    }

    private fun dp(value: Int): Int
    {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    override fun getLoadingView(): RemoteViews?
    {
        return null
    }

    override fun getViewTypeCount(): Int
    {
        return 1
    }

    override fun getItemId(position: Int): Long
    {
        return position.toLong()
    }

    override fun hasStableIds(): Boolean
    {
        return false
    }

    companion object
    {
        private const val COLOR_BLUE = 0xFF818CF8.toInt()
        private const val COLOR_AMBER = 0xFFEAB308.toInt()
        private const val COLOR_GREEN = 0xFF34D399.toInt()
        private const val COLOR_MUTED = 0xFF94A3B8.toInt()
        private const val COLOR_BELL_OFF = 0xFF64748B.toInt()
        private const val COLOR_BELL_IDLE = 0xFF64748B.toInt()
    }
}
