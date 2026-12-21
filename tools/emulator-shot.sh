#!/bin/bash
export MSYS_NO_PATHCONV=1
# Uso: tools/emulator-shot.sh nombre [espera_segundos]
# Captura la pantalla del emulador en build/emulator-shots/nombre.png y lista los textos
# visibles con sus coordenadas (para usar con adb shell input tap X Y).
ADB=/c/Users/David/Android/Sdk/platform-tools/adb.exe
S="${SHOT_DIR:-$(dirname "$0")/../build/emulator-shots}"; mkdir -p "$S"
sleep ${2:-1.5}
$ADB exec-out screencap -p > "$S/$1.png"
$ADB shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
$ADB exec-out cat /sdcard/ui.xml > "$S/ui.xml"
python -I - "$S/ui.xml" <<'PY'
import re,sys; sys.stdout.reconfigure(encoding="utf-8")
x=open(sys.argv[1],encoding="utf-8",errors="replace").read()
for m in re.finditer(r'<node [^>]*>',x):
    n=m.group(0)
    t=re.search(r' text="([^"]*)"',n).group(1); d=re.search(r'content-desc="([^"]*)"',n).group(1)
    b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n)
    c='C' if 'clickable="true"' in n else ' '
    e='E' if 'class="android.widget.EditText"' in n else ' '
    if t or d or e.strip():
        x1,y1,x2,y2=map(int,b.groups()); print(f"{c}{e} ({(x1+x2)//2},{(y1+y2)//2}) {t[:70]!r} {d[:60]!r}")
PY
$ADB logcat -d -b crash | tail -15
