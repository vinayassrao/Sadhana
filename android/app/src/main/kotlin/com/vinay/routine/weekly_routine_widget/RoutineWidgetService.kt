package com.vinay.routine.weekly_routine_widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService

private data class TaskBadge(
    val icon: Int,
    val color: Int,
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
        val badge = if (row.kind == WidgetRowProjector.ROW_ADD_SUB)
        {
            TaskBadge(R.drawable.ic_add, Color.rgb(94, 132, 171))
        }
        else
        {
            badgeFor(row)
        }
        applyRowBackground(
            views,
            if (row.completed) R.drawable.widget_row_bg_done else R.drawable.widget_row_bg,
            theme.surface,
        )
        views.setImageViewBitmap(
            R.id.row_badge,
            WidgetIconRenderer.badgeBitmap(context, badge.color, badge.icon),
        )
        views.setTextViewText(R.id.row_title, row.title)
        views.setTextViewText(R.id.row_tag, row.tag)
        views.setTextColor(
            R.id.row_title,
            if (row.completed) theme.mutedText else theme.text,
        )
        views.setTextColor(R.id.row_tag, theme.mutedText)
        views.setInt(
            R.id.row_title,
            "setPaintFlags",
            if (row.completed) Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG
            else Paint.ANTI_ALIAS_FLAG,
        )
        views.setViewVisibility(R.id.row_check, View.VISIBLE)
        views.setImageViewBitmap(
            R.id.row_check,
            checkRingBitmap(badge.color, row.completed),
        )
        views.setViewVisibility(R.id.row_expand, View.GONE)
        views.setViewVisibility(R.id.row_reminder, View.VISIBLE)
        views.setViewVisibility(R.id.row_bell, View.VISIBLE)
        views.setViewVisibility(R.id.row_bell_time, View.VISIBLE)

        if (row.kind == WidgetRowProjector.ROW_ADD_SUB)
        {
            views.setTextColor(R.id.row_title, theme.accent)
            views.setViewPadding(R.id.row_root, dp(24), dp(2), dp(6), dp(2))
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
            views.setInt(R.id.row_expand, "setColorFilter", badge.color)
            views.setTextColor(R.id.row_title, theme.text)
        }
        else
        {
            views.setViewVisibility(R.id.row_expand, View.GONE)
        }
        if (row.kind == WidgetRowProjector.ROW_SUB)
        {
            views.setViewPadding(R.id.row_root, dp(20), dp(2), dp(6), dp(2))
        }
        else
        {
            views.setViewPadding(R.id.row_root, dp(4), dp(2), dp(6), dp(2))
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
            theme.secondaryAccent
        }
        else
        {
            theme.mutedText
        }
        views.setImageViewResource(R.id.row_bell, bellRes)
        views.setInt(R.id.row_bell, "setColorFilter", bellColor)
        views.setTextViewText(R.id.row_bell_time, row.remindTime.orEmpty())
        views.setTextColor(R.id.row_bell_time, theme.mutedText)
        bindDialogAction(views, R.id.row_reminder, "remind", row.date, row.id)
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
        if (Build.VERSION.SDK_INT >= 31)
        {
            val activityIntent = Intent(context, WidgetActionActivity::class.java)
            activityIntent.putExtra("kind", kind)
            activityIntent.putExtra("date", date)
            activityIntent.putExtra("id", id)
            activityIntent.data = Uri.parse(
                "sadhana://widget/dialog/$kind/${Uri.encode(date)}/${Uri.encode(id)}",
            )
            val pending = PendingIntent.getActivity(
                context,
                "$date|$id|$kind".hashCode(),
                activityIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickResponse(
                viewId,
                RemoteViews.RemoteResponse.fromPendingIntent(pending),
            )
        }
        else
        {
            val fillIn = Intent()
            fillIn.putExtra("id", id)
            fillIn.putExtra("date", date)
            fillIn.putExtra("kind", kind)
            views.setOnClickFillInIntent(viewId, fillIn)
        }
    }

    private fun badgeFor(row: WidgetRow): TaskBadge
    {
        return when
        {
            row.id == "sandhya" -> TaskBadge(
                R.drawable.ic_vec_lotus,
                Color.rgb(235, 134, 125),
            )
            row.id == "slokas_am" || row.id == "slokas_pm" ||
                row.id == "special_sloka" || row.id in SLOKA_SUB_IDS ->
            {
                TaskBadge(
                    R.drawable.ic_vec_diya,
                    Color.rgb(229, 154, 60),
                )
            }
            row.id == "jog" -> TaskBadge(
                R.drawable.ic_vec_runner,
                Color.rgb(125, 181, 98),
            )
            row.id == "temple" -> TaskBadge(
                R.drawable.ic_vec_temple,
                Color.rgb(229, 154, 60),
            )
            row.id == "daytime" && row.title == "Job" -> TaskBadge(
                R.drawable.ic_vec_laptop,
                Color.rgb(94, 132, 171),
            )
            row.id == "daytime" -> TaskBadge(
                R.drawable.ic_vec_game,
                Color.rgb(94, 132, 171),
            )
            row.id == "workout" -> TaskBadge(
                R.drawable.ic_vec_dumbbell,
                Color.rgb(125, 181, 98),
            )
            row.id == "udemy" -> TaskBadge(
                R.drawable.ic_vec_book,
                Color.rgb(54, 95, 138),
            )
            row.id == "contest" -> TaskBadge(
                R.drawable.ic_vec_trophy,
                Color.rgb(108, 99, 201),
            )
            row.id == "coding" || row.id.startsWith("code_") -> TaskBadge(
                R.drawable.ic_vec_terminal,
                Color.rgb(94, 132, 171),
            )
            row.id == "journal" -> TaskBadge(
                R.drawable.ic_vec_journal,
                Color.rgb(157, 72, 108),
            )
            else -> TaskBadge(
                R.drawable.ic_vec_game,
                Color.rgb(94, 132, 171),
            )
        }
    }

    private fun checkRingBitmap(color: Int, complete: Boolean): Bitmap
    {
        val density = context.resources.displayMetrics.density
        val size = (24 * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val center = size / 2f
        val stroke = 2f * density
        val radius = center - stroke
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (complete)
        {
            paint.style = Paint.Style.FILL
            paint.color = color
            canvas.drawCircle(center, center, radius, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f * density
            paint.color = Color.WHITE
            val check = Path()
            check.moveTo(size * 0.29f, size * 0.51f)
            check.lineTo(size * 0.44f, size * 0.66f)
            check.lineTo(size * 0.73f, size * 0.35f)
            canvas.drawPath(check, paint)
        }
        else
        {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = stroke
            paint.color = color
            canvas.drawCircle(center, center, radius, paint)
        }
        return bitmap
    }

    private fun dp(value: Int): Int
    {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    private fun readTheme(): WidgetTheme
    {
        return WidgetTheme.read(
            SharedPrefsKeyValueStore(context, SchemaKeys.PREFS_NAME)
                .readString(SchemaKeys.KEY_THEME),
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
