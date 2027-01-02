#!/usr/bin/env bash
# Builds a self-contained, installable Windows x86-64 .exe for OpenWorld!:
#   <repo root>/OpenWorld-Setup-<version>.exe
#
# What the installer contains:
#   * Fat JAR compiled with `javac --release 17` (runs on the bundled Java 17 JRE)
#   * Private Eclipse Temurin JRE 17 for Windows x64 (no Java install needed for players)
#   * NSIS Modern UI 2 wizard: Welcome, MIT License, Components (optional Desktop icon),
#     Install folder, progress, Finish (launch game / open guide)
#   * Start Menu shortcuts, per-user Add/Remove Programs entry, Uninstall.exe
#
# All temporary work happens outside the repo and outside RAM-backed /tmp (in $STAGE_ROOT),
# so builds do not collide with ./build or ./build-test.
#
# Useful environment overrides:
#   JRE_ARCHIVE  path to pre-downloaded Windows x64 JRE zip (auto-downloaded if missing)
#   JRE_URL      Adoptium Temurin JRE 17 Windows x64 zip URL
#   STAGE_ROOT   scratch directory (default $HOME/.cache/openworld-installer-stage)
#   NSISDIR      NSIS data directory (auto-detected or bootstrapped into ~/.cache)
#   OUT_FILE     custom output .exe path
#   SKIP_COMPILE set to 1 to reuse an existing pre-built classes dir via CLASSES_DIR
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$HERE/.." && pwd)"

VERSION="$(python3 - "$ROOT_DIR/src/openworld/Main.java" <<'PY'
import re, sys
text = open(sys.argv[1], encoding="utf-8").read()
m = re.search(r'VERSION\s*=\s*"([^"]+)"', text)
print(m.group(1) if m else "2.0.0")
PY
)"

STAGE_ROOT="${STAGE_ROOT:-$HOME/.cache/openworld-installer-stage}"
JRE_ARCHIVE="${JRE_ARCHIVE:-$HOME/.cache/openworld-packaging/temurin-17-jre-windows-x64.zip}"
JRE_URL="${JRE_URL:-https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jre_x64_windows_hotspot_17.0.21.1_2.zip}"
OUT_FILE="${OUT_FILE:-$ROOT_DIR/downloads/OpenWorld-Setup-${VERSION}.exe}"
ASSETS_DIR="$ROOT_DIR/assets"

echo "=== OpenWorld! Windows installer build (v$VERSION) ==="
echo "Output : $OUT_FILE"
echo "Stage  : $STAGE_ROOT"

# 1. Icons & NSIS bitmaps (pure Python, deterministic)
python3 "$HERE/make_assets.py"

# 2. Locate or bootstrap NSIS (makensis) without requiring root/dpkg
find_makensis() {
  if [ -n "${MAKENSIS:-}" ] && [ -x "${MAKENSIS:-}" ]; then
    echo "$MAKENSIS"; return 0
  fi
  if command -v makensis >/dev/null 2>&1; then
    command -v makensis; return 0
  fi
  for cand in "$HOME/.cache/nsis-root/usr/bin/makensis" /root/.cache/nsis-root/usr/bin/makensis /opt/nsis/bin/makensis; do
    if [ -x "$cand" ]; then echo "$cand"; return 0; fi
  done
  return 1
}

MAKENSIS_BIN="$(find_makensis || true)"
if [ -z "$MAKENSIS_BIN" ]; then
  echo "makensis not found; downloading NSIS 3.10 packages into ~/.cache (no root needed)..."
  ARCH="$(uname -m)"
  case "$ARCH" in
    x86_64)  DEB_ARCH="amd64" ;;
    aarch64) DEB_ARCH="arm64" ;;
    *) echo "Unsupported host arch for NSIS bootstrap: $ARCH" >&2; exit 1 ;;
  esac
  NSIS_CACHE="$HOME/.cache/nsis-bootstrap"
  mkdir -p "$NSIS_CACHE/debs" "$NSIS_CACHE/root"
  BASE="http://archive.ubuntu.com/ubuntu/pool/universe/n/nsis"
  for f in "nsis_3.10-2ubuntu2_${DEB_ARCH}.deb" "nsis-common_3.10-2ubuntu2_all.deb"; do
    curl -fL --retry 3 -o "$NSIS_CACHE/debs/$f" "$BASE/$f"
    dpkg-deb -x "$NSIS_CACHE/debs/$f" "$NSIS_CACHE/root"
  done
  MAKENSIS_BIN="$NSIS_CACHE/root/usr/bin/makensis"
  if [ -z "${NSISDIR:-}" ]; then export NSISDIR="$NSIS_CACHE/root/usr/share/nsis"; fi
