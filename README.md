# Smooth Dis

## Android TV app — development profile/data build

Combined Disney+/Hulu app, version **0.2.0-profiles-private**, using Disney+ as the
initial provider. The final UI is being designed separately.

- [Signed profile/data APK](packages/android-tv/0.2.0/Disney-Hulu-Login-Private-0.2.0.apk)
- [Android source and sign-in instructions](source/android-tv/README.md)
- [Build instructions](source/android-tv/BUILDING.md)
- [Observed UI data and field mappings](source/android-tv/UI_DATA_MAP.md)
- [Real-service verification summary](source/android-tv/evidence/validation.json)

TV-code generation, encrypted pairing, remote Cancel and diagnostic export were
verified. The user reported the 0.1.1 login test succeeded. This build adds profile
selection with PIN support and a bounded read-only home-title preview. Those new
authenticated paths require TV verification; playback is not implemented.
Development uploads target `main` and `testing`; no release promotion is included.

## Branches

- `main` = new builds
- `testing` = test channel
- `release` = public channel

Updates go `main` -> `testing` -> `release`, never straight to `release`.

## Downloads

- Test: https://github.com/AgreeWithScotty/Smooth-Dis/releases/download/testing/SmoothDis-testing.apk
- Public: https://github.com/AgreeWithScotty/Smooth-Dis/releases/latest/download/SmoothDis.apk

Pages: https://agreewithscotty.github.io/Smooth-Dis/

These release URLs stay empty until **Update repository** publishes an APK. Commit the signed file as `dist/SmoothDis-<version>.apk` on `testing` or `release`.

## Install with Downloader

1. On the Android TV, install **Downloader** by AFTVnews from the Play Store if it is not already installed.
2. Open Downloader.
3. Enter the test URL or the public URL above and start the download.
4. When the APK finishes, install it. If Android asks, allow Downloader to install unknown apps, then install again.
5. Open **Smooth Dis** from the app list.

## Actions

**Build APK** runs on pushes to `main` and `testing`, and manually. It succeeds with a notice when the branch has no Android project, or when the project has no Gradle wrapper yet.

**Update repository** runs manually from Actions (`workflow_dispatch` on `main`). It publishes the newest `dist/*.apk` on `testing` as the `testing` prerelease (`SmoothDis-testing.apk`, not Latest). When `release` has an APK, it publishes `v<version>` as Latest, including `SmoothDis.apk`.
