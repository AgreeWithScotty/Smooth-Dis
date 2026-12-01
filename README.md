# Smooth Disney+

## Requested genre-menu removals

Version **0.6.12-genre-menu-private** removes Audio Description, Sports, Stories
Matter, Genres, Music Videos and Shorts from the genre menu. Remaining provider
entries keep their order, artwork and browse actions. The arc, artwork rendering,
scrolling, sign-in and player are unchanged.

- [Signed APK](packages/android-tv/0.6.12/Disney-Hulu-Login-Private-0.6.12.apk)
- [Android source and sign-in instructions](source/android-tv/README.md)
- [Build instructions](source/android-tv/BUILDING.md)
- [Arc layout lock](source/android-tv/design/ARC_LAYOUT_LOCK.json)
- [Exact verification scope](source/android-tv/evidence/validation.json)

The actual account menu had 17 remaining entries, all checked forward/backward.
Retained catalog navigation, Back and original arc pixels passed. Prior licensed
playback is recorded separately; no stream was retested for this menu-only change.
Main/testing development upload only; no release promotion.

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
