# Android Vitals

<p align="center">
  <img src="assets/logo.png" alt="Android Vitals logo" width="240">
</p>

Android Vitals is an open-source project for exploring Android device performance and helping users understand lag, memory use, and other device health signals.

## Project status

Android Vitals is available for Android 8.0 (API 26) and later. Download the APK from the GitHub releases page.

## Contributing

Ideas, bug reports, and contributions are welcome. Open an issue to start a discussion.

## Updates and builds

The app checks GitHub for stable releases and, when enabled, alpha releases. It downloads the release APK, checks the package, version and signing certificate, then opens the Android installer for user confirmation. The first update from alpha 1 or 2 must be downloaded from GitHub because those versions open the releases page. Releases use the original signing certificate for compatibility with 0.1.0. The separate 0.2.0-alpha.1 build used a different certificate; see [release signing](RELEASE_SIGNING.md).

Build with Android SDK 35 and JDK 17: `./gradlew assembleRelease`.

The navigation bar uses [Haze](https://github.com/chrisbanes/haze) for its frosted effect and adapted [Lucide](https://lucide.dev/) icons (see `LUCIDE-LICENSE`). Dashboard shows device information and cards for RAM, storage, battery, and battery temperature. The memory card displays physical RAM, swap, and ZRAM details where available. Values refresh when opening the dashboard. Settings contains the app version and update control. The Process tab was removed because Android restricts process visibility without additional access.

Settings saves the update channel locally: Stable only excludes prereleases; Include alpha includes stable and alpha releases. Existing installations default to Include alpha.

The battery home-screen widget can be resized to show charge, status, and temperature. It refreshes periodically, when power connects or disconnects, and when tapped; readings are not continuously live.

The discharge estimate uses the phone's charge counter and recent reported average current. It requires at least three spaced readings, shows a learning or unavailable state otherwise, and is only an approximation. Readings are collected when the dashboard or widget refreshes; they are not sampled continuously.
