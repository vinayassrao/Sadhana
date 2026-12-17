# Sadhana

Sadhana is a native Kotlin Android routine app centered on a resizable home-screen widget. The app keeps the routine checklist, reminders, and widget theme studio available on-device.

## Features

- Sunday–Saturday progress rings, Remaining/All task filtering, expandable task groups, and direct Fasting, Sankashti, and Contest toggles.
- Per-task reminders with exact-alarm scheduling, reboot recovery, and a notification Mark Done action.
- Eleven curated light and dark themes, plus a gallery-photo theme with configurable scrim contrast and glass blur.
- Existing routine data remains in the `HomeWidgetPreferences` store using the established `done`, `meta`, `custom`, `expanded`, `reminders`, `plan`, `theme`, `widgetDate`, and `widgetShowAll` keys.

## Build and test

Install JDK 17 and Android SDK platform 35, then run from the `android` directory:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

From the project root, run the source-style and APK checks:

```powershell
python tool/style_audit.py
python tool/apk_smoke_check.py
```

The debug APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`.