fi

if [ -z "${NSISDIR:-}" ]; then
  for nd in /root/.cache/nsis-root/usr/share/nsis "$HOME/.cache/nsis-root/usr/share/nsis" /usr/share/nsis /usr/local/share/nsis; do
    if [ -f "$nd/Include/MUI2.nsh" ]; then export NSISDIR="$nd"; break; fi
  done
fi
export NSISDIR
echo "NSIS   : $MAKENSIS_BIN (NSISDIR=${NSISDIR:-auto})"

# 3. Fetch Windows x64 JRE if not already cached
mkdir -p "$(dirname "$JRE_ARCHIVE")"
if [ ! -s "$JRE_ARCHIVE" ]; then
  echo "Downloading Temurin 17 Windows x64 JRE from $JRE_URL ..."
  curl -fL --retry 3 -o "$JRE_ARCHIVE.part" "$JRE_URL"
  mv "$JRE_ARCHIVE.part" "$JRE_ARCHIVE"
fi

# 4. Clean staging tree (keep outside repo and outside RAM-backed /tmp)
STAGE_DIR="$STAGE_ROOT/stage"
CLASSES_DIR="$STAGE_ROOT/classes"
rm -rf "$STAGE_DIR" "$CLASSES_DIR"
mkdir -p "$STAGE_DIR/app" "$CLASSES_DIR"

# 5. Compile game to Java 17 bytecode (never clobbers ./build used by dev tests)
if [ "${SKIP_COMPILE:-0}" = "1" ] && [ -n "${CLASSES_SRC:-}" ]; then
  cp -r "$CLASSES_SRC/." "$CLASSES_DIR/"
else
  find "$ROOT_DIR/src" -name '*.java' | sort > "$STAGE_ROOT/sources.txt"
  JAVAC_BIN="${JAVAC_BIN:-javac}"
  echo "Compiling sources with $JAVAC_BIN --release 17 ..."
  "$JAVAC_BIN" --release 17 -encoding UTF-8 -J-Xmx256m -J-XX:+UseSerialGC -d "$CLASSES_DIR" @"$STAGE_ROOT/sources.txt"
fi

JAR_BIN="${JAR_BIN:-jar}"
"$JAR_BIN" --create --file "$STAGE_DIR/app/OpenWorld.jar" --main-class openworld.Main -C "$CLASSES_DIR" .
echo "Fat JAR: $(du -h "$STAGE_DIR/app/OpenWorld.jar" | cut -f1)"

# 6. Extract JRE stripping its top-level jdk-*-jre folder, and verify x64 PE binaries
python3 - "$JRE_ARCHIVE" "$STAGE_DIR/runtime" <<'PY'
import os, struct, sys, zipfile

src, dst = sys.argv[1], sys.argv[2]
os.makedirs(dst, exist_ok=True)
with zipfile.ZipFile(src) as z:
    root = z.namelist()[0].split('/')[0]
    for info in z.infolist():
        rel = info.filename[len(root) + 1:] if info.filename.startswith(root + '/') else info.filename
        if not rel:
            continue
        target = os.path.join(dst, rel)
        if info.is_dir():
            os.makedirs(target, exist_ok=True)
        else:
            os.makedirs(os.path.dirname(target), exist_ok=True)
            with z.open(info) as r, open(target, 'wb') as w:
                while True:
                    buf = r.read(262144)
                    if not buf:
                        break
                    w.write(buf)

