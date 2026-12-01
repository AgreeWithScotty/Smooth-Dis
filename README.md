# Smooth Disney+

## Hulu studios with transparent logos

Version **0.6.2-hulu-studios-private** opens Hulu's actual Studios and Networks
collection as a circular studio menu. Transparent logos follow the same visible
curved guide used by genres, with a consistent gap and tangent rotation. Studio
names are the fallback. Left/Right reaches every returned studio; remote Back
restores the selected studio after browsing its catalog.

- [Signed APK](packages/android-tv/0.6.2/Disney-Hulu-Login-Private-0.6.2.apk)
- [Android source and sign-in instructions](source/android-tv/README.md)
- [Build instructions](source/android-tv/BUILDING.md)
- [Observed UI data and field mappings](source/android-tv/UI_DATA_MAP.md)
- [Exact verification scope](source/android-tv/evidence/validation.json)

Actual signed-in Hulu studio discovery, transparent artwork, every returned
studio, sample catalogs and Back were checked. No new streaming result is claimed;
the prior licensed-playback proof is identified separately in the validation.
Development uploads target main and testing; no release promotion.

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
