class StorageKeys
{
  static const String prefsName = 'HomeWidgetPreferences';
  static const String done = 'done';
  static const String meta = 'meta';
  static const String custom = 'custom';
  static const String expanded = 'expanded';
  static const String reminders = 'reminders';
  static const String plan = 'plan';
  static const String theme = 'theme';
  static const String widgetSelectedDate = 'widgetDate';
  static const String widgetShowAll = 'widgetShowAll';
  static const String offPrefix = 'off:';
  static const String widgetProvider =
      'com.vinay.routine.weekly_routine_widget.RoutineWidgetProvider';
  static const String nativeChannel = 'routine/native';
  static const String methodReschedule = 'rescheduleReminders';
  static const String methodRequestPermissions = 'requestPermissions';
  static const String methodPickGalleryPhoto = 'pickGalleryPhoto';
  static const String methodDeleteGalleryPhoto = 'deleteGalleryPhoto';
  static const int maxTitleLength = 120;
}

class ReminderSetting
{
  final String time;
  final bool enabled;

  const ReminderSetting(this.time, {required this.enabled});

  @override
  bool operator ==(Object other)
  {
    if (identical(this, other))
    {
      return true;
    }
    return other is ReminderSetting &&
        other.time == time &&
        other.enabled == enabled;
  }

  @override
  int get hashCode => Object.hash(time, enabled);
}

class ReminderCodec
{
  static ReminderSetting? parse(String? raw)
  {
    if (raw == null || raw.isEmpty)
    {
      return null;
    }
    var enabled = true;
    var timePart = raw;
    if (raw.startsWith(StorageKeys.offPrefix))
    {
      enabled = false;
      timePart = raw.substring(StorageKeys.offPrefix.length);
    }
    if (!isValidTime(timePart))
    {
      return null;
    }
    return ReminderSetting(timePart, enabled: enabled);
  }

  static String? encode(String hhmm, {required bool enabled})
  {
    if (!isValidTime(hhmm))
    {
      return null;
    }
    if (enabled)
    {
      return hhmm;
    }
    return '${StorageKeys.offPrefix}$hhmm';
  }

  static bool isValidTime(String value)
  {
    if (value.length != 5 || value.codeUnitAt(2) != 58)
    {
      return false;
    }
    final hour = int.tryParse(value.substring(0, 2));
    final minute = int.tryParse(value.substring(3, 5));
    if (hour == null || minute == null)
    {
      return false;
    }
    return hour >= 0 && hour <= 23 && minute >= 0 && minute <= 59;
  }

  static String formatTime(int hour, int minute)
  {
    final safeHour = hour.clamp(0, 23);
    final safeMinute = minute.clamp(0, 59);
    final hh = safeHour.toString().padLeft(2, '0');
    final mm = safeMinute.toString().padLeft(2, '0');
    return '$hh:$mm';
  }
}

String formatDateKey(DateTime date)
{
  final y = date.year.toString().padLeft(4, '0');
  final m = date.month.toString().padLeft(2, '0');
  final d = date.day.toString().padLeft(2, '0');
  return '$y-$m-$d';
}

bool isValidDateKey(String key)
{
  if (key.length != 10 ||
      key.codeUnitAt(4) != 45 ||
      key.codeUnitAt(7) != 45)
  {
    return false;
  }
  final y = int.tryParse(key.substring(0, 4));
  final m = int.tryParse(key.substring(5, 7));
  final d = int.tryParse(key.substring(8, 10));
  if (y == null || m == null || d == null)
  {
    return false;
  }
  if (y < 2000 || y > 2100 || m < 1 || m > 12 || d < 1 || d > 31)
  {
    return false;
  }
  final parsed = DateTime(y, m, d);
  return parsed.year == y && parsed.month == m && parsed.day == d;
}

String? sanitizeTitle(String raw)
{
  final cleaned = raw.replaceAll(RegExp(r'[\x00-\x1F\x7F]'), '').trim();
  if (cleaned.isEmpty)
  {
    return null;
  }
  if (cleaned.length > StorageKeys.maxTitleLength)
  {
    return cleaned.substring(0, StorageKeys.maxTitleLength).trimRight();
  }
  return cleaned;
}