def pe_machine(path):
    with open(path, 'rb') as f:
        mz = f.read(2)
        assert mz == b'MZ', f'Not a PE executable: {path}'
        f.seek(0x3C)
        pe_off = struct.unpack('<I', f.read(4))[0]
        f.seek(pe_off)
        assert f.read(4) == b'PE\0\0', f'Bad PE signature: {path}'
        return struct.unpack('<H', f.read(2))[0]

javaw = os.path.join(dst, 'bin', 'javaw.exe')
jvm = os.path.join(dst, 'bin', 'server', 'jvm.dll')
modules = os.path.join(dst, 'lib', 'modules')
assert os.path.isfile(javaw), 'javaw.exe missing from JRE archive'
assert os.path.isfile(jvm), 'jvm.dll missing from JRE archive'
assert os.path.isfile(modules), 'lib/modules missing from JRE archive'
m1, m2 = pe_machine(javaw), pe_machine(jvm)
assert m1 == 0x8664 and m2 == 0x8664, f'Expected x86-64 JRE (0x8664), got {hex(m1)} / {hex(m2)}'
print(f'JRE staged & verified: PE machine=0x{m1:04x} (x86-64), modules={os.path.getsize(modules)//1024//1024} MB')
PY

# 7. CRLF copies of license and guide (NSIS RichEdit & Windows Notepad require CRLF)
python3 - "$ROOT_DIR" "$STAGE_DIR" <<'PY'
import os, sys
root, stage = sys.argv[1], sys.argv[2]
lic = open(os.path.join(root, 'Licence.md'), encoding='utf-8').read()
open(os.path.join(stage, 'Licence.txt'), 'w', encoding='utf-8', newline='\r\n').write(lic.replace('\r\n', '\n').replace('\n', '\r\n'))
readme_path = os.path.join(root, 'README.md')
if os.path.isfile(readme_path):
    readme = open(readme_path, encoding='utf-8').read()
else:
    readme = 'OpenWorld! - Top-down 2D Sandbox RPG\n\nControls:\n  WASD / Arrows - Move\n  Shift - Sprint\n  Left Click - Mine / Attack\n  Right Click - Place / Use / Eat\n  E - Inventory & Crafting\n  C - Quests\n  T - Commands (/help)\n  Esc - Pause / Save\n'
open(os.path.join(stage, 'README.txt'), 'w', encoding='utf-8', newline='\r\n').write(readme.replace('\r\n', '\n').replace('\n', '\r\n'))
PY

UNINST_SIZE_KB="$(du -sk "$STAGE_DIR" | cut -f1)"

# 8. Compile NSIS script -> x86-64 Windows GUI installer
rm -f "$OUT_FILE"
mkdir -p "$(dirname "$OUT_FILE")"
"$MAKENSIS_BIN" \
  -V2 \
  -DAPP_VERSION="$VERSION" \
  -DSTAGE_DIR="$STAGE_DIR" \
  -DASSETS_DIR="$ASSETS_DIR" \
  -DOUT_FILE="$OUT_FILE" \
  -DUNINST_SIZE_KB="$UNINST_SIZE_KB" \
  "$HERE/OpenWorld.nsi"

python3 - "$OUT_FILE" <<'PY'
import os, struct, sys
p = sys.argv[1]
with open(p, 'rb') as f:
    assert f.read(2) == b'MZ', 'Missing MZ signature'
    f.seek(0x3C)
    pe_off = struct.unpack('<I', f.read(4))[0]
    f.seek(pe_off)
    assert f.read(4) == b'PE\0\0', 'Missing PE signature'
    machine, _nsec, _t, _sym, _nsym, _optsz, chars = struct.unpack('<HHIIIHH', f.read(20))
    opt_start = f.tell()
    magic = struct.unpack('<H', f.read(2))[0]
    f.seek(opt_start + 68)
    subsys = struct.unpack('<H', f.read(2))[0]
assert machine == 0x8664, f'Expected AMD64 machine, got {hex(machine)}'
assert subsys == 2, f'Expected Windows GUI subsystem (2), got {subsys}'
print(f'Verified installer PE: machine=0x{machine:04x} (x86-64), subsystem={subsys} (GUI), size={os.path.getsize(p)/1024/1024:.1f} MiB')
PY

echo "Done: $OUT_FILE"
