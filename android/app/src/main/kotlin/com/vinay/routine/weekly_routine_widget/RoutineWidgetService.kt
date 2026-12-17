package com.vinay.routine.weekly_routine_widget

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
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
        val store = SharedPrefsKeyValueStore(context, SchemaKeys.PREFS_NAME)
        val rawDate = store.readString(SchemaKeys.KEY_WIDGET_DATE)
        val date = if (InputSanitizer.isValidDateKey(rawDate)) rawDate.orEmpty() else
        {
            InputSanitizer.todayKey()
        }
        val showAll = store.readString(SchemaKeys.KEY_WIDGET_SHOW_ALL).toBoolean()
        rows = WidgetRowProjector.rows(repo, date, showAll)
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
        val theme = readTheme()
        val accent = if (row.sacred) theme.secondaryAccent else theme.accent

        if (row.kind == WidgetRowProjector.ROW_ADD_SUB)
        {
            applyRowBackground(views, R.drawable.widget_row_bg, theme.surface)
            views.setImageViewResource(R.id.row_check, R.drawable.ic_add)
            views.setInt(R.id.row_check, "setColorFilter", theme.accent)
            views.setTextViewText(R.id.row_title, row.title)
            views.setTextColor(R.id.row_title, theme.accent)
            views.setInt(R.id.row_title, "setPaintFlags", Paint.ANTI_ALIAS_FLAG)
            views.setTextViewText(R.id.row_tag, "")
            views.setViewPadding(R.id.row_main, dp(28), dp(6), dp(6), dp(6))
            views.setViewVisibility(R.id.row_bell, View.GONE)
            views.setViewVisibility(R.id.row_bell_time, View.GONE)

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

        views.setViewVisibility(R.id.row_bell_time, View.VISIBLE)
        var iconRes: Int
        var iconTint: Int
        var strike = false
        if (row.kind == WidgetRowProjector.ROW_GROUP)
        {
            // Group rows store expanded state in row.checked
            val groupBg = if (row.sacred) R.drawable.widget_row_bg_sacred else R.drawable.widget_row_bg
            val surface = if (row.sacred)
            {
                blend(theme.surface, theme.secondaryAccent, 0.12)
            }
            else
            {
                theme.surface
            }
            applyRowBackground(views, groupBg, surface)
            iconRes = if (row.checked) R.drawable.ic_chevron_down else R.drawable.ic_chevron_right
            iconTint = accent
            views.setTextColor(R.id.row_title, theme.text)
            views.setTextColor(R.id.row_tag, accent)
            views.setViewPadding(R.id.row_main, dp(8), dp(8), dp(6), dp(8))
        }
        else
        {
            val rowBg = if (row.completed)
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
            val surface = when
            {
                row.completed -> blend(theme.surface, theme.secondaryAccent, 0.14)
                row.sacred -> blend(theme.surface, theme.secondaryAccent, 0.10)
                else -> theme.surface
            }
            applyRowBackground(views, rowBg, surface)
            iconRes = if (row.completed) R.drawable.ic_check_circle else R.drawable.ic_check_outline
            strike = row.completed
            val titleColor = if (row.completed) theme.mutedText else theme.text
            val checkColor = if (row.completed) theme.secondaryAccent else accent
            iconTint = checkColor
            val leftPad = if (row.kind == WidgetRowProjector.ROW_SUB) dp(26) else dp(8)
            views.setTextColor(R.id.row_title, titleColor)
            views.setTextColor(R.id.row_tag, theme.mutedText)
            views.setViewPadding(R.id.row_main, leftPad, dp(8), dp(6), dp(8))
        }

        views.setImageViewResource(R.id.row_check, iconRes)
        views.setInt(R.id.row_check, "setColorFilter", iconTint)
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

        val bellRes: Int
        val bellColor: Int
        if (row.remindTime != null && row.remindOn)
        {
            bellRes = R.drawable.ic_bell
            bellColor = theme.secondaryAccent
        }
        else if (row.remindTime != null)
        {
            bellRes = R.drawable.ic_bell_off
            bellColor = theme.mutedText
        }
        else
        {
            bellRes = R.drawable.ic_bell
            bellColor = theme.mutedText
        }
        views.setImageViewResource(R.id.row_bell, bellRes)
        views.setInt(R.id.row_bell, "setColorFilter", bellColor)
        views.setTextViewText(R.id.row_bell_time, row.remindTime.orEmpty())
        views.setTextColor(R.id.row_bell_time, theme.mutedText)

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

    private fun readTheme(): WidgetTheme
    {
        return WidgetTheme.read(
            SharedPrefsKeyValueStore(
                context,
                SchemaKeys.PREFS_NAME,
            ).readString(SchemaKeys.KEY_THEME),
        )
    }

    private fun applyRowBackground(
        views: RemoteViews,
        resourceId: Int,
        surface: Int,
    )
    {
        views.setInt(R.id.row_root, "setBackgroundResource", resourceId)
        if (Build.VERSION.SDK_INT >= 31)
        {
            views.setColorStateList(
                R.id.row_root,
                "setBackgroundTintList",
                ColorStateList.valueOf(surface),
            )
        }
        else
        {
            views.setInt(R.id.row_root, "setBackgroundColor", surface)
        }
    }

    private fun blend(base: Int, overlay: Int, amount: Double): Int
    {
        val ratio = amount.coerceIn(0.0, 1.0)
        return Color.rgb(
            (Color.red(base) * (1 - ratio) + Color.red(overlay) * ratio).toInt(),
            (Color.green(base) * (1 - ratio) + Color.green(overlay) * ratio).toInt(),
            (Color.blue(base) * (1 - ratio) + Color.blue(overlay) * ratio).toInt(),
        )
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

}
