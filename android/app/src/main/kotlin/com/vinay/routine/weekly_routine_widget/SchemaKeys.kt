package com.vinay.routine.weekly_routine_widget

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SchemaKeys
{
    const val PREFS_NAME = "HomeWidgetPreferences"
    const val REMINDER_STATE_PREFS = "reminder_state"
    const val KEY_SCHEDULED = "scheduled"

    const val KEY_DONE = "done"
    const val KEY_META = "meta"
    const val KEY_CUSTOM = "custom"
    const val KEY_EXPANDED = "expanded"
    const val KEY_REMINDERS = "reminders"
    const val KEY_PLAN = "plan"
    const val KEY_THEME = "theme"
    const val KEY_WIDGET_DATE = "widgetDate"
    const val KEY_WIDGET_LAST_TODAY = "widgetLastToday"
    const val KEY_WIDGET_SHOW_ALL = "widgetShowAll"

    const val OFF_PREFIX = "off:"
    const val ALARM_CHANNEL = "routine_alarms"

    const val ACTION_ADD = "com.vinay.routine.weekly_routine_widget.ADD"
    const val ACTION_OPEN_THEME = "com.vinay.routine.weekly_routine_widget.OPEN_THEME"
    const val ACTION_SELECT_DAY = "com.vinay.routine.weekly_routine_widget.SELECT_DAY"
    const val ACTION_TOGGLE_FILTER = "com.vinay.routine.weekly_routine_widget.TOGGLE_FILTER"
    const val ACTION_TOGGLE_MODE = "com.vinay.routine.weekly_routine_widget.TOGGLE_MODE"
    const val ACTION_WIDGET_ROW = "com.vinay.routine.weekly_routine_widget.WIDGET_ROW"
    const val ACTION_FIRE = "com.vinay.routine.weekly_routine_widget.ALARM_FIRE"
    const val ACTION_MARK_DONE = "com.vinay.routine.weekly_routine_widget.ALARM_DONE"

    const val MAX_TITLE_LENGTH = 120
}

data class ReminderSpec(
    val time: String,
    val enabled: Boolean,
)

object InputSanitizer
{
    fun todayKey(): String
    {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun isValidDateKey(value: String?): Boolean
    {
        if (value == null || value.length != 10)
        {
            return false
        }
        if (value[4] != '-' || value[7] != '-')
        {
            return false
        }
        val year = value.substring(0, 4).toIntOrNull()
        val month = value.substring(5, 7).toIntOrNull()
        val day = value.substring(8, 10).toIntOrNull()
        if (year == null || month == null || day == null)
        {
            return false
        }
        if (year !in 2000..2100 || month !in 1..12 || day !in 1..31)
        {
            return false
        }
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.isLenient = false
        return try
        {
            fmt.parse(value) != null
        }
        catch (_: Exception)
        {
            false
        }
    }

    fun sanitizeTitle(raw: String?): String?
    {
        if (raw == null)
        {
            return null
        }
        val sb = StringBuilder(raw.length)
        for (ch in raw)
        {
            if (ch.code >= 32 && ch.code != 127)
            {
                sb.append(ch)
            }
        }
        val trimmed = sb.toString().trim()
        if (trimmed.isEmpty())
        {
            return null
        }
        if (trimmed.length > SchemaKeys.MAX_TITLE_LENGTH)
        {
            return trimmed.substring(0, SchemaKeys.MAX_TITLE_LENGTH).trimEnd()
        }
        return trimmed
    }
}

object ReminderCodec
{
    fun isValidTime(value: String?): Boolean
    {
        if (value == null || value.length != 5 || value[2] != ':')
        {
            return false
        }
        val hour = value.substring(0, 2).toIntOrNull()
        val minute = value.substring(3, 5).toIntOrNull()
        if (hour == null || minute == null)
        {
            return false
        }
        return hour in 0..23 && minute in 0..59
    }

    fun parse(raw: String?): ReminderSpec?
    {
        if (raw.isNullOrEmpty())
        {
            return null
        }
        var enabled = true
        var timePart = raw
        if (raw.startsWith(SchemaKeys.OFF_PREFIX))
        {
            enabled = false
            timePart = raw.removePrefix(SchemaKeys.OFF_PREFIX)
        }
        if (!isValidTime(timePart))
        {
            return null
        }
        return ReminderSpec(timePart, enabled)
    }

    fun encode(hhmm: String, enabled: Boolean): String?
    {
        if (!isValidTime(hhmm))
        {
            return null
        }
        if (enabled)
        {
            return hhmm
        }
        return SchemaKeys.OFF_PREFIX + hhmm
    }

    fun formatTime(hour: Int, minute: Int): String
    {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        return String.format(Locale.US, "%02d:%02d", safeHour, safeMinute)
    }
}
