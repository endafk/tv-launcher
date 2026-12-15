# TV Launcher

![TV Launcher home screen](docs/screenshot.png)

A Material 3 / Pixel-style home screen for Android TV, built with the plain Android SDK. No Gradle, no AndroidX, no Google Play services, no third-party libraries.

## Metrics

Measured on a 1 GB Hi3751V350 Android TV (Android 14):

| APK | Memory (PSS) | Idle CPU |
| --- | --- | --- |
| ~285 KB | ~24 MB | <2% |

## Features

- Five-icon app wheel (centre, two side icons, two tiny outer icons) driven by D-pad or touch, with a three-letter alphabet index underneath. The index uses unique initials: it stays still between apps with the same initial and rolls when the letter changes.
- Automatic weather: IP geolocation (multiple fallbacks) + Open-Meteo, no API key. Results are cached and retried on failure; a city can be pinned if needed.
- Continue Watching: watches media sessions and remembers the last playing title, app and progress across reboots. Normal installs use notification access; system installs use `MEDIA_CONTENT_CONTROL`.
- Scales the 1920x1080 layout to 720p, 1080p, 4K and landscape phones/tablets. Android 5.0+ (API 21), `HOME` and `LEANBACK_LAUNCHER`.

## Install

Download `tv-launcher.apk` from [Releases](https://github.com/endafk/tv-launcher/releases/latest):

```bash
adb install -r tv-launcher.apk
adb shell cmd package set-home-activity --user 0 io.github.endafk.tvlauncher/.MainActivity
adb shell cmd notification allow_listener io.github.endafk.tvlauncher/.MediaNotificationListener
```

Or install the APK on the device, press Home and pick **TV Launcher**. If the Continue Watching card shows **Enable access**, press OK and enable TV Launcher in notification access.

### From source

JDK 17+ and an Android SDK (`ANDROID_HOME` or `local.properties`).

```bash
./build.sh        # build/tv-launcher.apk
./test.sh         # pure-Java tests
./install.sh      # install via adb, set HOME, grant Continue Watching access
```

`install.sh` needs no root. `install-priv.sh` is optional for rooted devices with a writable `/system`; it grants `MEDIA_CONTENT_CONTROL` directly.

Pin a weather city if IP geolocation is wrong:

```bash
adb shell am start -n io.github.endafk.tvlauncher/.MainActivity --es weather_city "Nairobi"
```

Pass an empty string to return to automatic.

## Continue Watching

Normal installs use a `NotificationListenerService`; system installs use `MEDIA_CONTENT_CONTROL`. `WatchService` records whatever is playing and leaves the cached item alone when playback stops. Apps that publish neither a media session nor a media notification cannot be tracked.

## Build

`build.sh` finds the SDK, build-tools and platform automatically and signs with `~/.android/debug.keystore` by default. Release signing:

```bash
TVLAUNCHER_KEYSTORE=/path/to/key.keystore \
TVLAUNCHER_KEYSTORE_PASS=secret \
TVLAUNCHER_KEY_ALIAS=release \
TVLAUNCHER_KEY_PASS=secret \
./build.sh
```

CI runs tests and builds on every push/PR. Target SDK is 28 on purpose for older TV firmware.

## License

MIT. See [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
Weather logic is adapted from tvOS Launcher (Apache 2.0), launcher patterns from Lite Launcher (MIT), wallpaper by Luca Micheli on Unsplash.
