import pathlib
import sys
import zipfile


ROOT = pathlib.Path(__file__).resolve().parent.parent
APK_PATH = ROOT / "build" / "app" / "outputs" / "flutter-apk" / "app-release.apk"

REQUIRED_ENTRIES = [
    "AndroidManifest.xml",
    "resources.arsc",
    "lib/arm64-v8a/libapp.so",
]

REQUIRED_ARSC_RESOURCES = [
    b"widget_routine",
    b"widget_row",
    b"widget_bg",
    b"routine_widget_info",
]

REQUIRED_DEX_SYMBOLS = [
    b"RoutineWidgetProvider;",
    b"RoutineWidgetService;",
    b"WidgetActionActivity;",
    b"ReminderReceiver;",
    b"BootReceiver;",
    b"MainActivity;",
    b"HomeWidgetPreferences",
    b"routine_alarms",
    b"routine/native",
    b"ALARM_FIRE",
    b"ALARM_DONE",
]


def main() -> int:
    if not APK_PATH.is_file():
        print(f"ERROR: APK not found at {APK_PATH}", file=sys.stderr)
        return 1

    size_mb = APK_PATH.stat().st_size / (1024 * 1024)
    if size_mb < 5.0:
        print(f"ERROR: APK unexpectedly small ({size_mb:.2f} MB)", file=sys.stderr)
        return 1

    with zipfile.ZipFile(APK_PATH, "r") as zf:
        names = set(zf.namelist())
        for req in REQUIRED_ENTRIES:
            if req not in names:
                print(f"ERROR: missing APK entry {req}", file=sys.stderr)
                return 1

        arsc_blob = zf.read("resources.arsc")
        for res_name in REQUIRED_ARSC_RESOURCES:
            if res_name not in arsc_blob:
                print(f"ERROR: resource {res_name!r} missing from resources.arsc", file=sys.stderr)
                return 1

        dex_files = [n for n in names if n.startswith("classes") and n.endswith(".dex")]
        if not dex_files:
            print("ERROR: no classes*.dex found in APK", file=sys.stderr)
            return 1

        dex_blobs = [zf.read(n) for n in dex_files]

    for sym in REQUIRED_DEX_SYMBOLS:
        if not any(sym in blob for blob in dex_blobs):
            print(f"ERROR: symbol {sym!r} missing from compiled DEX", file=sys.stderr)
            return 1

    print(
        f"OK: verified {APK_PATH.name} ({size_mb:.1f} MB), "
        f"{len(REQUIRED_ARSC_RESOURCES)} AAPT2 resources, and "
        f"{len(REQUIRED_DEX_SYMBOLS)} compiled DEX symbols."
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
