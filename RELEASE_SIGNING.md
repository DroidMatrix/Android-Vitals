# Release signing

Release APKs use the original signing key, preserved in a protected release keystore to maintain update compatibility. Never commit the keystore or its passwords, and never share them in issues or logs.

On the maintainer's machine, the signing properties are stored outside the repository at `~/.config/android-vitals-signing/original-signing.properties`; this file points to the private PKCS#12 keystore. Both files should be accessible only to the maintainer. To use a different location, set `ANDROID_VITALS_SIGNING_PROPERTIES` to the properties file path. The properties keys are `storeFile`, `storePassword`, `keyAlias`, and `keyPassword`.

Build with `./gradlew assembleRelease` and verify the signing certificate and package metadata with Android SDK `apksigner verify --print-certs` and `aapt dump badging` before publishing. Builds without release credentials must fail rather than silently using a debug key.

Back up both the keystore and its credentials together in secure, separate storage controlled by the project owner. Losing either prevents future updates signed by this key. Restrict access and do not place them in the repository or public release artifacts. For CI, provide the same keystore and properties through a protected secret store; do not generate a new signing key for each build.

## Compatibility

Version 0.1.0 and the 0.1.x alphas use the original signing certificate. The original key was created as a debug key and is now stored in a password-protected keystore outside the repository. Back up this keystore and its credentials securely. The isolated 0.2.0-alpha.1 build used a different key; users who installed it must back up app data and uninstall it before installing a build signed with the original key. Android's updater cannot change signing identities in place without a configured signing-key rotation.
