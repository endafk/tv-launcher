#!/usr/bin/env bash
# Build build/tv-launcher.apk with the plain Android SDK tools (no Gradle).
#
# Requirements:
#   - Android SDK with build-tools (aapt2, d8, zipalign, apksigner) and a platform
#   - JDK 17+ (javac, jar, java) on PATH or in JAVA_HOME
#
# Signing:
#   By default the APK is signed with the standard Android debug keystore
#   (~/.android/debug.keystore), generated on first use.
#   For a release build set:
#     TVLAUNCHER_KEYSTORE       path to the keystore
#     TVLAUNCHER_KEYSTORE_PASS  store password
#     TVLAUNCHER_KEY_ALIAS      key alias
#     TVLAUNCHER_KEY_PASS       key password (optional; defaults to store password)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"

find_sdk() {
    if [ -n "${ANDROID_HOME:-}" ] && [ -d "$ANDROID_HOME" ]; then
        echo "$ANDROID_HOME"
        return
    fi
    if [ -n "${ANDROID_SDK_ROOT:-}" ] && [ -d "$ANDROID_SDK_ROOT" ]; then
        echo "$ANDROID_SDK_ROOT"
        return
    fi
    if [ -f "$ROOT/local.properties" ]; then
        local sdk
        sdk="$(sed -n 's/^sdk\.dir=//p' "$ROOT/local.properties" | head -n 1)"
        if [ -n "$sdk" ] && [ -d "$sdk" ]; then
            echo "$sdk"
            return
        fi
    fi
    for candidate in /opt/android-sdk "$HOME/Android/Sdk" "$HOME/android-sdk"; do
        if [ -d "$candidate" ]; then
            echo "$candidate"
            return
        fi
    done
}

SDK="$(find_sdk || true)"
[ -n "$SDK" ] || { echo "Android SDK not found; set ANDROID_HOME or add local.properties" >&2; exit 2; }

BT="$(find "$SDK/build-tools" -mindepth 1 -maxdepth 1 -type d 2>/dev/null | sort -V | tail -n 1 || true)"
JAR="$(find "$SDK/platforms" -mindepth 2 -maxdepth 2 -name android.jar 2>/dev/null | sort -V | tail -n 1 || true)"

[ -n "$BT" ] && [ -x "$BT/aapt2" ] || { echo "missing Android build-tools in $SDK/build-tools" >&2; exit 2; }
[ -n "$JAR" ] && [ -f "$JAR" ] || { echo "missing Android platform android.jar in $SDK/platforms" >&2; exit 2; }

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
    JAVAC="$JAVA_HOME/bin/javac"
    JAR_TOOL="$JAVA_HOME/bin/jar"
    KEYTOOL="$JAVA_HOME/bin/keytool"
    export PATH="$JAVA_HOME/bin:$PATH"
else
    JAVAC="javac"
    JAR_TOOL="jar"
    KEYTOOL="keytool"
fi
command -v "$JAVAC" >/dev/null 2>&1 || { echo "javac not found; set JAVA_HOME to a JDK 17+" >&2; exit 2; }

if [ -n "${TVLAUNCHER_KEYSTORE:-}" ]; then
    KS="$TVLAUNCHER_KEYSTORE"
    KS_PASS="${TVLAUNCHER_KEYSTORE_PASS:?set TVLAUNCHER_KEYSTORE_PASS}"
    KS_ALIAS="${TVLAUNCHER_KEY_ALIAS:?set TVLAUNCHER_KEY_ALIAS}"
    KEY_PASS="${TVLAUNCHER_KEY_PASS:-$KS_PASS}"
else
    KS="$HOME/.android/debug.keystore"
    KS_PASS="android"
    KS_ALIAS="androiddebugkey"
    KEY_PASS="android"
    if [ ! -f "$KS" ]; then
        mkdir -p "$(dirname "$KS")"
        "$KEYTOOL" -genkeypair -keystore "$KS" -storepass "$KS_PASS" -keypass "$KEY_PASS" \
            -alias "$KS_ALIAS" -keyalg RSA -keysize 2048 -validity 10000 \
            -dname "CN=Android Debug,O=Android,C=US" >/dev/null
    fi
fi
[ -f "$KS" ] || { echo "missing keystore: $KS" >&2; exit 2; }

rm -rf "$ROOT/build"
mkdir -p "$ROOT/build/gen" "$ROOT/build/classes" "$ROOT/build/dex"

"$BT/aapt2" compile --dir "$ROOT/res" -o "$ROOT/build/res.zip"
"$BT/aapt2" link -o "$ROOT/build/unsigned.apk" -I "$JAR" \
    --manifest "$ROOT/AndroidManifest.xml" \
    --java "$ROOT/build/gen" \
    "$ROOT/build/res.zip"

"$JAVAC" -encoding UTF-8 --release 8 -nowarn -classpath "$JAR" \
    -d "$ROOT/build/classes" \
    $(find "$ROOT/src" "$ROOT/build/gen" -name '*.java')

"$BT/d8" --release --min-api 21 --lib "$JAR" \
    --output "$ROOT/build/dex" \
    $(find "$ROOT/build/classes" -name '*.class')

cp "$ROOT/build/unsigned.apk" "$ROOT/build/with-dex.apk"
(cd "$ROOT/build/dex" && "$JAR_TOOL" uf "$ROOT/build/with-dex.apk" classes.dex)
"$BT/zipalign" -f 4 "$ROOT/build/with-dex.apk" "$ROOT/build/aligned.apk"
"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:$KS_PASS" --ks-key-alias "$KS_ALIAS" \
    --key-pass "pass:$KEY_PASS" \
    --out "$ROOT/build/tv-launcher.apk" "$ROOT/build/aligned.apk"

ls -lh "$ROOT/build/tv-launcher.apk"
