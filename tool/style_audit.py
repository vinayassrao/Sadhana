import pathlib
import re
import sys


ROOT = pathlib.Path(__file__).resolve().parent.parent

NUMBERED_COMMENT_RE = re.compile(r"^\s*//\s*(?:step\s*)?\d+[\.\)\:]", re.IGNORECASE)
BANNER_COMMENT_RE = re.compile(r"^\s*//\s*[-=*_]{3,}")
DOC_COMMENT_RE = re.compile(r"^\s*(?:///|/\*\*)")
SINGLE_LINE_FLOW_RE = re.compile(
    r"\b(?:if|else|for|while|switch|when|try|catch|finally)\b.*\{.*\}"
)
DART_POSTFIX_BANG_RE = re.compile(r"([A-Za-z0-9_]+|\)|\])!(?!=)")


def strip_strings_and_line_comment(line: str) -> tuple[str, str | None]:
    out = []
    i = 0
    n = len(line)
    in_single = False
    in_double = False
    while i < n:
        ch = line[i]
        nxt = line[i + 1] if i + 1 < n else ""
        if not in_single and not in_double:
            if ch == "/" and nxt == "/":
                return "".join(out), line[i:]
            if ch == "'":
                in_single = True
                out.append("''")
                i += 1
                continue
            if ch == '"':
                in_double = True
                out.append('""')
                i += 1
                continue
            out.append(ch)
            i += 1
        elif in_single:
            if ch == "\\":
                i += 2
                continue
            if ch == "'":
                in_single = False
            i += 1
        elif in_double:
            if ch == "\\":
                i += 2
                continue
            if ch == '"':
                in_double = False
            i += 1
    return "".join(out), None


def audit_file(path: pathlib.Path, is_prod: bool) -> list[str]:
    errors: list[str] = []
    is_kotlin = path.suffix == ".kt"
    lines = path.read_text(encoding="utf-8").splitlines()

    for idx, raw in enumerate(lines, start=1):
        loc = f"{path.relative_to(ROOT)}:{idx}"

        if DOC_COMMENT_RE.match(raw):
            errors.append(f"{loc}: doc comment boilerplate forbidden")
        if NUMBERED_COMMENT_RE.match(raw):
            errors.append(f"{loc}: numbered step comment forbidden")
        if BANNER_COMMENT_RE.match(raw):
            errors.append(f"{loc}: decorative banner comment forbidden")

        code, comment = strip_strings_and_line_comment(raw)
        if comment is not None and "!" in comment:
            errors.append(f"{loc}: exclamation mark in comment forbidden")

        stripped = code.strip()
        if not stripped:
            continue

        # Trailing '{' at end of a statement line is K&R style and forbidden
        if stripped.endswith("{") and stripped != "{":
            errors.append(f"{loc}: K&R trailing opening brace forbidden: {raw.strip()}")

        if SINGLE_LINE_FLOW_RE.search(stripped):
            errors.append(f"{loc}: single-line control-flow brace block forbidden")

        if is_kotlin and "{" in stripped and stripped != "{":
            errors.append(f"{loc}: Kotlin brace must be on its own Allman line: {raw.strip()}")

        if is_prod:
            if is_kotlin and "!!" in stripped:
                errors.append(f"{loc}: Kotlin '!!' non-null assertion forbidden")
            if not is_kotlin:
                for match in DART_POSTFIX_BANG_RE.finditer(stripped):
                    if match.group(1) != "is":
                        errors.append(f"{loc}: Dart postfix '!' force-unwrap forbidden")
                        break

    return errors


def main() -> int:
    targets: list[tuple[pathlib.Path, bool]] = []
    for p in sorted((ROOT / "lib").rglob("*.dart")):
        targets.append((p, True))
    for p in sorted((ROOT / "test").rglob("*.dart")):
        targets.append((p, False))
    kt_root = ROOT / "android" / "app" / "src" / "main" / "kotlin"
    for p in sorted(kt_root.rglob("*.kt")):
        targets.append((p, True))

    if not targets:
        print("ERROR: no source files found to audit", file=sys.stderr)
        return 1

    all_errors: list[str] = []
    for path, is_prod in targets:
        all_errors.extend(audit_file(path, is_prod))

    if all_errors:
        for err in all_errors:
            print(err, file=sys.stderr)
        print(f"\nFAILED: {len(all_errors)} style/safety violation(s) found.", file=sys.stderr)
        return 1

    print(f"OK: audited {len(targets)} source files — 0 Allman, panic, or comment violations.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
