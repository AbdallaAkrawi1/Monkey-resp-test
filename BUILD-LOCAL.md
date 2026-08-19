# Building the APK on your own computer

You don't need GitHub for this. Two ways — pick the first one unless you're
comfortable in a terminal.

Before either: you need **internet on the build machine for the first build**,
because Android's SDK, Gradle and the libraries get downloaded then. After the
first successful build, later builds work offline. Budget about **10 GB** of
free disk space.

---

## Option 1 — Android Studio (recommended)

1. **Install Android Studio** — free, from https://developer.android.com/studio
   (Windows, macOS or Linux). Accept the default setup wizard; it installs the
   Android SDK for you.

2. **Get the project onto your machine.** Either:
   - On the repo page: **Code → Download ZIP**, then unzip it, or
   - `git clone https://github.com/AbdallaAkrawi1/Monkey-resp-test.git`

3. **Open it**: Android Studio → *Open* → select the project folder (the one
   containing `settings.gradle`). Wait for "Gradle sync" to finish at the
   bottom — first time this takes several minutes while it downloads things.

4. **Build**: menu **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

5. When it finishes, a notification says *locate*. The file is at:

   ```
   app/build/outputs/apk/debug/app-debug.apk
   ```

Copy that onto a USB stick and install it in the car as before.

---

## Option 2 — Command line, no Android Studio

1. **Install JDK 17** (Temurin/OpenJDK 17). Check with `java -version`.

2. **Install the Android SDK command-line tools** from
   https://developer.android.com/studio#command-line-tools-only, unzip to a
   folder, and point `ANDROID_HOME` at it.

3. Install the pieces this project needs and accept the licences:

   ```bash
   sdkmanager --install "platforms;android-34" "build-tools;34.0.0" "platform-tools"
   sdkmanager --licenses
   ```

4. From the project folder:

   ```bash
   ./gradlew assembleDebug          # macOS / Linux
   gradlew.bat assembleDebug        # Windows
   ```

   The APK lands in `app/build/outputs/apk/debug/`.

If Gradle can't find the SDK, create a file called `local.properties` in the
project root containing the path, for example:

```
sdk.dir=C\:\\Users\\YourName\\AppData\\Local\\Android\\Sdk
```

(On macOS/Linux it's usually `sdk.dir=/Users/yourname/Library/Android/sdk` or
`/home/yourname/Android/Sdk`.)

---

## Changing the channels yourself

Two ways, and the first one needs no rebuild at all:

- **On the car screen** — tap **+ Add Channel**, give it a name and a web
  address. Long-press a channel you added to remove it. These are saved on the
  device.

- **In the code** — edit
  `app/src/main/java/com/freecartv/app/ChannelStore.kt`. Each entry is:

  ```kotlin
  Channel(
      "اسم القناة",                    // name shown on the tile
      "https://example.com/live",     // page to open
      "subtitle text",                // small text under the name
      "#0E2C55"                       // tile colour
  )
  ```

  Add or delete lines in `arabicChannels`, `sportsChannels` or
  `internationalChannels`, then rebuild.

---

## A note on "debug" APKs

`assembleDebug` produces an unsigned-for-release, debug-signed APK. That's fine
for installing on your own car screen. If you ever want a **release** build
(`assembleRelease`), Android requires you to create a signing key first —
otherwise the release APK won't install. The debug build is the simpler path
and behaves identically for this app.
