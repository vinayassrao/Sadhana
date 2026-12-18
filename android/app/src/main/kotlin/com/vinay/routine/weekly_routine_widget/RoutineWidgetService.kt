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
import androidx.core.graphics.ColorUtils

private data class TaskBadge(
    val icon: Int,
)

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
    private var theme: WidgetTheme = WidgetTheme.initial()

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
        theme = WidgetTheme.read(store.readString(SchemaKeys.KEY_THEME))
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
        val badge = if (row.kind == WidgetRowProjector.ROW_ADD_SUB)
        {
            TaskBadge(R.drawable.ic_add)
        }
        else
        {
            badgeFor(row)
        }
        val rowColor = if (row.completed)
        {
            val blendAmount = if (theme.palette.isDark) 0.18f else 0.13f
            ColorUtils.blendARGB(theme.surface, theme.accent, blendAmount)
        }
        else
        {
            theme.surface
        }
        val rowBackgroundColor = if (theme.usesGalleryPhoto)
        {
            ColorUtils.setAlphaComponent(rowColor, if (row.completed) 240 else 218)
        }
        else
        {
            rowColor
        }
        applyRowBackground(
            views,
            if (row.completed) R.drawable.widget_row_bg_done else R.drawable.widget_row_bg,
            rowBackgroundColor,
            if (row.completed) ColorUtils.setAlphaComponent(theme.accent, 112) else
            {
                ColorUtils.setAlphaComponent(theme.mutedText, 58)
            },
        )
        val badgeBitmap = if (row.kind != WidgetRowProjector.ROW_ADD_SUB &&
            row.symbolKey.isNotEmpty()
        )
        {
            WidgetIconRenderer.symbolBadgeBitmap(
                context,
                row.symbolKey,
                theme,
                row.completed,
            )
        }
        else
        {
            WidgetIconRenderer.badgeBitmap(context, badge.icon, theme, row.completed)
        }
        views.setImageViewBitmap(R.id.row_badge, badgeBitmap)
        views.setTextViewText(R.id.row_title, row.title)
        views.setTextViewText(R.id.row_tag, row.tag)
        views.setTextViewText(R.id.row_subtitle, row.subtitle)
        views.setTextColor(R.id.row_title, theme.text)
        views.setTextColor(R.id.row_tag, theme.mutedText)
        views.setTextColor(R.id.row_subtitle, theme.mutedText)
        views.setInt(
            R.id.row_title,
            "setPaintFlags",
            Paint.ANTI_ALIAS_FLAG,
        )
        views.setViewVisibility(R.id.row_check, View.VISIBLE)
        views.setImageViewBitmap(
            R.id.row_check,
            WidgetIconRenderer.checkRingBitmap(
                context,
                theme.accent,
                row.completed,
                foreground = contrastColor(theme.accent),
            ),
        )
        views.setViewVisibility(R.id.row_expand, View.GONE)
        views.setViewVisibility(R.id.row_reminder, View.VISIBLE)
        views.setViewVisibility(R.id.row_bell, View.VISIBLE)
        views.setViewVisibility(R.id.row_bell_time, View.VISIBLE)
        views.setViewVisibility(R.id.row_delete, View.GONE)

        if (row.kind == WidgetRowProjector.ROW_ADD_SUB)
        {
            views.setTextColor(R.id.row_title, theme.accent)
            views.setViewPadding(R.id.row_content, dp(24), dp(8), dp(8), dp(8))
            views.setViewVisibility(R.id.row_check, View.GONE)
            views.setViewVisibility(R.id.row_reminder, View.GONE)
            views.setViewVisibility(R.id.row_expand, View.GONE)
            bindDialogAction(views, R.id.row_main, "add_sub", row.date, row.id)
            bindDialogAction(views, R.id.row_badge_root, "add_sub", row.date, row.id)
            return views
        }

        if (row.kind == WidgetRowProjector.ROW_GROUP)
        {
            views.setViewVisibility(R.id.row_expand, View.VISIBLE)
            views.setImageViewResource(
                R.id.row_expand,
                if (row.checked) R.drawable.ic_chevron_down else R.drawable.ic_chevron_right,
            )
            views.setInt(R.id.row_expand, "setColorFilter", theme.mutedText)
            views.setTextColor(R.id.row_title, theme.text)
        }
        else
        {
            views.setViewVisibility(R.id.row_expand, View.GONE)
        }
        if (row.kind == WidgetRowProjector.ROW_SUB)
        {
            views.setViewPadding(R.id.row_content, dp(24), dp(8), dp(8), dp(8))
        }
        else
        {
            views.setViewPadding(R.id.row_content, dp(10), dp(8), dp(8), dp(8))
        }

        val mainFill = Intent()
        mainFill.putExtra("id", row.id)
        mainFill.putExtra("date", row.date)
        mainFill.putExtra(
            "kind",
            if (row.kind == WidgetRowProjector.ROW_GROUP) "group" else "task",
        )
        views.setOnClickFillInIntent(R.id.row_main, mainFill)

        val doneFill = Intent()
        doneFill.putExtra("id", row.id)
        doneFill.putExtra("date", row.date)
        doneFill.putExtra(
            "kind",
            if (row.kind == WidgetRowProjector.ROW_GROUP) "group_done" else "task",
        )
        views.setOnClickFillInIntent(R.id.row_check, doneFill)
        views.setOnClickFillInIntent(R.id.row_badge_root, doneFill)

        val bellRes = if (row.remindTime != null && row.remindOn)
        {
            R.drawable.ic_bell
        }
        else
        {
            R.drawable.ic_bell_off
        }
        val bellColor = if (row.remindTime != null && row.remindOn)
        {
            theme.accent
        }
        else
        {
            ColorUtils.setAlphaComponent(theme.mutedText, 51)
        }
        views.setImageViewResource(R.id.row_bell, bellRes)
        views.setInt(R.id.row_bell, "setColorFilter", bellColor)
        views.setTextViewText(R.id.row_bell_time, row.remindTime.orEmpty())
        val reminderActive = row.remindTime != null && row.remindOn
        views.setTextColor(
            R.id.row_bell_time,
            if (reminderActive) theme.accent else theme.mutedText,
        )
        if (reminderActive)
        {
            views.setInt(R.id.row_bell_time, "setBackgroundResource", R.drawable.widget_bell_bg)
            setViewBackgroundTint(
                views,
                R.id.row_bell_time,
                ColorUtils.setAlphaComponent(theme.accent, 38),
            )
            views.setViewPadding(R.id.row_bell_time, dp(4), dp(2), dp(4), dp(2))
        }
        else
        {
            views.setInt(R.id.row_bell_time, "setBackgroundColor", Color.TRANSPARENT)
            views.setViewPadding(R.id.row_bell_time, 0, 0, 0, 0)
        }
        bindDialogAction(views, R.id.row_reminder, "remind", row.date, row.id)
        if (row.id.startsWith("c_") && row.kind != WidgetRowProjector.ROW_SUB)
        {
            views.setViewVisibility(R.id.row_delete, View.VISIBLE)
            views.setImageViewResource(R.id.row_delete, R.drawable.ic_close)
            views.setInt(R.id.row_delete, "setColorFilter", theme.mutedText)
            bindDialogAction(views, R.id.row_delete, "delete_custom", row.date, row.id)
        }
        return views
    }

    private fun bindDialogAction(
        views: RemoteViews,
        viewId: Int,
        kind: String,
        date: String,
        id: String,
    )
    {
        val fillIn = Intent()
        fillIn.putExtra("id", id)
        fillIn.putExtra("date", date)
        fillIn.putExtra("kind", kind)
        views.setOnClickFillInIntent(viewId, fillIn)
    }

    private fun badgeFor(row: WidgetRow): TaskBadge
    {
        return when
        {
            row.id == "sandhya" || row.id == "sandhya_am" || row.id == "sandhya_pm" ->
                TaskBadge(R.drawable.ic_vec_lotus)
            row.id == "slokas_am" || row.id == "slokas_pm" ||
                row.id == "special_sloka" || row.id in SLOKA_SUB_IDS ->
            {
                TaskBadge(R.drawable.ic_vec_diya)
            }
            row.id == "jog" -> TaskBadge(R.drawable.ic_vec_runner)
            row.id == "temple" -> TaskBadge(R.drawable.ic_vec_temple)
            row.id == "daytime" && row.title == "Job" -> TaskBadge(R.drawable.ic_vec_laptop)
            row.id == "daytime" -> TaskBadge(R.drawable.ic_vec_game)
            row.id == "workout" -> TaskBadge(R.drawable.ic_vec_dumbbell)
            row.id == "udemy" -> TaskBadge(R.drawable.ic_vec_book)
            row.id == "contest" -> TaskBadge(R.drawable.ic_vec_trophy)
            row.id == "coding" || row.id.startsWith("code_") ->
                TaskBadge(R.drawable.ic_vec_terminal)
            row.id == "journal" -> TaskBadge(R.drawable.ic_vec_journal)
            else -> TaskBadge(R.drawable.ic_vec_spark)
        }
    }

    private fun dp(value: Int): Int
    {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    private fun stableId(row: WidgetRow): Long
    {
        val key = "${row.kind}|${row.date}|${row.id}"
        var hash = -3750763034362895579L
        for (character in key)
        {
            hash = hash xor character.code.toLong()
            hash *= 1099511628211L
        }
        return hash
    }

    private fun applyRowBackground(
        views: RemoteViews,
        resourceId: Int,
        surface: Int,
        outline: Int,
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
            views.setColorStateList(
                R.id.row_border,
                "setBackgroundTintList",
                ColorStateList.valueOf(outline),
            )
        }
        else
        {
            views.setInt(R.id.row_root, "setBackgroundColor", surface)
        }
    }

    private fun setViewBackgroundTint(views: RemoteViews, viewId: Int, color: Int)
    {
        if (Build.VERSION.SDK_INT >= 31)
        {
            views.setColorStateList(
                viewId,
                "setBackgroundTintList",
                ColorStateList.valueOf(color),
            )
        }
        else
        {
            views.setInt(viewId, "setBackgroundColor", color)
        }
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
        val row = rows.getOrNull(position) ?: return position.toLong()
        return stableId(row)
    }

    override fun hasStableIds(): Boolean
    {
        return true
    }

    companion object
    {
        private val SLOKA_SUB_IDS = setOf(
            "aditya",
            "subrahmanya",
            "ganapathi_am",
            "ramaraksha",
            "ganapathi_pm",
            "hanuman",
        )
    }
}
