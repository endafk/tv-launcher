#!/usr/bin/env bash
# Install TV Launcher on any connected Android TV / device via adb.
#
# No root needed. Sets TV Launcher as the default home screen and grants
# notification-listener access so Continue Watching works out of the box.
# Set ANDROID_SERIAL to target a specific device when several are connected.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
APK="$ROOT/build/tv-launcher.apk"
PKG="io.github.endafk.tvlauncher"
HOME_ACTIVITY="$PKG/.MainActivity"
LISTENER="$PKG/.MediaNotificationListener"

[ -f "$APK" ] || { echo "missing $APK; run ./build.sh first" >&2; exit 2; }
command -v adb >/dev/null 2>&1 || { echo "adb not found; install Android platform-tools" >&2; exit 2; }

ADB=(adb)
if [ -n "${ANDROID_SERIAL:-}" ]; then
    ADB+=(-s "$ANDROID_SERIAL")
fi

if [ "$("${ADB[@]}" get-state 2>/dev/null || true)" != "device" ]; then
    echo "No adb device connected. Enable USB/network debugging and try again." >&2
    exit 1
fi

echo "Installing $PKG..."
"${ADB[@]}" install -r "$APK" >/dev/null

# Make it the default HOME. On older releases fall back to the Home chooser.
if ! "${ADB[@]}" shell cmd package set-home-activity --user 0 "$HOME_ACTIVITY" >/dev/null 2>&1; then
    echo "Could not set HOME automatically; opening the Home chooser (choose TV Launcher)."
    "${ADB[@]}" shell am start -a android.intent.action.MAIN \
        -c android.intent.category.HOME >/dev/null 2>&1 || true
fi

# Grant notification-listener access for unprivileged Continue Watching.
granted=0
if "${ADB[@]}" shell cmd notification allow_listener "$LISTENER" >/dev/null 2>&1; then
    granted=1
else
    current="$("${ADB[@]}" shell settings get secure enabled_notification_listeners 2>/dev/null | tr -d '\r')"
    case "$current" in
        *"$LISTENER"*) granted=1 ;;
        *)
            if [ "$current" = "null" ]; then current=""; fi
            updated="${current:+$current:}$LISTENER"
            if "${ADB[@]}" shell settings put secure enabled_notification_listeners "$updated" >/dev/null 2>&1; then
                granted=1
            fi
            ;;
    esac
fi

if [ "$granted" = 1 ]; then
    echo "Continue Watching access granted."
else
    echo "Notification access not granted automatically."
    echo "On the TV, focus the Continue Watching card and press OK, then enable TV Launcher."
fi

"${ADB[@]}" shell am start -n "$HOME_ACTIVITY" >/dev/null 2>&1 || true
echo "Installed $PKG"
