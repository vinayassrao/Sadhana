# weekly_routine_widget

Personal daily routine checklist for Android with a home-screen widget.

- **Calendar-keyed daily plans (`lib/schedule.dart`):** Rebuilds each day's routine from its weekday, with per-date `Fasting`, `Sankashti`, and `Contest` toggles.
- **Custom tasks & expandable lists (`lib/ui/dialogs.dart`, `RoutineRepository.kt`):** Add single tasks or expandable item lists (e.g. groceries) from either the Flutter app or the home-screen widget's `＋` buttons.
- **Per-item alarm reminders (`ReminderScheduler.kt`, `ReminderReceiver.kt`, `lib/ui/task_card.dart`):** Pick a time and toggle alarms ON/OFF (`🔔 HH:mm` / `🔕 HH:mm`) on any row in the widget or app, with a `Mark Done` action on the alarm notification.
- **Single shared store (`lib/store.dart`, `RoutineRepository.kt`, `SchemaKeys.kt`):** Both Flutter and Android read/write `HomeWidgetPreferences`. Keep `lib/schema.dart` and `SchemaKeys.kt` in sync when changing JSON keys.

## Quality & Build Gates

Toolchain paths: Flutter `e:\Tools\flutter`, Android SDK `e:\Tools\android-sdk`, JDK 17 `e:\Tools\jdk17`.

```powershell
python tool/style_audit.py
e:\Tools\flutter\bin\flutter.bat analyze --fatal-infos --fatal-warnings
e:\Tools\flutter\bin\flutter.bat test
e:\Tools\flutter\bin\flutter.bat build apk --release
python tool/apk_smoke_check.py
```

Note: Do not run default K&R `dart format` — this repository enforces Allman brace formatting via `tool/style_audit.py`.
