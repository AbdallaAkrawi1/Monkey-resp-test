# Fuel Tracker

A fill-up log and driving Timeline (like Google Maps' Timeline), built as a
PWA that also ships as an Android APK.

- **Timeline** — your day's stops and trips, plotted on a map and listed
  below it, built from recorded location pings.
- **Fuel Log** — add fill-ups (liters, cost, odometer, notes), tagged with
  your last known location.
- **Settings** — turn background tracking on/off and see permission status.

Everything is stored locally (IndexedDB in the browser, SQLite in the
Android app). There's no backend and nothing leaves the device.

## Why two builds, and what "background" means on each

| | Plain browser (PWA) | Installed Android app (APK) |
|---|---|---|
| Tracks while the app is open | ✅ | ✅ |
| Tracks while the app is backgrounded/closed | ❌ (browser limitation) | ✅ real background tracking |
| Survives a phone reboot | — | ✅ (resumes automatically) |

Browsers do not let a web page poll GPS once its tab is backgrounded or
closed — there is no web API for that, on any browser, for good privacy and
battery reasons. So in the browser, tracking (`src/location/index.ts`, web
branch) is a plain `navigator.geolocation.watchPosition()` and only runs
while the tab is open and visible.

The Android APK is different: it's a [Capacitor](https://capacitorjs.com/)
shell around the same web app, plus a **custom native plugin**
(`android/app/src/main/java/com/fueltracker/app/backgroundlocation/`) that
runs a real Android foreground `Service` with `FusedLocationProviderClient`
— the same mechanism Google Maps uses for its Timeline. That service:

- Shows a persistent notification while tracking (Android requires this —
  it's what makes background location legitimate rather than sneaky).
- Keeps recording to a local SQLite queue (`PingStore.kt`) even if the
  app's WebView/JS isn't loaded at all (app swiped away).
- Resumes automatically after a device reboot if tracking was on
  (`BootReceiver.kt` + `TrackingPrefs.kt`).
- Hands queued pings back to the web app (IndexedDB) via `drainPings()`,
  polled every 15s while the app is open and once on launch/resume.

The web app talks to both through one interface, `locationTracker` in
`src/location/index.ts`, which picks the native plugin or the browser API
automatically (`Capacitor.isNativePlatform()`).

## Project layout

```
src/
  db.ts                     IndexedDB (fuel entries + location pings)
  location/
    index.ts                Unified tracker: native plugin or browser geolocation
    nativePlugin.ts          TS bridge to the native BackgroundLocation plugin
    timeline.ts              Stay-point clustering: pings -> Stops + Trips
  screens/                   Timeline, Fuel Log, Settings (plain DOM, no framework)
  main.ts                    App shell, router wiring, SW/native resume hooks
android/
  app/src/main/java/com/fueltracker/app/backgroundlocation/
    BackgroundLocationPlugin.kt   JS-facing Capacitor plugin (start/stop/permissions/drain)
    LocationForegroundService.kt Foreground service doing the actual tracking
    PingStore.kt                  SQLite queue the service writes to
    BootReceiver.kt               Resumes tracking after a reboot
    TrackingPrefs.kt              Remembers whether tracking should be on
```

## Timeline algorithm

`src/location/timeline.ts` groups a day's pings into **Stops** (dwelling
within ~150m for 5+ minutes) and **Trips** (movement between stops), the
same two concepts Google Maps Timeline calls "visits" and "drives". It's a
simplified stay-point detection: no reverse geocoding (no API key
configured), so stops show coordinates rather than place names — pointing a
geocoding API at the stored `lat`/`lng` would be a reasonable next step for
whoever picks this up.

## Development

Requires Node 20+.

```bash
npm install
npm run dev        # local dev server for the PWA
npm run build       # type-check + production build to dist/
```

The dev server runs in a plain browser tab, so background tracking there is
always the page-visible-only fallback — that's expected, not a bug.

## Building the Android APK

Requires Android Studio (or the Android SDK + a JDK) installed locally —
this was scaffolded in a sandboxed environment with neither, so the native
project has not been compiled. `npm run build` (TypeScript/Vite) **was**
verified here.

```bash
npm run cap:sync           # build the web app, then copy it into android/
npx cap open android       # opens the project in Android Studio, or:
cd android && ./gradlew assembleDebug   # builds an unsigned debug APK directly
```

Re-run `npm run cap:sync` after any change under `src/` before rebuilding
the APK — the native project embeds a copy of `dist/`, it doesn't read
`src/` directly.

### Permissions the Android app asks for

Requested from Settings, in this order (Android requires background
location to be requested separately, after foreground):

1. **Foreground location** (fine + coarse) — needed to get any position at all.
2. **Notifications** (Android 13+) — so the required "tracking is active"
   notification actually shows.
3. **Background location** ("Allow all the time") — needed for the service
   to keep receiving updates once the app isn't in the foreground. On
   Android 11+, the system replaces the usual dialog with a prompt that
   sends the user to system Settings to pick this manually — that's
   platform behavior, not something this app can skip.

### Known platform caveats

- Some OEMs (Xiaomi, Huawei, Samsung, OnePlus, ...) apply extra background
  battery restrictions beyond stock Android and can kill the tracking
  service anyway. Users on those phones may need to manually exempt Fuel
  Tracker from battery optimization. Google Maps runs into the same issue.
- This environment's outbound network policy blocks `dl.google.com`, so
  Gradle dependency resolution (Android Gradle Plugin, Play Services
  Location) couldn't be exercised here either — build it somewhere with
  normal internet access.

## Icons

`public/icons/` and the notification's small icon are generated
programmatically (`scripts/gen-icons.mjs`, and a plain vector drawable for
the notification) since no design assets were provided. Swap in real
artwork whenever you have some — there's no other dependency on the current
placeholders.
