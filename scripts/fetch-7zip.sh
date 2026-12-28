#!/usr/bin/env bash
# Download the official 7-Zip 26.06 binaries into src/main/resources/engine/.
#
# Usage:
#   scripts/fetch-7zip.sh            # Linux x64 + Windows x64 (default)
#   scripts/fetch-7zip.sh linux      # Linux x64 only (7zz)
#   scripts/fetch-7zip.sh windows    # Windows x64 only (7z.exe, 7z.dll)
#
# Binaries are verified against the official SHA-256 checksums below before use.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEST="$ROOT/src/main/resources/engine"
TARGET="${1:-all}"

LINUX_URL="https://github.com/ip7z/7zip/releases/download/26.06/7z2606-linux-x64.tar.xz"
LINUX_SHA="2b539cf067b2ad48e1baa5093dbaa8818b73542d1222a0ffde9dc5f2922ea62e"
WIN_URL="https://github.com/ip7z/7zip/releases/download/26.06/7z2606-x64.exe"
WIN_SHA="9b697f65ecc2d9b0152f5ee96d72dde522a7827690349d9307935dacf40f42ec"

case "$TARGET" in
  all|linux|windows) ;;
  *) echo "Usage: $0 [all|linux|windows]" >&2; exit 2 ;;
esac

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$DEST"

fetch() {
  echo "Downloading $1"
  curl -fsSL --retry 3 --retry-delay 2 -o "$2" "$1"
}

verify() {
  echo "$1  $2" | sha256sum -c -
}

# Linux archive is always downloaded: it provides 7zz (used by tests and Linux builds)
# and also serves as the extractor for the Windows installer when cross-fetching.
fetch "$LINUX_URL" "$TMP/linux.tar.xz"
verify "$LINUX_SHA" "$TMP/linux.tar.xz"
mkdir -p "$TMP/linux"
tar -xJf "$TMP/linux.tar.xz" -C "$TMP/linux"
echo "Extracted 7-Zip 26.06 for Linux x64"

if [[ "$TARGET" == "linux" || "$TARGET" == "all" ]]; then
  install -m 0755 "$TMP/linux/7zz" "$DEST/7zz"
  cp "$TMP/linux/License.txt" "$DEST/License.txt"
  echo "Installed: $DEST/7zz"
fi

if [[ "$TARGET" == "windows" || "$TARGET" == "all" ]]; then
  fetch "$WIN_URL" "$TMP/win.exe"
  verify "$WIN_SHA" "$TMP/win.exe"
  mkdir -p "$TMP/win"
  "$TMP/linux/7zz" x -y "-o$TMP/win" "$TMP/win.exe" >/dev/null
  cp "$TMP/win/7z.exe" "$DEST/7z.exe"
  cp "$TMP/win/7z.dll" "$DEST/7z.dll"
  cp "$TMP/win/License.txt" "$DEST/License.txt"
  echo "Installed: $DEST/7z.exe, $DEST/7z.dll"
fi

echo "7-Zip 26.06 is ready in $DEST"