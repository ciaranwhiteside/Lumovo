#!/usr/bin/env bash
# Starts the app on the connected TV emulator and opens the main screens. Exit code 1 if it crashes or gets stuck.
# smoke.sh APK
set -euo pipefail

APP=app.lumovo

screen() { adb shell "uiautomator dump /sdcard/screen.xml > /dev/null 2>&1; cat /sdcard/screen.xml" 2> /dev/null || true; }

fail() {
    echo "$1. On the screen:" >&2
    screen | grep -oE '(text|content-desc)="[^"]+"' | head -n 30 >&2 || true
    adb logcat -d -b crash | tail -n 60 >&2
    exit 1
}

wait_for() {
    for _ in $(seq 30); do
        if screen | grep -qF "\"$1\""; then
            echo "Shows: $1"
            return
        fi
        sleep 2
    done
    fail "\"$1\" didn't appear"
}

press() { # the element with this text
    read -r left top right bottom <<< "$(screen | tr '>' '\n' | grep -F "\"$1\"" | head -n 1 | sed -E 's/.*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1 \2 \3 \4/')"
    adb shell input tap $(((left + right) / 2)) $(((top + bottom) / 2))
}

adb install -r -g "$1"
adb logcat -b crash -c
adb shell monkey -p "$APP" -c android.intent.category.LEANBACK_LAUNCHER 1 > /dev/null 2>&1
wait_for "Start watching"
pid=$(adb shell pidof "$APP")
press "Start watching"
wait_for "Subscriptions"
press "Settings"
wait_for "Backup/Restore"
adb shell input keyevent BACK
wait_for "Subscriptions"
sleep 10 # work in the background

[ "$(adb shell pidof "$APP")" = "$pid" ] || fail "The app crashed or restarted"
echo "The app works"
