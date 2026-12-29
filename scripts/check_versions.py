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
print(f"Version consistency check passed for {version}")
