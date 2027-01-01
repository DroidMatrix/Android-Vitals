# Android Vitals

<p align="center">
  <img src="assets/logo.png" alt="Android Vitals logo" width="240">
</p>

Android Vitals is an open-source project for exploring Android device performance and helping users understand lag, memory use, and other device health signals.

## Project status

Android Vitals is in the planning stage. Features, installation instructions, and supported Android versions will be documented as development progresses.

## Contributing

Ideas, bug reports, and contributions are welcome. Open an issue to start a discussion.

## Alpha

The Kotlin Android app displays a centered greeting and checks GitHub for releases, including prereleases. It downloads the release APK, checks the package, version and signing certificate, then opens the Android installer for user confirmation. The first update from alpha 1 or 2 must be downloaded from GitHub because those versions open the releases page. This alpha is a debug-signed build intended for early testing; future builds signed with a different key cannot update it in place.

Build with Android SDK 35 and JDK 17: `./gradlew assembleDebug`.

The alpha navigation bar uses [Haze](https://github.com/chrisbanes/haze) for its frosted effect and adapted [Lucide](https://lucide.dev/) icons (see `LUCIDE-LICENSE`). Dashboard shows device information and cards for RAM, storage, battery, and battery temperature. The memory card displays physical RAM, swap, and ZRAM details where available. Values refresh when opening the dashboard. Settings contains the app version and update control. The Process tab was removed because Android restricts process visibility without additional access.

Settings saves the update channel locally: Stable only excludes prereleases; Include alpha includes stable and alpha releases. Existing installations default to Include alpha.
