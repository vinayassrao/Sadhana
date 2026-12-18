import pathlib
import sys
import xml.etree.ElementTree as ET
import zipfile


ROOT = pathlib.Path(__file__).resolve().parent.parent
APK_PATH = (
    ROOT
    / "android"
    / "app"
    / "build"
    / "outputs"
    / "apk"
    / "debug"
    / "app-debug.apk"
)
LAYOUT_PATH = ROOT / "android" / "app" / "src" / "main" / "res" / "layout"

REMOTE_VIEW_TAGS = {
    "FrameLayout",
    "LinearLayout",
    "RelativeLayout",
    "GridLayout",
    "ImageView",
    "TextView",
    "Button",
    "ImageButton",
    "ProgressBar",
    "ListView",
    "GridView",
    "StackView",
    "ViewFlipper",
    "AdapterViewFlipper",
    "AnalogClock",
    "Chronometer",
    "ViewStub",
}

REQUIRED_ENTRIES = [
    "AndroidManifest.xml",
    "resources.arsc",
    "classes.dex",
]

REQUIRED_ARSC_RESOURCES = [
    b"widget_routine",
    b"widget_row",
    b"widget_bg",
    b"routine_widget_info",
    b"widget_preview_logo",
    b"ic_vec_lotus",
    b"ic_vec_diya",
    b"ic_vec_runner",
    b"ic_vec_temple",
    b"ic_vec_laptop",
    b"ic_vec_dumbbell",
    b"ic_vec_book",
    b"ic_vec_trophy",
    b"ic_vec_terminal",
    b"ic_vec_journal",
    b"ic_vec_game",
    b"ic_vec_tulsi",
    b"ic_vec_palette",
    b"ic_vec_spark",
]

REQUIRED_DEX_SYMBOLS = [
    b"RoutineWidgetProvider;",
    b"RoutineWidgetService;",
    b"WidgetActionActivity;",
    b"ReminderReceiver;",
    b"BootReceiver;",
    b"MainActivity;",
    b"WidgetPreviewView;",
    b"WidgetIconRenderer;",
    b"RoutineSchedule;",
    b"ThemeCatalog;",
    b"WidgetTheme;",
    b"HomeWidgetPreferences",
    b"routine_alarms",
    b"blurRadius",
]

FORBIDDEN_ENTRIES = (
    "libflutter.so",
    "libapp.so",
    "flutter_assets/",
)


def check_remote_view_layouts() -> bool:
    for layout_path in sorted(LAYOUT_PATH.glob("widget_*.xml")):
        try:
            root = ET.parse(layout_path).getroot()
        except ET.ParseError as error:
            print(f"ERROR: invalid widget layout {layout_path}: {error}", file=sys.stderr)
            return False
        for element in root.iter():
            tag = element.tag.rsplit("}", 1)[-1]
            if tag not in REMOTE_VIEW_TAGS:
                relative_path = layout_path.relative_to(ROOT)
                print(
                    f"ERROR: unsupported @RemoteView tag <{tag}> in {relative_path}",
                    file=sys.stderr,
                )
                return False
    return True


def main() -> int:
    if not check_remote_view_layouts():
        return 1

    if not APK_PATH.is_file():
        print(f"ERROR: APK not found at {APK_PATH}", file=sys.stderr)
        return 1

    size_mb = APK_PATH.stat().st_size / (1024 * 1024)
    if size_mb <= 0:
        print("ERROR: APK is empty", file=sys.stderr)
        return 1

    with zipfile.ZipFile(APK_PATH, "r") as zf:
        names = set(zf.namelist())
        for req in REQUIRED_ENTRIES:
            if req not in names:
                print(f"ERROR: missing APK entry {req}", file=sys.stderr)
                return 1

        for name in names:
            if any(forbidden in name for forbidden in FORBIDDEN_ENTRIES):
                print(f"ERROR: Flutter artifact remains in APK: {name}", file=sys.stderr)
                return 1

        arsc_blob = zf.read("resources.arsc")
        for res_name in REQUIRED_ARSC_RESOURCES:
            if res_name not in arsc_blob:
                print(
                    f"ERROR: resource {res_name!r} missing from resources.arsc",
                    file=sys.stderr,
                )
                return 1

        dex_files = [
            name for name in names if name.startswith("classes") and name.endswith(".dex")
        ]
        dex_blobs = [zf.read(name) for name in dex_files]

    for symbol in REQUIRED_DEX_SYMBOLS:
        if not any(symbol in blob for blob in dex_blobs):
            print(f"ERROR: symbol {symbol!r} missing from compiled DEX", file=sys.stderr)
            return 1

    print(
        f"OK: verified native {APK_PATH.name} ({size_mb:.1f} MB), "
        f"{len(REQUIRED_ARSC_RESOURCES)} AAPT2 resources, and "
        f"{len(REQUIRED_DEX_SYMBOLS)} compiled DEX symbols."
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
