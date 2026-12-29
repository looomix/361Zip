#!/usr/bin/env python3
"""Fail CI when release version constants drift."""
from pathlib import Path
import re
import sys

root = Path(__file__).resolve().parents[1]
version = "1.1.3"

checks = {
    "build.gradle.kts": [
        rf'^version = "{re.escape(version)}"$',
        rf'packageVersion = "{re.escape(version)}"',
    ],
    ".github/workflows/build.yml": [
        rf'APP_VERSION: "{re.escape(version)}"',
    ],
    "src/main/kotlin/com/looomix/zip361/ui/AppState.kt": [
        rf'const val APP_VERSION = "{re.escape(version)}"',
    ],
    "installer/361Zip.iss": [
        rf'#define AppVersion "{re.escape(version)}"',
        rf'OutputBaseFilename=361Zip-\{{#AppVersion\}}-windows-x64-setup',
    ],
}

failed = False
for rel, patterns in checks.items():
    text = (root / rel).read_text(encoding="utf-8")
    for pattern in patterns:
        if not re.search(pattern, text, re.MULTILINE):
            print(f"::error file={rel}::missing pattern {pattern}")
            failed = True

changelog = (root / "CHANGELOG.md").read_text(encoding="utf-8")
if f"## [{version}]" not in changelog and f"## v{version}" not in changelog and f"## {version}" not in changelog:
    print(f"::error file=CHANGELOG.md::missing {version} entry")
    failed = True

if failed:
    sys.exit(1)
# Keep the Windows installer file association tables in sync with the app's format list.
formats_text = (root / "src/main/kotlin/com/looomix/zip361/core/Formats.kt").read_text(encoding="utf-8")
iss_text = (root / "installer/361Zip.iss").read_text(encoding="utf-8")
gradle_text = (root / "build.gradle.kts").read_text(encoding="utf-8")

fmt_exts = re.findall(r'"([a-z0-9]+)"', re.search(r'private val archiveExtensions = setOf\((.*?)\)', formats_text, re.S).group(1))
iss_exts = re.findall(r"ArchiveExts\[\d+\] := '([a-z0-9]+)';", iss_text)
gradle_exts = re.findall(r'"([a-z0-9]+)"', re.search(r'val archiveExtensions = listOf\((.*?)\)', gradle_text, re.S).group(1))
expected = set(fmt_exts)
if not expected:
    print("::error file=src/main/kotlin/com/looomix/zip361/core/Formats.kt::empty archiveExtensions list")
    failed = True
for rel, exts in [("installer/361Zip.iss", iss_exts), ("build.gradle.kts", gradle_exts)]:
    actual = set(exts)
    if actual != expected:
        missing = sorted(expected - actual)
        extra = sorted(actual - expected)
        print(f"::error file={rel}::file associations out of sync (missing={missing}, extra={extra})")
        failed = True
if len(iss_exts) != len(expected):
    print(f"::error file=installer/361Zip.iss::duplicate or missing ArchiveExts entries ({len(iss_exts)} != {len(expected)})")
    failed = True
if len(gradle_exts) != len(expected):
    print(f"::error file=build.gradle.kts::duplicate or missing archiveExtensions entries ({len(gradle_exts)} != {len(expected)})")
    failed = True

if failed:
    sys.exit(1)
print(f"Version and file-association consistency check passed for {version} ({len(expected)} archive formats)")
