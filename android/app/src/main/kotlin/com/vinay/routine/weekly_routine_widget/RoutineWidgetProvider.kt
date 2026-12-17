package com.vinay.routine.weekly_routine_widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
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
            val today = InputSanitizer.todayKey()
            val (done, total) = WidgetRowProjector.progress(repo, today)
            val maxBar = if (total == 0) 1 else total
            val allDone = total > 0 && done == total

            views.setTextViewText(
                R.id.widget_date,
                SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date()),
            )
            views.setTextViewText(
                R.id.widget_progress,
                if (allDone) "✓ $done / $total" else "$done / $total",
            )
            views.setTextColor(
                R.id.widget_progress,
                if (allDone) 0xFF34D399.toInt() else 0xFFA5B4FC.toInt(),
            )
            views.setProgressBar(R.id.widget_bar, maxBar, done, false)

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
            val add = PendingIntent.getActivity(
                context,
                4,
                addIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_add, add)

            manager.updateAppWidget(widgetId, views)
        }
    }
}
