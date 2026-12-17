import 'dart:convert';

import 'package:flutter/foundation.dart';

import 'models.dart';
import 'ports.dart';
import 'schedule.dart';
import 'schema.dart';
import 'ui/themes.dart';

// Shares state via HomeWidgetPreferences so Dart and Kotlin read/write one source of truth
class RoutineStore
{
  final KeyValueGateway storage;
  final WidgetRefresher widgetRefresher;
  final AlarmGateway alarmGateway;
  final DateTime Function() clock;

  Map<String, Set<String>> done = <String, Set<String>>{};
  Map<String, DayMeta> meta = <String, DayMeta>{};
  Map<String, List<CustomEntry>> custom = <String, List<CustomEntry>>{};
  Set<String> expanded = <String>{};
  Map<String, Map<String, String>> reminders = <String, Map<String, String>>{};
  ThemeSettings themeSettings = ThemeSettings.initial();
  late final ValueNotifier<ThemeSettings> themeNotifier =
      ValueNotifier<ThemeSettings>(themeSettings);

  RoutineStore(
  {
    required this.storage,
    required this.widgetRefresher,
    required this.alarmGateway,
    DateTime Function()? clock,
  }) : clock = clock ?? DateTime.now;

  Future<Object?> _readDecoded(String key) async
  {
    final raw = await storage.readString(key);
    if (raw == null || raw.isEmpty)
    {
      return null;
    }
    try
    {
      return jsonDecode(raw);
    }
    on FormatException
    {
      return null;
    }
  }

  Future<void> load() async
  {
    final nextDone = <String, Set<String>>{};
    final rawDone = await _readDecoded(StorageKeys.done);
    if (rawDone is Map<String, dynamic>)
    {
      for (final entry in rawDone.entries)
      {
        if (!isValidDateKey(entry.key) || entry.value is! List)
        {
          continue;
        }
        final ids = <String>{};
        for (final item in entry.value as List)
        {
          if (item is String && item.isNotEmpty)
          {
            ids.add(item);
          }
        }
        if (ids.isNotEmpty)
        {
          nextDone[entry.key] = ids;
        }
      }
    }
    done = nextDone;

    final nextMeta = <String, DayMeta>{};
    final rawMeta = await _readDecoded(StorageKeys.meta);
    if (rawMeta is Map<String, dynamic>)
    {
      for (final entry in rawMeta.entries)
      {
        if (!isValidDateKey(entry.key))
        {
          continue;
        }
        final parsed = DayMeta.fromJson(entry.value);
        if (!parsed.isEmpty)
        {
          nextMeta[entry.key] = parsed;
        }
      }
    }
    meta = nextMeta;

    final nextCustom = <String, List<CustomEntry>>{};
    final rawCustom = await _readDecoded(StorageKeys.custom);
    if (rawCustom is Map<String, dynamic>)
    {
      for (final entry in rawCustom.entries)
      {
        if (!isValidDateKey(entry.key) || entry.value is! List)
        {
          continue;
        }
        final list = <CustomEntry>[];
        for (final item in entry.value as List)
        {
          final parsed = CustomEntry.fromJson(item);
          if (parsed != null)
          {
            list.add(parsed);
          }
        }
        if (list.isNotEmpty)
        {
          nextCustom[entry.key] = list;
        }
      }
    }
    custom = nextCustom;

    final nextExpanded = <String>{};
    final rawExpanded = await _readDecoded(StorageKeys.expanded);
    if (rawExpanded is List)
    {
      for (final item in rawExpanded)
      {
        if (item is String && item.contains('|'))
        {
          nextExpanded.add(item);
        }
      }
    }
    expanded = nextExpanded;

    final nextReminders = <String, Map<String, String>>{};
    final rawReminders = await _readDecoded(StorageKeys.reminders);
    if (rawReminders is Map<String, dynamic>)
    {
      for (final entry in rawReminders.entries)
      {
        if (!isValidDateKey(entry.key) || entry.value is! Map<String, dynamic>)
        {
          continue;
        }
        final dayMap = <String, String>{};
        for (final rem in (entry.value as Map<String, dynamic>).entries)
        {
          final val = rem.value;
          if (rem.key.isNotEmpty &&
              val is String &&
              ReminderCodec.parse(val) != null)
          {
            dayMap[rem.key] = val;
          }
        }
        if (dayMap.isNotEmpty)
        {
          nextReminders[entry.key] = dayMap;
        }
      }
    }
    reminders = nextReminders;

    final rawTheme = await _readDecoded(StorageKeys.theme);
    themeSettings = ThemeSettings.fromJson(rawTheme);
    themeNotifier.value = themeSettings;
  }

