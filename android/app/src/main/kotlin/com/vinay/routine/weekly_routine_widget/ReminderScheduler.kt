package com.vinay.routine.weekly_routine_widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Locale

object ReminderScheduler
{
    private fun buildTriggerIntent(context: Context, date: String, id: String): PendingIntent
    {
        val intent = Intent(context, ReminderReceiver::class.java)
        intent.action = SchemaKeys.ACTION_FIRE
        intent.data = Uri.parse("sadhana://alarm/$date/$id")
        intent.putExtra("date", date)
        intent.putExtra("id", id)
        return PendingIntent.getBroadcast(
            context,
            "$date|$id".hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun rescheduleAll(context: Context)
    {
        val repo = RoutineRepository.create(context)
        val stateStore = SharedPrefsKeyValueStore(context, SchemaKeys.REMINDER_STATE_PREFS)
        rescheduleWith(context, repo, stateStore)
    }

    fun rescheduleWith(
        context: Context,
        repo: RoutineRepository,
        stateStore: KeyValueStore,
    )
    {
        val previouslyScheduled = stateStore.readStringSet(SchemaKeys.KEY_SCHEDULED)
        val reminders = repo.allReminders()
        if (previouslyScheduled.isEmpty() && reminders.length() == 0)
        {
            return
        }

        val service = context.getSystemService(Context.ALARM_SERVICE)
        if (service !is AlarmManager)
        {
            return
        }

        for (key in previouslyScheduled)
        {
            val parts = key.split("|", limit = 2)
            if (parts.size == 2)
            {
                service.cancel(buildTriggerIntent(context, parts[0], parts[1]))
            }
        }

        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        fmt.isLenient = false
        val now = System.currentTimeMillis()
        val scheduled = LinkedHashSet<String>()
        val canExact = Build.VERSION.SDK_INT < 31 || service.canScheduleExactAlarms()

        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        var showIntent: PendingIntent? = null
        if (launch != null)
        {
            showIntent = PendingIntent.getActivity(
                context,
                2,
                launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        for (date in reminders.keys())
        {
            if (!InputSanitizer.isValidDateKey(date))
            {
                continue
            }
            val day = reminders.optJSONObject(date) ?: continue
            for (id in day.keys())
            {
                val parsed = ReminderCodec.parse(day.optString(id)) ?: continue
                if (!parsed.enabled || repo.isItemComplete(date, id))
                {
                    continue
                }
                val triggerAt = try
                {
                    fmt.parse("$date ${parsed.time}")?.time
                }
                catch (_: Exception)
                {
                    null
                }
                if (triggerAt == null || triggerAt <= now)
                {
                    continue
                }

                val trigger = buildTriggerIntent(context, date, id)
                if (canExact)
                {
                    service.setAlarmClock(
                        AlarmManager.AlarmClockInfo(triggerAt, showIntent),
                        trigger,
                    )
                }
                else
                {
                    service.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAt,
                        trigger,
                    )
                }
                scheduled.add("$date|$id")
            }
        }

        stateStore.writeStringSet(SchemaKeys.KEY_SCHEDULED, scheduled)
    }
}
