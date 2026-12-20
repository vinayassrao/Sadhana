# Sadhana

A native Kotlin Android home-screen routine widget and Studio app for calm, consistent daily practice.

## Overview & Features (v2.0)

- **Home-Screen Widget (`4×7`, resizable)**
  - Sunday–Saturday progress dashes (`WidgetIconRenderer.weekDashBitmap`) and daily completion percentage/count.
  - `Remaining` / `All` task filter and expandable checklist groups.
  - One-off daily extra tasks (`c_*`) managed from the widget `+` dialog, with inline remove (`⊖`) button and themed confirmation.
  - Up to **4 pinned custom Day Modes** rendered dynamically with crisp tinted symbols.
- **Sadhana Studio (`Appearance` & `Routine` tabs)**
  - 31 curated light and dark themes plus custom gallery photo glass backdrop (scrim & blur sliders).
  - Full routine task editor, weekday selector, and custom **Day Modes** manager (`ModeEditorDialog`).
  - Searchable **250-symbol picker** (13 built-in vector drawables + 237 Lucide / Vedic 24×24 monoline vectors; Lucide attribution in `android/app/src/main/assets/THIRD_PARTY_LICENSES.txt`).
  - File-backed hourly motivation notes (`motivation_notes.txt`) with an in-app editor.
- **Reminders**
  - Per-task exact alarms with a themed analog clock picker (`ThemedTimePickerDialog`).
  - Reboot recovery (`BootReceiver`) and notification **Mark Done** action (`ReminderReceiver`).
- **Backup & Restore**
  - Versioned JSON export/import (`backupVersion = 1`) covering the routine template, completion history, custom tasks, reminders, theme, and `motivation_notes.txt`.

## Debug Build & Checks

- **Prerequisites:** JDK 17 and Android SDK platform 35.
- **Unit tests & debug APK** (from `android/`):
  ```powershell
  .\gradlew.bat testDebugUnitTest assembleDebug
  ```
- **Style audit & APK smoke check** (from repo root):
  ```powershell
  python tool/style_audit.py
  python tool/apk_smoke_check.py
  ```
- **Debug APK output:** `android/app/build/outputs/apk/debug/app-debug.apk`

## Signed Release Installer (One-Time Setup)

1. Generate a release keystore from the repo root (if `keytool` is not on `PATH`, use Android Studio's bundled `jbr\bin\keytool.exe`):
   ```powershell
   keytool -genkeypair -v -keystore android\sadhana-release.jks -alias sadhana -keyalg RSA -keysize 2048 -validity 10000
   ```
2. **Back up `android/sadhana-release.jks` and its passwords off-device.** You need the same keystore to install future updates in-place without losing data.
3. Create `android/key.properties`:
   ```properties
   storeFile=sadhana-release.jks
   storePassword=<your-store-password>
   keyAlias=sadhana
   keyPassword=<your-key-password>
   ```
   Both `android/sadhana-release.jks` and `android/key.properties` are gitignored and must never be committed.

## Building & Installing Future Updates

1. Bump `versionCode` (`+1`) and `versionName` in `android/app/build.gradle.kts`.
2. Run from the repo root:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\tool\build_release.ps1
   ```
   - Add `-SkipLint` if `lintVitalAnalyzeRelease` stalls downloading `androidLintTool`.
   - Add `-Install` to install over USB via `adb install -r`.
3. **Output path:** `dist/Sadhana-v<versionName>.apk` (upgrades in-place over previous signed release installs without losing data).

## Backup, Restore & Debug-to-Release Migration

In **Sadhana Studio → Routine → Backup & Restore**:
- **Export Backup** saves `sadhana-backup-YYYY-MM-DD.json` containing preferences, routine template, completion history, custom tasks, reminders, theme, and `motivation_notes.txt`.
- **Restore Backup** validates the JSON file, asks for confirmation, restores all saved state, and refreshes the widget and scheduled alarms.

**One-time switch from debug APK to signed release APK:**
1. Open the debug app and tap **Export Backup**.
2. Uninstall the debug APK (Android cannot upgrade across different signing keys).
3. Install the signed release APK (`dist/Sadhana-v<versionName>.apk`).
4. Open the release app and tap **Restore Backup**.

## Troubleshooting & Repo Conventions

- **Stale icon in OxygenOS / OnePlus widget picker:** Open `Settings → Wallpaper & style → Icons`, nudge the icon size or style slightly, tap **Apply**, then switch back.
- **Engineering rules:**
  - Strict Allman brace style across Kotlin files (`{` on its own line).
  - Zero Kotlin `!!` assertions, zero doc/banner/numbered comments, and zero `!` in comments.
  - `allWarningsAsErrors = true` in `android/app/build.gradle.kts`.
  - `@RemoteView`-only tags in widget XML (no `<View>` or `<Space>`).
  - Never use `partiallyUpdateAppWidget` with bitmaps.
  - Use plain `Dialog` with a transparent window (`UiThemeKit.createThemedDialog`) for rounded themed dialogs.
  - Preserve `HomeWidgetPreferences` keys in `SchemaKeys.kt` for backward compatibility.
