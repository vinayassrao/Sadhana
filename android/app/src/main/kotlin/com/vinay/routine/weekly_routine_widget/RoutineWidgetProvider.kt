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
import androidx.core.graphics.ColorUtils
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
            SchemaKeys.ACTION_SELECT_DAY ->
            {
                val date = intent.getStringExtra("date")
                if (InputSanitizer.isValidDateKey(date) && date != null)
                {
                    SharedPrefsKeyValueStore(context, SchemaKeys.PREFS_NAME)
                        .writeString(SchemaKeys.KEY_WIDGET_DATE, date)
                    refreshAll(context)
                }
            }
            SchemaKeys.ACTION_TOGGLE_FILTER ->
            {
                val showAll = intent.getBooleanExtra("showAll", false)
                SharedPrefsKeyValueStore(context, SchemaKeys.PREFS_NAME)
                    .writeString(SchemaKeys.KEY_WIDGET_SHOW_ALL, showAll.toString())
                refreshAll(context)
            }
            SchemaKeys.ACTION_TOGGLE_MODE ->
            {
                val date = intent.getStringExtra("date")
                val mode = intent.getStringExtra("mode")
                if (InputSanitizer.isValidDateKey(date) && date != null &&
                    mode != null && RoutineRepository.create(context).toggleMode(date, mode) != null
                )
                {
                    ReminderScheduler.rescheduleAll(context)
                    refreshAll(context)
                }
            }
            SchemaKeys.ACTION_WIDGET_ROW ->
            {
                handleRowAction(context, intent)
            }
            else ->
            {
                super.onReceive(context, intent)
            }
        }
    }

    private fun handleRowAction(context: Context, intent: Intent)
    {
        val date = intent.getStringExtra("date")
        val id = intent.getStringExtra("id")
        val kind = intent.getStringExtra("kind")
        if (!InputSanitizer.isValidDateKey(date) || date == null || id.isNullOrEmpty())
        {
            return
        }

        if (kind == "remind" || kind == "add_sub")
        {
            if (android.os.Build.VERSION.SDK_INT < 31)
            {
                val activityIntent = Intent(context, WidgetActionActivity::class.java)
                activityIntent.putExtra("kind", kind)
                activityIntent.putExtra("date", date)
                activityIntent.putExtra("id", id)
                activityIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(activityIntent)
            }
            return
        }

        val repo = RoutineRepository.create(context)
        when (kind)
        {
            "task" ->
            {
                repo.toggleDone(date, id)
                ReminderScheduler.rescheduleAll(context)
                refreshAll(context)
            }
            "group_done" ->
            {
                repo.toggleGroupDone(date, id)
                ReminderScheduler.rescheduleAll(context)
                refreshAll(context)
            }
            "group" ->
            {
                repo.toggleExpanded(date, id)
                refreshAll(context)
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
                    R.id.widget_bar,
                    "setProgressTintList",
                    android.content.res.ColorStateList.valueOf(theme.accent),
                )
            }
            setPillBackground(
                views,
                R.id.widget_add,
                ColorUtils.setAlphaComponent(theme.surface, 190),
            )
            setPillBackground(
                views,
                R.id.widget_theme,
                ColorUtils.setAlphaComponent(theme.surface, 190),
            )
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
                val tileId = dayTileIds[index]
                val isSelected = day == selected
                views.setImageViewBitmap(
                    ringId,
                    progressRing(
                        context,
                        dayDone,
                        dayTotal,
                        dayLetters[index],
                        isSelected,
                        theme,
                    ),
                )
                val dayIntent = Intent(context, RoutineWidgetProvider::class.java)
                dayIntent.action = SchemaKeys.ACTION_SELECT_DAY
                dayIntent.putExtra("date", dayKey)
                dayIntent.data = Uri.parse("sadhana://widget/day/$dayKey")
                val dayPending = PendingIntent.getBroadcast(
                    context,
                    dayKey.hashCode(),
                    dayIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(tileId, dayPending)
            }

            val activeTextColor = contrastColor(theme.accent)
            val remainingActive = !showAll
            val allActive = showAll
            views.setTextColor(
                R.id.widget_filter_remaining,
                if (remainingActive) activeTextColor else theme.mutedText,
            )
            views.setTextColor(
                R.id.widget_filter_all,
                if (allActive) activeTextColor else theme.mutedText,
            )
            setPillBackground(
                views,
                R.id.widget_filter_remaining,
                if (remainingActive) theme.accent else ColorUtils.setAlphaComponent(theme.surface, 198),
            )
            setPillBackground(
                views,
                R.id.widget_filter_all,
                if (allActive) theme.accent else ColorUtils.setAlphaComponent(theme.surface, 198),
            )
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

            val templateIntent = Intent(context, RoutineWidgetProvider::class.java)
            templateIntent.action = SchemaKeys.ACTION_WIDGET_ROW
            templateIntent.data = Uri.parse("sadhana://widget/rows/$widgetId")
            val template = PendingIntent.getBroadcast(
                context,
                widgetId,
                templateIntent,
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
            val background = if (enabled)
            {
                theme.accent
            }
            else
            {
                ColorUtils.setAlphaComponent(theme.surface, 198)
            }
            val activeTextColor = contrastColor(theme.accent)
            views.setTextColor(labelId, if (enabled) activeTextColor else theme.mutedText)
            views.setImageViewBitmap(
                iconId,
                WidgetIconRenderer.tintedIconBitmap(
                    context,
                    iconRes,
                    if (enabled) activeTextColor else theme.accent,
                ),
            )
            setPillBackground(views, pillId, background)
            val intent = Intent(context, RoutineWidgetProvider::class.java)
            intent.action = SchemaKeys.ACTION_TOGGLE_MODE
            intent.putExtra("mode", mode)
            intent.putExtra("date", date)
            intent.data = Uri.parse("sadhana://widget/mode/$date/$mode")
            val pending = PendingIntent.getBroadcast(
                context,
                "$date|$mode".hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(pillId, pending)
        }

        private fun setPillBackground(views: RemoteViews, viewId: Int, color: Int)
        {
            if (android.os.Build.VERSION.SDK_INT >= 31)
            {
                views.setColorStateList(
                    viewId,
                    "setBackgroundTintList",
                    android.content.res.ColorStateList.valueOf(color),
                )
            }
            else
            {
                views.setInt(viewId, "setBackgroundColor", color)
            }
        }

        private fun contrastColor(background: Int): Int
        {
            return if (ColorUtils.calculateLuminance(background) > 0.55)
            {
                Color.rgb(17, 24, 39)
            }
            else
            {
                Color.WHITE
            }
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
            val intent = Intent(context, RoutineWidgetProvider::class.java)
            intent.action = SchemaKeys.ACTION_TOGGLE_FILTER
            intent.putExtra("showAll", showAll)
            intent.data = Uri.parse("sadhana://widget/filter/$mode")
            return PendingIntent.getBroadcast(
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
            dayLetter: String,
            selected: Boolean,
            theme: WidgetTheme,
        ): Bitmap
        {
            val density = context.resources.displayMetrics.density
            val size = (28 * density).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val stroke = 1.8f * density
            val inset = stroke
            val bounds = RectF(inset, inset, size - inset, size - inset)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = stroke
            paint.color = Color.argb(
                51,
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
            paint.textSize = 10f * density
            paint.color = if (selected) theme.accent else theme.mutedText
            val baseline = size / 2f - (paint.ascent() + paint.descent()) / 2f
            canvas.drawText(dayLetter, size / 2f, baseline, paint)
            return bitmap
        }

        private val DATE_KEY_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
        private val dayLetters = arrayOf("S", "M", "T", "W", "T", "F", "S")
        private val dayRingIds = intArrayOf(
            R.id.widget_day_ring_0,
            R.id.widget_day_ring_1,
            R.id.widget_day_ring_2,
            R.id.widget_day_ring_3,
            R.id.widget_day_ring_4,
            R.id.widget_day_ring_5,
            R.id.widget_day_ring_6,
        )
        private val dayTileIds = intArrayOf(
            R.id.widget_day_0,
            R.id.widget_day_1,
            R.id.widget_day_2,
            R.id.widget_day_3,
            R.id.widget_day_4,
            R.id.widget_day_5,
            R.id.widget_day_6,
        )
    }
}
