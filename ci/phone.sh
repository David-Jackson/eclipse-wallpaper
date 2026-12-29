#!/bin/bash
# Set the wallpaper on the emulator the way a person would, and take screenshots of it.
set -eu
PKG=io.github.davidjackson.eclipsewallpaper
mkdir -p shots
shot() { adb exec-out screencap -p > "shots/$1.png"; }

# Tap the first thing on screen whose text or description matches.
tap() {
    for _ in $(seq 10); do
        adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1 || true
        adb pull /sdcard/ui.xml shots/ui.xml > /dev/null 2>&1 || true
        at=$(python3 - "$1" <<'P'
import re, sys, xml.etree.ElementTree as ET
try:
    nodes = ET.parse('shots/ui.xml').iter('node')
except Exception:
    sys.exit()
for n in nodes:
    if re.search(sys.argv[1], n.get('text', '') + '|' + n.get('content-desc', ''), re.I):
        a, b, c, d = map(int, re.findall(r'\d+', n.get('bounds')))
        print((a + c) // 2, (b + d) // 2)
        break
P
)
        if [ -n "$at" ]; then adb shell input tap $at; return 0; fi
        sleep 2
    done
    echo "nothing matching '$1' on screen"; shot "missing"; return 1
}

trap 'adb logcat -d > shots/logcat.txt' EXIT

adb root; adb wait-for-device; sleep 3
# A freshly started emulator is slow enough for its own apps to be reported as hung.
adb shell settings put global hide_error_dialogs 1
sleep 60
adb shell input keyevent HOME; sleep 5
adb install eclipse-wallpaper.apk
adb shell settings put global auto_time 0
adb shell settings put system screen_off_timeout 1800000
adb logcat -c

adb shell cmd alarm set-timezone UTC > /dev/null || true

# With the screen off, so that the wallpaper notices when it comes back on
set_clock() {
    adb shell input keyevent SLEEP; sleep 1
    adb shell "TZ=UTC date 0812${1:0:2}${1:3:2}2027.${1:6:2}" > /dev/null
    adb shell input keyevent WAKEUP; sleep 1; adb shell wm dismiss-keyguard
    adb shell input keyevent HOME; sleep 4
}

double_tap() { adb shell 'input tap 540 1100 & sleep 0.12; input tap 540 1100; wait'; }

# try_out <name> <label in the app> <service>
try_out() {
    adb shell am start -W -n $PKG/.MainActivity
    sleep 5; shot "$1-0-app"
    tap "^$2"
    sleep 9; shot "$1-1-preview"
    tap '^set wallpaper'
    sleep 3
    tap 'home screen' || true
    sleep 4
    adb shell input keyevent HOME; sleep 4
    adb shell dumpsys wallpaper | grep -q "$PKG.*$3" || { echo "$3 not set as wallpaper"; exit 1; }

    # 12 August follows the clock
    for t in 19:50:00 20:29:50 20:30:35 21:21:00; do
        set_clock $t; shot "$1-2-${t//:/}"
    done

    # Tap an empty spot
    adb shell screenrecord --time-limit 25 --size 540x1200 /sdcard/tap.mp4 &
    sleep 2; adb shell input tap 540 1100
    wait $!; adb pull /sdcard/tap.mp4 "shots/$1-3-tap.mp4"

    # Double tap to the other view, which has to survive the screen going off, and back again
    set_clock 20:55:00
    adb shell screenrecord --time-limit 14 --size 540x1200 /sdcard/zoom.mp4 &
    sleep 2; double_tap; sleep 4; shot "$1-4-zoomed"
    double_tap
    wait $!; adb pull /sdcard/zoom.mp4 "shots/$1-4-zoom.mp4"; shot "$1-5-back"
    double_tap; sleep 3; set_clock 20:56:00; shot "$1-6-remembered"
}

try_out centred 'sun in the centre' CentredWallpaper
try_out landscape 'over the landscape' EclipseWallpaper

adb shell dumpsys gfxinfo $PKG > shots/gfxinfo.txt || true
adb shell dumpsys meminfo $PKG > shots/meminfo.txt || true
adb logcat -d > shots/logcat.txt
if grep -E "FATAL EXCEPTION|ANR in $PKG|EclipseWallpaper: frame skipped" shots/logcat.txt; then exit 1; fi
