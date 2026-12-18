package com.vinay.routine.weekly_routine_widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.graphics.Typeface
import android.widget.RemoteViews
import android.util.Log
import androidx.core.graphics.ColorUtils
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

private data class InteractiveWidgetState(
    val theme: WidgetTheme,
    val weekDays: List<LocalDate>,
)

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
                rescheduleRemindersAsync(context)
            }
            SchemaKeys.ACTION_SELECT_DAY ->
            {
                val date = intent.getStringExtra("date")
                if (InputSanitizer.isValidDateKey(date) && date != null)
                {
                    val store = SharedPrefsKeyValueStore(context, SchemaKeys.PREFS_NAME)
                    if (store.readString(SchemaKeys.KEY_WIDGET_DATE) != date)
                    {
                        store.writeString(SchemaKeys.KEY_WIDGET_DATE, date)
                    }
                    store.writeString(
                        SchemaKeys.KEY_WIDGET_LAST_TODAY,
                        LocalDate.now().format(DATE_KEY_FORMAT),
                    )
                    refreshInteractive(context)
                }
            }
            SchemaKeys.ACTION_TOGGLE_FILTER ->
            {
                val showAll = intent.getBooleanExtra("showAll", false)
                SharedPrefsKeyValueStore(context, SchemaKeys.PREFS_NAME)
                    .writeString(SchemaKeys.KEY_WIDGET_SHOW_ALL, showAll.toString())
                refreshInteractive(context)
            }
            SchemaKeys.ACTION_TOGGLE_MODE ->
            {
                val mode = intent.getStringExtra("mode")
                val store = SharedPrefsKeyValueStore(context, SchemaKeys.PREFS_NAME)
                val date = selectedDateForCurrentWeek(store).format(DATE_KEY_FORMAT)
                if (mode != null &&
                    RoutineRepository.create(context).toggleMode(date, mode) != null
                )
                {
                    refreshInteractive(context)
                    rescheduleRemindersAsync(context)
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
            val activityIntent = Intent(context, WidgetActionActivity::class.java)
            activityIntent.putExtra("kind", kind)
            activityIntent.putExtra("date", date)
            activityIntent.putExtra("id", id)
            activityIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(activityIntent)
            return
        }

        val repo = RoutineRepository.create(context)
        when (kind)
        {
            "task" ->
            {
                repo.toggleDone(date, id)
                refreshInteractive(context)
                rescheduleRemindersAsync(context)
            }
            "group_done" ->
            {
                repo.toggleGroupDone(date, id)
                refreshInteractive(context)
                rescheduleRemindersAsync(context)
            }
            "group" ->
            {
                repo.toggleExpanded(date, id)
                refreshInteractive(context)
            }
        }
    }

    companion object
    {
        private val reminderExecutor: ExecutorService = Executors.newSingleThreadExecutor(
            {
                task ->
                Thread(task, "sadhana-reminder-rescheduler").apply(
                    {
                        isDaemon = true
                    },
                )
            },
        )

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

        fun refreshInteractive(context: Context)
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

        fun selectedWidgetDate(context: Context): String
        {
            val store = SharedPrefsKeyValueStore(context, SchemaKeys.PREFS_NAME)
            return selectedDateForCurrentWeek(store).format(DATE_KEY_FORMAT)
        }

        fun rescheduleRemindersAsync(context: Context)
        {
            val applicationContext = context.applicationContext
            reminderExecutor.execute(
                {
                    ReminderScheduler.rescheduleAll(applicationContext)
                },
            )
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

        private fun applyInteractiveState(
            context: Context,
            views: RemoteViews,
            repo: RoutineRepository,
            store: KeyValueStore,
        ): InteractiveWidgetState
        {
            val selected = selectedDateForCurrentWeek(store)
            val selectedKey = selected.format(DATE_KEY_FORMAT)
            val showAll = store.readString(SchemaKeys.KEY_WIDGET_SHOW_ALL).toBoolean()
            val theme = WidgetTheme.read(store.readString(SchemaKeys.KEY_THEME))
            val weekDays = WidgetWeekRange.daysFor(selected)
            val weekProgress = weekDays.map(
                {
                    day -> WidgetRowProjector.progress(repo, day.format(DATE_KEY_FORMAT))
                },
            )
            val selectedIndex = weekDays.indexOf(selected)
            val (done, total) = weekProgress[selectedIndex]
            val percentage = if (total == 0) 0 else done * 100 / total
            views.setTextViewText(
                R.id.widget_date,
                (
                    selected.format(DateTimeFormatter.ofPattern("EEE · d MMM", Locale.US)) +
                        " · ${repo.completedDayStreak(selected)}D"
                    ).uppercase(Locale.US),
            )
            views.setTextViewText(R.id.widget_progress, "$percentage%")
            views.setTextViewText(R.id.widget_progress_count, "$done OF $total")

            for (index in weekDays.indices)
            {
                val day = weekDays[index]
                val (dayDone, dayTotal) = weekProgress[index]
                views.setImageViewBitmap(
                    dayRingIds[index],
                    WidgetIconRenderer.weekDashBitmap(
                        context,
                        dayLetters[index],
                        dayDone,
                        dayTotal,
                        day == selected,
                        theme,
                    ),
                )
            }

            val remainingActive = !showAll
            val allActive = showAll
            views.setTextColor(
                R.id.widget_filter_remaining,
                if (remainingActive) theme.accent else theme.mutedText,
            )
            views.setTextColor(
                R.id.widget_filter_all,
                if (allActive) theme.accent else theme.mutedText,
            )
            views.setTextViewText(
                R.id.widget_filter_remaining,
                activeTabText("REMAINING", remainingActive),
            )
            views.setTextViewText(
                R.id.widget_filter_all,
                activeTabText("ALL", allActive),
            )

            val meta = repo.metaFor(selectedKey)
            setModePill(
                context,
                views,
                theme,
                "fasting",
                meta.fasting,
                R.id.widget_mode_fasting,
                R.id.widget_mode_fasting_label,
                R.id.widget_mode_fasting_icon,
                R.drawable.ic_vec_tulsi,
            )
            setModePill(
                context,
                views,
                theme,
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
                "contest",
                meta.contest,
                R.id.widget_mode_contest,
                R.id.widget_mode_contest_label,
                R.id.widget_mode_contest_icon,
                R.drawable.ic_vec_trophy,
            )
            return InteractiveWidgetState(
                theme,
                weekDays,
            )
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
            val state = applyInteractiveState(context, views, repo, store)
            val theme = state.theme
            val weekDays = state.weekDays
            val motivationSlide = try
            {
                MotivationNoteStore(store, context.filesDir).currentSlide(LocalDateTime.now())
            }
            catch (error: IOException)
            {
                Log.e(TAG, "Could not read ${MotivationNoteStore.NOTES_FILE_NAME}", error)
                null
            }
            views.setTextViewText(
                R.id.widget_motivation_text,
                motivationSlide?.let(
                    {
                        slide -> styledMotivationText(slide, theme)
                    },
                ) ?: "",
            )
            views.setTextColor(R.id.widget_motivation_text, theme.mutedText)
            views.setViewVisibility(
                R.id.widget_motivation_text,
                if (motivationSlide == null) android.view.View.GONE else
                {
                    android.view.View.VISIBLE
                },
            )
            views.setImageViewBitmap(
                R.id.widget_title,
                WidgetIconRenderer.renderTitleBitmap(context, "Sadhana", theme.text, 20f),
            )
            views.setInt(
                R.id.widget_header_divider,
                "setBackgroundColor",
                ColorUtils.setAlphaComponent(theme.mutedText, 28),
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
            views.setTextColor(R.id.widget_date, theme.mutedText)
            views.setTextColor(R.id.widget_progress, theme.accent)
            views.setTextColor(R.id.widget_progress_count, theme.mutedText)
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

            for (index in weekDays.indices)
            {
                val day = weekDays[index]
                val dayKey = day.format(DATE_KEY_FORMAT)
                val tileId = dayTileIds[index]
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

            val remainingIntent = filterIntent(context, false)
            val allIntent = filterIntent(context, true)
            views.setOnClickPendingIntent(R.id.widget_filter_remaining, remainingIntent)
            views.setOnClickPendingIntent(R.id.widget_filter_all, allIntent)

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
                views.setOnClickPendingIntent(R.id.widget_title, open)
                views.setOnClickPendingIntent(R.id.widget_progress, open)
            }

            val addIntent = Intent(context, WidgetActionActivity::class.java)
            addIntent.action = SchemaKeys.ACTION_ADD
            addIntent.putExtra("kind", "add")
            addIntent.data = Uri.parse("sadhana://widget/add")
            val add = PendingIntent.getActivity(
                context,
                4,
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
                ColorUtils.setAlphaComponent(theme.mutedText, 92)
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
            views.setInt(
                pillId,
                "setBackgroundResource",
                if (enabled) R.drawable.widget_filter_pill else R.drawable.widget_mode_outline,
            )
            setPillBackground(views, pillId, background)
            val intent = Intent(context, RoutineWidgetProvider::class.java)
            intent.action = SchemaKeys.ACTION_TOGGLE_MODE
            intent.putExtra("mode", mode)
            intent.data = Uri.parse("sadhana://widget/mode/$mode")
            val pending = PendingIntent.getBroadcast(
                context,
                mode.hashCode(),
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
            return if (ColorUtils.calculateLuminance(background) > 0.62)
            {
                Color.rgb(17, 24, 39)
            }
            else
            {
                Color.WHITE
            }
        }

        private fun styledMotivationText(
            slide: MotivationSlide,
            theme: WidgetTheme,
        ): CharSequence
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
            val styled = SpannableString(formattedText)
            val headerLength = header?.length ?: 0
            if (headerLength > 0 && header != null)
            {
                styled.setSpan(
                    ForegroundColorSpan(theme.accent),
                    0,
                    headerLength,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
                styled.setSpan(
                    StyleSpan(Typeface.BOLD),
                    0,
                    headerLength,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
                styled.setSpan(
                    RelativeSizeSpan(0.85f),
                    0,
                    headerLength,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
                styled.setSpan(
                    RelativeSizeSpan(0.35f),
                    headerLength + 1,
                    headerLength + 2,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
            val quoteStart = if (headerLength > 0) headerLength + 2 else 0
            if (quoteStart < styled.length)
            {
                styled.setSpan(
                    ForegroundColorSpan(theme.mutedText),
                    quoteStart,
                    styled.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
            return styled
        }

        internal fun selectedDateForCurrentWeek(
            store: KeyValueStore,
            today: LocalDate = LocalDate.now(),
        ): LocalDate
        {
            val todayKey = today.format(DATE_KEY_FORMAT)
            val lastToday = store.readString(SchemaKeys.KEY_WIDGET_LAST_TODAY)
            if (lastToday != todayKey)
            {
                store.writeString(SchemaKeys.KEY_WIDGET_LAST_TODAY, todayKey)
                store.writeString(SchemaKeys.KEY_WIDGET_DATE, todayKey)
                return today
            }

            val currentWeekStart = WidgetWeekRange.start(today)
            val rawSelection = store.readString(SchemaKeys.KEY_WIDGET_DATE)
            val savedSelection = if (InputSanitizer.isValidDateKey(rawSelection) &&
                rawSelection != null
            )
            {
                LocalDate.parse(rawSelection, DATE_KEY_FORMAT)
            }
            else
            {
                today
            }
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
            if (store.readString(SchemaKeys.KEY_WIDGET_DATE) != selectedKey)
            {
                store.writeString(SchemaKeys.KEY_WIDGET_DATE, selectedKey)
            }
            return selected
        }

        private fun activeTabText(value: String, active: Boolean): CharSequence
        {
            if (!active)
            {
                return value
            }
            val styled = SpannableString(value)
            styled.setSpan(
                StyleSpan(Typeface.BOLD),
                0,
                value.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            return styled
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

        private val DATE_KEY_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
        private val dayLetters = arrayOf("S", "M", "T", "W", "T", "F", "S")
        private const val TAG = "RoutineWidgetProvider"
        private val dayRingIds = intArrayOf(
            R.id.widget_day_dash_0,
            R.id.widget_day_dash_1,
            R.id.widget_day_dash_2,
            R.id.widget_day_dash_3,
            R.id.widget_day_dash_4,
            R.id.widget_day_dash_5,
            R.id.widget_day_dash_6,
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
