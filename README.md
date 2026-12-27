# Free Car TV

A simple Android app for BYD (DiLink) car touchscreens that gives you a big-button
home screen of free, ad-supported streaming services, and opens each one in a
fullscreen in-app browser — the same approach as a simple YouTube shortcut app,
just extended to a small grid of channels.

## What's included out of the box

Every preset tile points at the broadcaster's **own** official stream — either
its website or its official YouTube channel. No third-party rebroadcasts.

### القنوات العربية · Arabic, Iraqi & Kurdish

| Tile | Source |
| --- | --- |
| MBC / شاهد | Shahid's free ad-supported tier (MBC live channels + 30 FAST channels) |
| العربية | Al Arabiya live |
| الجزيرة مباشر | Al Jazeera Mubasher official YouTube live |
| الشرقية | Al Sharqiya (Iraq) official live page |
| سبيستون | Spacetoon Go (free tier, account required) |
| كرتون نتورك | Cartoon Network Arabic official YouTube channel |
| رووداو | Rudaw live TV |
| كوردستان24 | Kurdistan 24 live |

Note on **Cartoon Network**: there is no official free *live* web stream — the
channel is free-to-air on Nilesat/Arabsat and otherwise carried by paid TV
(OSN, beIN). The tile opens its official YouTube channel, which is the free,
legal online option. **Spacetoon Go** and **Shahid** are freemium: a free
ad-supported catalogue plus a paid tier for the rest.

### رياضة · Sports

| Tile | Source |
| --- | --- |
| الرياضية العراقية | Al Iraqiya Sports (Iraqi Media Network), free |
| الكأس | Al Kass (Qatar), free-to-air |
| دبي الرياضية | Dubai Sports via AWAAN |
| أبوظبي الرياضية | Abu Dhabi Sports |
| beIN SPORTS XTRA | beIN's own free channel on Pluto TV — **US only** |
| FIFA+ | FIFA's free live football and archive |

**beIN Sports premium is not included and will not be.** The beIN channels
carrying the Champions League, Premier League and Ligue 1 in MENA are
subscription-only; there is no free legal source for them. The tiles above are
free-to-air Arab sports broadcasters plus beIN's own free XTRA channel.

### International

YouTube, Pluto TV, Tubi, Plex, The Roku Channel, Samsung TV Plus — all free and
ad-supported, though several are US-only.

Use the **+ Add Channel** tile for any other legal streaming site you have
access to, and long-press a tile you added to remove it.

This app does **not** include, or link to, pirated IPTV playlists or unlicensed
cable/satellite rebroadcasts — those aren't legal to redistribute, so they're
not part of this project.

Broadcasters do move their live-page URLs around. If a tile stops loading,
re-add it as a custom channel with the current address.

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

## Changing channels without re-installing

The channel list lives in **`app/src/main/assets/channels.json`**, not in the
code. On launch the app draws the grid from its cached copy (or the copy bundled
in the APK), then refreshes from a URL in the background. Edit that one file and
the car picks up the change on its next start — no rebuild, no USB, no re-install.

Tap **⟳ Channels** on the home screen to see when the list last updated, change
the source address, or force an update now.

The default source is this repo's raw `channels.json`. **A private repository's
raw URL needs a token, so the refresh will fail silently while this repo is
private** — the app just keeps using the built-in list. To make remote updates
work, either make the repo public, or put `channels.json` somewhere publicly
reachable (a public Gist works) and paste that address into ⟳ Channels.

Format:

```json
{
  "sections": [
    {
      "title": "Section heading",
      "channels": [
        { "name": "Tile name", "url": "https://…", "subtitle": "small text", "color": "#0E2C55" }
      ]
    }
  ]
}
```

`name` and `url` are required; `subtitle` and `color` are optional. Only
`http://` and `https://` addresses are accepted. A malformed entry is skipped
rather than breaking the whole list, and a failed or unparseable download leaves
the previous list in place.

## Development

Standard Gradle/Android Studio project (Kotlin, AGP 8.5.2, minSdk 21).

```
./gradlew assembleDebug
```

To build on your own machine instead of GitHub Actions, see
**[BUILD-LOCAL.md](BUILD-LOCAL.md)** — step-by-step for Android Studio or the
command line.

Channel list lives in `app/src/main/assets/channels.json` (see above).
`ChannelStore.kt` now only holds the channels added on the device itself.
