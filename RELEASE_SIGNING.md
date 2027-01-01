# Release signing

Release APKs use a dedicated signing key. Never commit the keystore or its passwords, and never share them in issues or logs.

On the maintainer's machine, the signing properties are stored outside the repository at `~/.config/android-vitals-signing/signing.properties`; this file points to the private PKCS#12 keystore. Both files should be accessible only to the maintainer. To use a different location, set `ANDROID_VITALS_SIGNING_PROPERTIES` to the properties file path. The properties keys are `storeFile`, `storePassword`, `keyAlias`, and `keyPassword`.

Build with `./gradlew assembleRelease` and verify the signing certificate and package metadata with Android SDK `apksigner verify --print-certs` and `aapt dump badging` before publishing. Builds without release credentials must fail rather than silently using a debug key.

Back up both the keystore and its credentials together in secure, separate storage controlled by the project owner. Losing either prevents future updates signed by this key. Restrict access and do not place them in the repository or public release artifacts. For CI, provide the same keystore and properties through a protected secret store; do not generate a new signing key for each build.

## Migration from 0.1.0 and earlier

Existing public builds were signed with a different debug key. Android will reject an in-place update signed only with the new key, and the existing in-app updater checks for matching signing certificates. Users must back up any app data, uninstall the old build, then install a release signed with the new key. Uninstalling removes local app data. Do not publish a new-key build as though existing installations can update in place. Android signing-key rotation may be investigated separately, but it is not configured here.
