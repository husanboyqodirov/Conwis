#!/usr/bin/env bash
# Installs the debug APK on a running emulator and saves screenshots of the
# main screens to docs/screenshots. Used by the "Screenshots" workflow.
set -euo pipefail

PKG=softromeda.myconwis
OUT=docs/screenshots
mkdir -p "$OUT"

adb install -r app/build/outputs/apk/debug/app-debug.apk

# Clean status bar: fixed clock, full battery, no notifications.
# Skip the one-time "Viewing full screen" hint so it doesn't cover the full-screen view.
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0900 >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false >/dev/null

shot() {
  sleep 2
  adb exec-out screencap -p > "$OUT/$1.png"
  echo "saved $OUT/$1.png"
}

# Prints "x y" for the centre of the first node whose attribute matches.
center_of() {
  local attr=$1 value=$2
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null
  adb shell cat /sdcard/ui.xml | python3 -c '
import re, sys
attr, value = sys.argv[1], sys.argv[2]
xml = sys.stdin.read()
for node in re.findall(r"<node [^>]*>", xml):
    m = re.search(r"%s=\"([^\"]*)\"" % attr, node)
    if m and m.group(1) == value:
        b = list(map(int, re.findall(r"\d+", re.search(r"bounds=\"([^\"]*)\"", node).group(1))))
        print((b[0] + b[2]) // 2, (b[1] + b[3]) // 2)
        break
' "$attr" "$value"
}

tap() {
  local xy="" try
  for try in 1 2 3 4 5; do
    xy=$(center_of "$1" "$2")
    [ -n "$xy" ] && break
    adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null
    sleep 3
  done
  if [ -z "$xy" ]; then
    echo "not found: $1=$2. Screen shows:"
    adb shell cat /sdcard/ui.xml | grep -oE '(text|resource-id|content-desc|package)="[^"]+"' | sort -u | head -60
    echo "--- crashes ---"
    adb logcat -d -b crash | tail -60
    return 1
  fi
  adb shell input tap $xy
  sleep 1.5
}

launch() {
  adb shell am force-stop $PKG
  adb shell am start -W -n $PKG/.MainActivity >/dev/null
  sleep 4
}

take_set() {
  local suffix=$1
  launch
  tap resource-id "$PKG:id/edtText"
  adb shell input text "Hello%sand%swelcome%sto%sMy%sConWis"
  adb shell input keyevent 111 # Escape hides the keyboard
  shot "speak$suffix"
  tap content-desc "Show full screen"
  shot "show$suffix"
  adb shell input keyevent 4 # back
  sleep 1
  tap text "Listen"
  shot "listen$suffix"
  tap text "Practice"
  tap text "English"
  shot "practice$suffix"
  tap text "Korean"
  shot "practice-korean$suffix"
  tap text "English"
  tap content-desc "Settings"
  shot "settings$suffix"
}

# Let the freshly booted system settle before the first launch.
sleep 20
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null

adb shell cmd uimode night no
take_set ""
adb shell cmd uimode night yes
take_set "-dark"
adb shell cmd uimode night no
