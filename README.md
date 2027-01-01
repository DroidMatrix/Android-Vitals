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

The first Kotlin Android app displays a centered greeting and can check GitHub for releases, including prereleases. The update button opens the releases page; Android handles downloading and installing an APK. This alpha is a debug-signed build intended for early testing; future builds signed with a different key cannot update it in place.

Build with Android SDK 35 and JDK 17: `./gradlew assembleDebug`.

The alpha navigation bar uses [Haze](https://github.com/chrisbanes/haze) for its frosted effect and adapted [Lucide](https://lucide.dev/) icons (see `LUCIDE-LICENSE`). The three tabs currently change the selection only; their screens are not implemented yet.
