#!/usr/bin/env bash
# Builds the single clean Windows download package into downloads/.
# Defender-friendly: no self-extracting .exe, just a verified .bat + signed JRE + game JAR.
set -euo pipefail
cd "$(dirname "$0")"
VERSION="1.4.0-alpha"
CACHE="build-cache"
OUT="downloads"
mkdir -p "$CACHE" "$OUT"

if [ -f dist-build/jre.zip ] && [ ! -f "$CACHE/jre.zip" ]; then
  mv dist-build/jre.zip "$CACHE/jre.zip"
fi
if [ ! -f "$CACHE/jre.zip" ]; then
  echo "Missing cached Windows JRE at $CACHE/jre.zip" >&2
  exit 1
fi

./build.sh
jar --create --file "$CACHE/OpenWorld.jar" --main-class openworld.Main -C build .
JAR_HASH="$(sha256sum "$CACHE/OpenWorld.jar" | cut -d' ' -f1)"

STAGE="$CACHE/stage-v$VERSION"
rm -rf "$STAGE"
mkdir -p "$STAGE"
python3 - "$CACHE/jre.zip" "$STAGE" <<'PY'
import os, sys, zipfile
z = zipfile.ZipFile(sys.argv[1])
top = z.namelist()[0].split('/')[0]
z.extractall(sys.argv[2])
os.rename(os.path.join(sys.argv[2], top), os.path.join(sys.argv[2], 'jre'))
PY
cp "$CACHE/OpenWorld.jar" "$STAGE/OpenWorld.jar"
cp assets/openworld.ico "$STAGE/OpenWorld.ico"

cat > "$STAGE/Play OpenWorld.bat" <<BAT
@echo off
setlocal
cd /d "%~dp0"
set "EXPECTED=$JAR_HASH"
if not exist "jre\\bin\\javaw.exe" (
  echo Bundled Java runtime not found. Extract the entire ZIP folder first.
  pause
  exit /b 1
)
if not exist "OpenWorld.jar" (
  echo OpenWorld.jar not found. Extract the entire ZIP folder first.
  pause
  exit /b 1
)
for /f "skip=1 tokens=*" %%H in ('certutil -hashfile "OpenWorld.jar" SHA256') do (
  if not defined ACTUAL set "ACTUAL=%%H"
)
if /i not "%ACTUAL%"=="%EXPECTED%" (
  echo.
  echo [SECURITY] OpenWorld.jar failed its SHA-256 integrity check.
  echo The game files appear modified or damaged. Please re-extract the ZIP.
  echo.
  pause
  exit /b 1
)
start "OpenWorld" "jre\\bin\\javaw.exe" -Xmx1024m -Dfile.encoding=UTF-8 -jar "OpenWorld.jar"
BAT

cat > "$STAGE/README.txt" <<'TXT'
OpenWorld! v1.4.0-alpha (Windows) - Top-Down 2D Sandbox RPG
=====================================================

No installation and no Java required. Includes the official signed Eclipse Temurin
Java 17 runtime, so Windows Defender does not flag an unsigned self-extracting .exe.

How to play:
  1. Extract the ENTIRE ZIP to a folder (right-click -> Extract All).
  2. Double-click "Play OpenWorld.bat".
     The launcher verifies OpenWorld.jar against its SHA-256 hash before starting.
  3. Optional: right-click a shortcut to the .bat -> Properties -> Change Icon
     and pick OpenWorld.ico for the game emblem on your desktop.

New in v1.4.0:
  * Dynamic weather: rain, snow in tundra and thunderstorms with lightning.
  * Waypoints & compass: [B] set a waypoint, [N] cycle, golden beacon + HUD compass.
  * Treasure chests: craftable and generated in ruins / wild, with loot and XP.
  * Faster rendering via chunk-array tile access and cached lighting sprites.
  * Hardened saves: SHA-256 integrity header, strict deserialization allowlist,
    size limits and legacy v1.3 save compatibility.
  * [F5] quick save, [F3] FPS toggle, /weather and /wp commands.

Controls (top-down RPG view):
  WASD / Arrows : Move          Shift : Sprint
  Left click    : Mine / attack / open chest
  Right click   : Place block / use / eat / shoot bow
  1-9 / wheel   : Hotbar        E : Inventory & crafting
  C : Quests    Q : Drop item   B / N : Waypoint / cycle compass
  F / double-Space : Fly (Creative)   F5 : Quick save   F3 : FPS
  T : Commands (/help, /weather, /wp)   Esc : Pause / settings

Worlds: Survival, Creative, Peaceful, Hardcore.
Saves: %USERPROFILE%\.openworld\worlds\
TXT

(cd "$STAGE" && sha256sum OpenWorld.jar OpenWorld.ico) > "$STAGE/SHA256SUMS.txt"

ZIP="$OUT/OpenWorld-Windows-v$VERSION.zip"
rm -f "$ZIP"
python3 - "$STAGE" "$ZIP" <<'PY'
import os, sys, zipfile
stage, out = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(out, 'w', compression=zipfile.ZIP_DEFLATED, compresslevel=6) as z:
    for root, dirs, files in os.walk(stage):
        for name in sorted(files):
            full = os.path.join(root, name)
            z.write(full, os.path.relpath(full, stage).replace('\\', '/'))
PY
printf '%s  OpenWorld-Windows-v%s.zip\n' "$(sha256sum "$ZIP" | cut -d' ' -f1)" "$VERSION" > "$OUT/SHA256SUMS.txt"
cat > "$OUT/README.txt" <<'TXT'
OpenWorld! downloads
====================

Current release: OpenWorld-Windows-v1.4.0-alpha.zip

Extract the entire ZIP to a folder and double-click "Play OpenWorld.bat".
No Java install, no installer, and no unsigned launcher .exe required.
Includes the branded title banner, emblem icon and OpenWorld.ico.

Verify your download with:
  certutil -hashfile OpenWorld-Windows-v1.4.0-alpha.zip SHA256
Compare with SHA256SUMS.txt in this folder.

See SECURITY.md in the project root for the security policy and reporting.
TXT

echo "Built $ZIP ($(du -h "$ZIP" | cut -f1))"
