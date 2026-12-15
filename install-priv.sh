#!/usr/bin/env bash
# Optional: install TV Launcher as a privileged system app on a rooted device
# with a writable /system partition. This grants MEDIA_CONTENT_CONTROL directly,
# so Continue Watching works without notification access. For normal devices use
# ./install.sh instead.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
APK="$ROOT/build/tv-launcher.apk"
XML="$ROOT/privapp-permissions-tvlauncher.xml"
PKG="io.github.endafk.tvlauncher"
HOME_ACTIVITY="$PKG/.MainActivity"

[ -f "$APK" ] || { echo "missing $APK; run ./build.sh first" >&2; exit 2; }
[ -f "$XML" ] || { echo "missing $XML" >&2; exit 2; }
command -v adb >/dev/null 2>&1 || { echo "adb not found" >&2; exit 2; }

ADB=(adb)
if [ -n "${ANDROID_SERIAL:-}" ]; then
    ADB+=(-s "$ANDROID_SERIAL")
fi
[ "$("${ADB[@]}" get-state 2>/dev/null || true)" = "device" ] || {
    echo "No adb device connected." >&2
    exit 1
}

"${ADB[@]}" push "$APK" /data/local/tmp/tv-launcher.apk >/dev/null
"${ADB[@]}" push "$XML" /data/local/tmp/privapp-permissions-tvlauncher.xml >/dev/null

"${ADB[@]}" shell 'su 0 sh -c "
set -e
mount -o rw,remount / || { echo remount-rw-failed; exit 1; }
mkdir -p /system/priv-app/TVLauncher
cp /data/local/tmp/tv-launcher.apk /system/priv-app/TVLauncher/tv-launcher.apk
cp /data/local/tmp/privapp-permissions-tvlauncher.xml /system/etc/permissions/privapp-permissions-tvlauncher.xml
chown root:root /system/priv-app/TVLauncher/tv-launcher.apk /system/etc/permissions/privapp-permissions-tvlauncher.xml
chmod 644 /system/priv-app/TVLauncher/tv-launcher.apk /system/etc/permissions/privapp-permissions-tvlauncher.xml
restorecon /system/priv-app/TVLauncher/tv-launcher.apk /system/etc/permissions/privapp-permissions-tvlauncher.xml
sync
mount -o ro,remount / 2>/dev/null || echo remount-ro-busy
"'

"${ADB[@]}" reboot
for _ in $(seq 1 150); do
    if [ "$("${ADB[@]}" get-state 2>/dev/null || true)" = "device" ] && \
       [ "$("${ADB[@]}" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; then
        "${ADB[@]}" shell cmd package set-home-activity --user 0 "$HOME_ACTIVITY" >/dev/null 2>&1 || true
        echo "Installed privileged and set as HOME."
        exit 0
    fi
    sleep 2
done
echo "Device did not come back after reboot." >&2
exit 1
