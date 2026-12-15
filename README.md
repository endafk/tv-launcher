# TV Launcher

A lightweight, dependency-free Android TV home screen in the Material 3 /
Pixel style. It is built with the plain Android SDK tools — no Gradle, no
AndroidX, no Google Play services and no third-party libraries.

## Features

- **Pixel-style home**: analogue + digital clock, greeting/date pill, dynamic
  Material You palette sampled from the wallpaper, weather widget and a
  five-icon wrapping app wheel (centre, two side icons and two tiny outer
  icons between the sides and the fixed chevrons) driven by the D-pad, with
  a three-letter straight alphabet wheel beneath the indicator bar (previous,
  current and next unique initials; bold 120% centre letter) that rolls only
  when the app initial changes and stays still when adjacent apps share a letter.
- **Weather just works**: location is detected automatically from your public
  IP (no API key, no city setup) and the forecast comes from Open-Meteo.
  Multiple IP lookup providers are tried in order, results are cached for
  offline use, and failed refreshes retry automatically.
- **Continue Watching just works**: the launcher watches Android media sessions
  and remembers the last playing title, app and progress across app closes and
  shutdowns/reboots (writes are committed synchronously to disk). It works on a
  normal APK install via notification-listener access
  (one tap, or granted automatically by `install.sh`), and needs no extra
  permission on privileged/system installs.
- **Runs on any device**: adapts the 1920×1080 design to 720p, 1080p, 4K and
  phone/tablet landscape screens, supports D-pad and touch, Android 5.0+
  (API 21), and registers as both `HOME` and `LEANBACK_LAUNCHER`.

## Install

### Download

Grab the latest APK from
[Releases](https://github.com/endafk/tv-launcher/releases/latest):

```bash
adb install -r tv-launcher.apk
adb shell cmd package set-home-activity --user 0 io.github.endafk.tvlauncher/.MainActivity
```

Then grant notification access for Continue Watching, either with:

```bash
adb shell cmd notification allow_listener io.github.endafk.tvlauncher/.MediaNotificationListener
```

or on the TV itself: focus the **Enable access** card on the home screen and
press OK, then enable **TV Launcher** in notification access settings.

If you install the APK manually without adb, just press Home and choose
**TV Launcher** as the default home app.

### From source

Requirements: JDK 17+, Android SDK (`ANDROID_HOME` or `local.properties`) with
platform-tools, build-tools and any recent platform.

```bash
./build.sh        # builds build/tv-launcher.apk
./test.sh         # runs the pure-Java unit tests
./install.sh      # installs over adb, sets HOME, grants Continue Watching access
```

`install.sh` needs no root. For a rooted device with a writable `/system`
partition, `./install-priv.sh` installs it as a privileged system app and
grants `MEDIA_CONTENT_CONTROL` directly (so notification access is not needed).

### Optional: pin a weather city

Weather is automatic by default. If IP geolocation is wrong for your network,
you can pin a city once:

```bash
adb shell am start -n io.github.endafk.tvlauncher/.MainActivity --es weather_city "Nairobi"
```

Pass an empty string to return to automatic location.

## How Continue Watching works

Android normally only lets system apps read other apps' media sessions
(`MEDIA_CONTENT_CONTROL`). TV Launcher supports both paths:

1. **Privileged/system install** — the permission is granted via
   `privapp-permissions-tvlauncher.xml`; no user action is needed.
2. **Normal install** — the app declares a `NotificationListenerService`
   (`MediaNotificationListener`). Once notification access is granted the
   framework authorizes its media-session reads, and media notifications are
   also parsed as a fallback for apps that don't expose a session.

A foreground watcher (`WatchService`) polls active sessions and updates the
cached card only while something is playing, so a closed video stays on the
home screen. Tapping the card opens the owning app. Apps that expose neither a
media session nor a media notification cannot be tracked.

## Build notes

- `build.sh` auto-detects the Android SDK, build-tools and platform. By default
  it signs with the standard debug keystore (`~/.android/debug.keystore`,
  created on first use). For a release build:

  ```bash
  TVLAUNCHER_KEYSTORE=/path/to/release.keystore \
  TVLAUNCHER_KEYSTORE_PASS=secret \
  TVLAUNCHER_KEY_ALIAS=release \
  TVLAUNCHER_KEY_PASS=secret \
  ./build.sh
  ```

- GitHub Actions builds and tests every push/PR
  (`.github/workflows/build.yml`).
- The launcher targets SDK 28 deliberately so it stays compatible with older
  Android TV firmware while still running on current releases.

## License and attribution

TV Launcher is released under the [MIT License](LICENSE). Third-party
attribution is in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md):

- Weather lookup logic is adapted from **tvOS Launcher** (Apache License 2.0).
- Launcher patterns are based on the MIT-licensed **Lite Launcher**
  (`smart-tv-launcher`).
- Wallpaper: photo by **Luca Micheli** on Unsplash (Unsplash License).
- Design references: Material 3 and Pixel Weather / At a Glance / Clock
  widgets.
