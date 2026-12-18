package com.vinay.routine.weekly_routine_widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class RoutineWidgetProvider : AppWidgetProvider()
{
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray)
    {
        val repo = RoutineRepository.create(context)
        for (id in ids)
        {
            updateOne(context, manager, repo, id)
        }
        notifyListChanged(manager, ids)
    }

    override fun onReceive(context: Context, intent: Intent)
    {
        when (intent.action)
        {
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED ->
            {
                refreshAll(context)
                ReminderScheduler.rescheduleAll(context)
            }
            else ->
            {
                super.onReceive(context, intent)
            }
        }
    }

    companion object
    {
        fun refreshAll(context: Context)
        {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, RoutineWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            val repo = RoutineRepository.create(context)
            for (id in ids)
            {
                updateOne(context, manager, repo, id)
            }
            notifyListChanged(manager, ids)
        }

        // Kept for minSdk 26..30 compatibility; API 36 deprecated RemoteViewsService
        @Suppress("DEPRECATION")
        private fun notifyListChanged(manager: AppWidgetManager, ids: IntArray)
        {
            manager.notifyAppWidgetViewDataChanged(ids, R.id.task_list)
        }

        @Suppress("DEPRECATION")
        private fun bindRemoteList(views: RemoteViews, serviceIntent: Intent)
        {
            views.setRemoteAdapter(R.id.task_list, serviceIntent)
        }

        private fun updateOne(
            context: Context,
            manager: AppWidgetManager,
            repo: RoutineRepository,
            widgetId: Int,
        )
        {
            val views = RemoteViews(context.packageName, R.layout.widget_routine)
            val store = SharedPrefsKeyValueStore(context, SchemaKeys.PREFS_NAME)
            val today = LocalDate.now()
            val currentWeekStart = WidgetWeekRange.start(today)
            val savedSelection = selectedDate(store)
            val selected = if (savedSelection.isBefore(currentWeekStart) ||
                savedSelection.isAfter(currentWeekStart.plusDays(6))
            )
            {
                today
            }
            else
            {
                savedSelection
            }
            val selectedKey = selected.format(DATE_KEY_FORMAT)
            store.writeString(SchemaKeys.KEY_WIDGET_DATE, selectedKey)
            val showAll = store.readString(SchemaKeys.KEY_WIDGET_SHOW_ALL).toBoolean()
            val theme = WidgetTheme.read(store.readString(SchemaKeys.KEY_THEME))
            val (done, total) = WidgetRowProjector.progress(repo, selectedKey)
            val maxBar = if (total == 0) 1 else total
            val allDone = total > 0 && done == total

            views.setTextViewText(
                R.id.widget_date,
                selected.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())),
            )
            views.setImageViewBitmap(
                R.id.widget_add,
                WidgetIconRenderer.tintedIconBitmap(
                    context,
                    R.drawable.ic_add,
                    theme.accent,
                ),
            )
            views.setImageViewBitmap(
                R.id.widget_theme,
                WidgetIconRenderer.tintedIconBitmap(
                    context,
                    R.drawable.ic_vec_palette,
                    theme.accent,
                ),
            )
            views.setTextViewText(
                R.id.widget_progress,
                if (allDone) "✓ $done / $total" else "$done / $total",
            )
            views.setTextColor(R.id.widget_date, theme.text)
            views.setTextColor(R.id.widget_progress, if (allDone) theme.secondaryAccent else theme.accent)
            views.setProgressBar(R.id.widget_bar, maxBar, done, false)
            if (android.os.Build.VERSION.SDK_INT >= 31)
            {
                views.setColorStateList(
                    R.id.widget_header,
                    "setBackgroundTintList",
                    android.content.res.ColorStateList.valueOf(theme.surface),
                )
                views.setColorStateList(
                    R.id.widget_progress,
                    "setBackgroundTintList",
                    android.content.res.ColorStateList.valueOf(theme.surface),
                )
                views.setColorStateList(
                    R.id.widget_bar,
                    "setProgressTintList",
                    android.content.res.ColorStateList.valueOf(theme.accent),
                )
            }
            else
            {
                views.setInt(R.id.widget_header, "setBackgroundColor", theme.surface)
                views.setInt(R.id.widget_progress, "setBackgroundColor", theme.surface)
            }
            if (android.os.Build.VERSION.SDK_INT >= 31)
            {
                views.setColorStateList(
                    R.id.widget_root,
                    "setBackgroundTintList",
                    android.content.res.ColorStateList.valueOf(theme.background),
                )
                views.setViewVisibility(R.id.widget_backdrop, android.view.View.GONE)
            }
            else
            {
                views.setImageViewBitmap(
                    R.id.widget_backdrop,
                    WidgetPhotoRenderer.renderBackdrop(theme.background),
                )
                views.setViewVisibility(R.id.widget_backdrop, android.view.View.VISIBLE)
            }
            val photo = WidgetPhotoRenderer.render(theme)
            if (photo != null)
            {
                views.setImageViewBitmap(R.id.widget_photo, photo)
                views.setViewVisibility(R.id.widget_photo, android.view.View.VISIBLE)
            }
            else
            {
                views.setViewVisibility(R.id.widget_photo, android.view.View.GONE)
            }

            val weekStart = WidgetWeekRange.start(selected)
            for (index in 0 until 7)
            {
                val day = weekStart.plusDays(index.toLong())
                val dayKey = day.format(DATE_KEY_FORMAT)
                val (dayDone, dayTotal) = WidgetRowProjector.progress(repo, dayKey)
                val ringId = dayRingIds[index]
                val labelId = dayLabelIds[index]
                val tileId = dayTileIds[index]
                views.setImageViewBitmap(
                    ringId,
                    progressRing(context, dayDone, dayTotal, theme),
                )
                views.setTextViewText(
                    labelId,
                    day.dayOfWeek.getDisplayName(
                        java.time.format.TextStyle.NARROW,
                        Locale.getDefault(),
                    ),
                )
                views.setTextColor(labelId, if (day == selected) theme.text else theme.mutedText)
                views.setInt(
                    tileId,
                    "setBackgroundResource",
                    if (day == selected)
                    {
                        R.drawable.widget_day_selected
                    }
                    else
                    {
                        R.drawable.widget_day_normal
                    },
                )
                val tileColor = if (day == selected)
                {
                    Color.argb(
                        72,
                        Color.red(theme.accent),
                        Color.green(theme.accent),
                        Color.blue(theme.accent),
                    )
                }
                else
                {
                    Color.argb(
                        220,
                        Color.red(theme.surface),
                        Color.green(theme.surface),
                        Color.blue(theme.surface),
                    )
                }
                if (android.os.Build.VERSION.SDK_INT >= 31)
                {
                    views.setColorStateList(
                        tileId,
                        "setBackgroundTintList",
                        android.content.res.ColorStateList.valueOf(tileColor),
                    )
                }
                else
                {
                    views.setInt(tileId, "setBackgroundColor", tileColor)
                }
                val dayIntent = Intent(context, WidgetActionActivity::class.java)
                dayIntent.action = SchemaKeys.ACTION_SELECT_DAY
                dayIntent.putExtra("date", dayKey)
                dayIntent.data = Uri.parse("sadhana://widget/day/$dayKey")
                val dayPending = PendingIntent.getActivity(
                    context,
                    dayKey.hashCode(),
                    dayIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(tileId, dayPending)
            }

            views.setTextColor(
                R.id.widget_filter_remaining,
                if (!showAll) theme.text else theme.mutedText,
            )
            views.setTextColor(
                R.id.widget_filter_all,
                if (showAll) theme.text else theme.mutedText,
            )
            if (android.os.Build.VERSION.SDK_INT >= 31)
            {
                views.setColorStateList(
                    R.id.widget_filter_remaining,
                    "setBackgroundTintList",
                    android.content.res.ColorStateList.valueOf(
                        if (!showAll) theme.accent else theme.surface,
                    ),
                )
                views.setColorStateList(
                    R.id.widget_filter_all,
                    "setBackgroundTintList",
                    android.content.res.ColorStateList.valueOf(
                        if (showAll) theme.accent else theme.surface,
                    ),
                )
            }
            else
            {
                val remainingColor = if (!showAll) theme.accent else theme.surface
                val allColor = if (showAll) theme.accent else theme.surface
                views.setInt(
                    R.id.widget_filter_remaining,
                    "setBackgroundColor",
                    remainingColor,
                )
                views.setInt(R.id.widget_filter_all, "setBackgroundColor", allColor)
            }
            val remainingIntent = filterIntent(context, false)
            val allIntent = filterIntent(context, true)
            views.setOnClickPendingIntent(R.id.widget_filter_remaining, remainingIntent)
            views.setOnClickPendingIntent(R.id.widget_filter_all, allIntent)

            val meta = repo.metaFor(selectedKey)
            setModePill(
                context,
                views,
                theme,
                selectedKey,
                "fasting",
                meta.fasting,
                R.id.widget_mode_fasting,
                R.id.widget_mode_fasting_label,
                R.id.widget_mode_fasting_icon,
                R.drawable.ic_vec_moon,
            )
            setModePill(
                context,
                views,
                theme,
                selectedKey,
                "sankashti",
                meta.sankashti,
                R.id.widget_mode_sankashti,
                R.id.widget_mode_sankashti_label,
                R.id.widget_mode_sankashti_icon,
                R.drawable.ic_vec_temple,
            )
            setModePill(
                context,
                views,
                theme,
                selectedKey,
                "contest",
                meta.contest,
                R.id.widget_mode_contest,
                R.id.widget_mode_contest_label,
                R.id.widget_mode_contest_icon,
                R.drawable.ic_vec_trophy,
            )

            val serviceIntent = Intent(context, RoutineWidgetService::class.java)
            serviceIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            serviceIntent.data = Uri.parse(serviceIntent.toUri(Intent.URI_INTENT_SCHEME))
            bindRemoteList(views, serviceIntent)
            views.setEmptyView(R.id.task_list, R.id.empty_view)

            val template = PendingIntent.getActivity(
                context,
                0,
                Intent(context, WidgetActionActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            views.setPendingIntentTemplate(R.id.task_list, template)

            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            if (launch != null)
            {
                val open = PendingIntent.getActivity(
                    context,
                    1,
                    launch,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(R.id.widget_date, open)
                views.setOnClickPendingIntent(R.id.widget_progress, open)
            }

            val addIntent = Intent(context, WidgetActionActivity::class.java)
            addIntent.action = SchemaKeys.ACTION_ADD
            addIntent.putExtra("kind", "add")
            addIntent.putExtra("date", selectedKey)
            addIntent.data = Uri.parse("sadhana://widget/add/$selectedKey")
            val add = PendingIntent.getActivity(
                context,
                selectedKey.hashCode() xor 4,
                addIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_add, add)

            val themeIntent = Intent(context, MainActivity::class.java)
            themeIntent.action = SchemaKeys.ACTION_OPEN_THEME
            themeIntent.data = Uri.parse("sadhana://widget/theme")
            val themePending = PendingIntent.getActivity(
                context,
                5,
                themeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_theme, themePending)

            manager.updateAppWidget(widgetId, views)
        }

        private fun setModePill(
            context: Context,
            views: RemoteViews,
            theme: WidgetTheme,
            date: String,
            mode: String,
            enabled: Boolean,
            pillId: Int,
            labelId: Int,
            iconId: Int,
            iconRes: Int,
        )
        {
            val background = if (enabled) theme.accent else theme.surface
            views.setTextColor(labelId, if (enabled) theme.background else theme.mutedText)
            views.setImageViewBitmap(
                iconId,
                WidgetIconRenderer.tintedIconBitmap(
                    context,
                    iconRes,
                    if (enabled) theme.background else theme.accent,
                ),
            )
            if (android.os.Build.VERSION.SDK_INT >= 31)
            {
                views.setColorStateList(
                    pillId,
                    "setBackgroundTintList",
                    android.content.res.ColorStateList.valueOf(background),
                )
            }
            else
            {
                views.setInt(pillId, "setBackgroundColor", background)
            }
            val intent = Intent(context, WidgetActionActivity::class.java)
            intent.putExtra("kind", "mode")
            intent.putExtra("mode", mode)
            intent.putExtra("date", date)
            intent.data = Uri.parse("sadhana://widget/mode/$date/$mode")
            val pending = PendingIntent.getActivity(
                context,
                "$date|$mode".hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(pillId, pending)
        }

        private fun selectedDate(store: KeyValueStore): LocalDate
        {
            val raw = store.readString(SchemaKeys.KEY_WIDGET_DATE)
            if (InputSanitizer.isValidDateKey(raw) && raw != null)
            {
                return LocalDate.parse(raw, DATE_KEY_FORMAT)
            }
            return LocalDate.now()
        }

        private fun filterIntent(context: Context, showAll: Boolean): PendingIntent
        {
            val mode = if (showAll) "all" else "remaining"
            val intent = Intent(context, WidgetActionActivity::class.java)
            intent.action = SchemaKeys.ACTION_TOGGLE_FILTER
            intent.putExtra("showAll", showAll)
            intent.data = Uri.parse("sadhana://widget/filter/$mode")
            return PendingIntent.getActivity(
                context,
                if (showAll) 102 else 103,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun progressRing(
            context: Context,
            done: Int,
            total: Int,
            theme: WidgetTheme,
        ): Bitmap
        {
            val density = context.resources.displayMetrics.density
            val size = (28 * density).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val stroke = 2.2f * density
            val inset = stroke
            val bounds = RectF(inset, inset, size - inset, size - inset)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = stroke
            paint.color = Color.argb(
                75,
                Color.red(theme.mutedText),
                Color.green(theme.mutedText),
                Color.blue(theme.mutedText),
            )
            canvas.drawArc(bounds, 0f, 360f, false, paint)
            if (total > 0 && done > 0)
            {
                paint.color = theme.accent
                paint.strokeCap = Paint.Cap.ROUND
                canvas.drawArc(bounds, -90f, 360f * done.toFloat() / total, false, paint)
            }
            paint.style = Paint.Style.FILL
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 5.5f * density
            paint.color = theme.text
            val percent = if (total > 0) "${(done * 100) / total}%" else "0%"
            val baseline = size / 2f - (paint.ascent() + paint.descent()) / 2f
            canvas.drawText(percent, size / 2f, baseline, paint)
            return bitmap
        }

        private val DATE_KEY_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
        private val dayTileIds = intArrayOf(
            R.id.widget_day_0,
            R.id.widget_day_1,
            R.id.widget_day_2,
            R.id.widget_day_3,
            R.id.widget_day_4,
            R.id.widget_day_5,
            R.id.widget_day_6,
        )
        private val dayRingIds = intArrayOf(
            R.id.widget_day_ring_0,
            R.id.widget_day_ring_1,
            R.id.widget_day_ring_2,
            R.id.widget_day_ring_3,
            R.id.widget_day_ring_4,
            R.id.widget_day_ring_5,
            R.id.widget_day_ring_6,
        )
        private val dayLabelIds = intArrayOf(
            R.id.widget_day_label_0,
            R.id.widget_day_label_1,
            R.id.widget_day_label_2,
            R.id.widget_day_label_3,
            R.id.widget_day_label_4,
            R.id.widget_day_label_5,
            R.id.widget_day_label_6,
        )
    }
}