  DayMeta metaFor(DateTime date)
  {
    return meta.putIfAbsent(formatDateKey(date), DayMeta.new);
  }

  Set<String> doneFor(DateTime date)
  {
    return done.putIfAbsent(formatDateKey(date), () => <String>{});
  }

  List<CustomEntry> customFor(DateTime date)
  {
    return custom.putIfAbsent(formatDateKey(date), () => <CustomEntry>[]);
  }

  Map<String, String> remindersFor(DateTime date)
  {
    return reminders.putIfAbsent(
      formatDateKey(date),
      () => <String, String>{},
    );
  }

  DayMeta readMetaFor(DateTime date)
  {
    return meta[formatDateKey(date)] ?? DayMeta();
  }

  Set<String> readDoneFor(DateTime date)
  {
    return done[formatDateKey(date)] ?? const <String>{};
  }

  List<CustomEntry> readCustomFor(DateTime date)
  {
    return custom[formatDateKey(date)] ?? const <CustomEntry>[];
  }

  Map<String, String> readRemindersFor(DateTime date)
  {
    return reminders[formatDateKey(date)] ?? const <String, String>{};
  }

  List<PlanItem> planFor(DateTime date)
  {
    final key = formatDateKey(date);
    final dayMeta = meta[key] ?? DayMeta();
    final dayCustom = custom[key] ?? const <CustomEntry>[];
    return buildPlan(date, dayMeta, dayCustom);
  }

  Future<void> save() async
  {
    done.removeWhere((_, v) => v.isEmpty);
    custom.removeWhere((_, v) => v.isEmpty);
    reminders.removeWhere((_, v) => v.isEmpty);
    meta.removeWhere((_, v) => v.isEmpty);

    final encodedDone = jsonEncode(
      done.map((k, v) => MapEntry<String, List<String>>(k, v.toList())),
    );
    final encodedMeta = jsonEncode(
      meta.map((k, v) => MapEntry<String, Map<String, dynamic>>(k, v.toJson())),
    );
    final encodedCustom = jsonEncode(
      custom.map(
        (k, v) => MapEntry<String, List<Map<String, dynamic>>>(
          k,
          v.map((c) => c.toJson()).toList(),
        ),
      ),
    );
    final encodedExpanded = jsonEncode(expanded.toList());
    final encodedReminders = jsonEncode(reminders);
    final encodedTheme = jsonEncode(themeSettings.toJson());

    await storage.writeString(StorageKeys.done, encodedDone);
    await storage.writeString(StorageKeys.meta, encodedMeta);
    await storage.writeString(StorageKeys.custom, encodedCustom);
    await storage.writeString(StorageKeys.expanded, encodedExpanded);
    await storage.writeString(StorageKeys.reminders, encodedReminders);
    await storage.writeString(StorageKeys.theme, encodedTheme);
    await _writePlanCache();
    await widgetRefresher.refreshWidget();
    await alarmGateway.rescheduleReminders();
  }

  Future<void> refreshPlanCacheAndWidget() async
  {
    await _writePlanCache();
    await widgetRefresher.refreshWidget();
  }

  Future<void> updateThemeSettings(ThemeSettings settings) async
  {
    themeSettings = settings;
    themeNotifier.value = settings;
    await storage.writeString(
      StorageKeys.theme,
      jsonEncode(settings.toJson()),
    );
    await widgetRefresher.refreshWidget();
  }

  void previewThemeSettings(ThemeSettings settings)
  {
    themeSettings = settings;
    themeNotifier.value = settings;
  }

  // Pre-renders 31 days of plans because the Android widget runs without a Dart isolate
  Future<void> _writePlanCache() async
  {
    final now = clock();
    final planMap = <String, List<Map<String, dynamic>>>{};
    for (var offset = -1; offset < 30; offset++)
    {
      final day = DateTime(now.year, now.month, now.day + offset);
      planMap[formatDateKey(day)] =
          planFor(day).map((p) => p.toJson()).toList();
    }
    await storage.writeString(StorageKeys.plan, jsonEncode(planMap));
  }
}
