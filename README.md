# Free Car TV

A simple Android app for BYD (DiLink) car touchscreens that gives you a big-button
home screen of free, ad-supported streaming services, and opens each one in a
fullscreen in-app browser — the same approach as a simple YouTube shortcut app,
just extended to a small grid of channels.

## What's included out of the box

All preset tiles point at services that are genuinely free and legal, no
account or payment required:

- YouTube
- Pluto TV
- Tubi
- Plex
- The Roku Channel
- Samsung TV Plus

Availability of each service varies by country — some are US-only. Long-press
any tile you added yourself to remove it, and use the **+ Add Channel** tile to
add any other legal streaming site you have access to (a service you already
subscribe to, your national broadcaster's site, etc.).

This app does **not** include, or link to, pirated IPTV playlists or unlicensed
cable/satellite streams — those aren't legal to redistribute, so they're not
part of this project.

## Getting the APK

This sandbox couldn't reach Google's Android SDK servers to compile locally, so
the build happens on GitHub Actions instead, automatically:

1. Push/merge to any branch (already wired up).
2. Open the repo's **Actions** tab → the latest **Build APK** run.
3. Download the `free-car-tv-debug-apk` artifact — that's the installable `.apk`.

## Installing on a BYD DiLink screen

1. Copy the `.apk` onto a USB drive (FAT32).
2. In the car, open **Settings → Security** (or the built-in File Manager) and
   enable **Unknown sources** / **Install unknown apps** for the file manager,
   if prompted.
3. Plug in the USB drive, open the car's **File Manager** app, browse to the
   `.apk`, and tap it to install.
4. Exact menu names vary by DiLink OS version/model — search your specific
   model in a BYD/DiLink modding community if a step doesn't match.

## Development

Standard Gradle/Android Studio project (Kotlin, AGP 8.5.2, minSdk 21).

```
./gradlew assembleDebug
```

Channel list lives in `app/src/main/java/com/freecartv/app/ChannelStore.kt`.
