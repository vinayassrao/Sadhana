package com.vinay.routine.weekly_routine_widget

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.media.AudioAttributes
import android.media.RingtoneManager

class ReminderReceiver : BroadcastReceiver()
{
    override fun onReceive(context: Context, intent: Intent)
    {
        val date = intent.getStringExtra("date") ?: return
        val id = intent.getStringExtra("id") ?: return
        if (!InputSanitizer.isValidDateKey(date) || id.isEmpty())
        {
            return
        }

        val service = context.getSystemService(Context.NOTIFICATION_SERVICE)
        if (service !is NotificationManager)
        {
            return
        }

        val repo = RoutineRepository.create(context)
        val notifId = "$date|$id".hashCode()

        if (intent.action == SchemaKeys.ACTION_MARK_DONE)
        {
            repo.markDone(date, id)
            service.cancel(notifId)
            RoutineWidgetProvider.refreshInteractive(context)
            RoutineWidgetProvider.rescheduleRemindersAsync(context)
            return
        }

        if (repo.isItemComplete(date, id))
        {
            return
        }
        val title = repo.titleFor(date, id) ?: "Routine reminder"

        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val channel = NotificationChannel(
            SchemaKeys.ALARM_CHANNEL,
            "Routine Alarms",
            NotificationManager.IMPORTANCE_HIGH,
        )
        channel.enableVibration(true)
        if (sound != null)
        {
            channel.setSound(sound, attrs)
        }
        service.createNotificationChannel(channel)

        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        var openIntent: PendingIntent? = null
        if (launch != null)
        {
            openIntent = PendingIntent.getActivity(
                context,
                3,
                launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val doneBroadcast = Intent(context, ReminderReceiver::class.java)
        doneBroadcast.action = SchemaKeys.ACTION_MARK_DONE
        doneBroadcast.data = Uri.parse("sadhana://done/$date/$id")
        doneBroadcast.putExtra("date", date)
        doneBroadcast.putExtra("id", id)
        val markDoneIntent = PendingIntent.getBroadcast(
            context,
            notifId,
            doneBroadcast,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val spec = repo.reminderFor(date, id)
        val bodyText = if (spec != null)
        {
            "Scheduled for ${spec.time}"
        }
        else
        {
            "Time to complete this item"
        }

        val action = Notification.Action.Builder(null, "Mark Done", markDoneIntent).build()
        val builder = Notification.Builder(context, SchemaKeys.ALARM_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(bodyText)
            .setCategory(Notification.CATEGORY_ALARM)
            .setAutoCancel(true)
            .addAction(action)
        if (openIntent != null)
        {
            builder.setContentIntent(openIntent)
        }

        service.notify(notifId, builder.build())
    }
}

class BootReceiver : BroadcastReceiver()
{
    override fun onReceive(context: Context, intent: Intent)
    {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        )
        {
            ReminderScheduler.rescheduleAll(context)
            RoutineWidgetProvider.refreshAll(context)
        }
    }
}
