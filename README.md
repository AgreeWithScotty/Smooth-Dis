# Smooth Disney+

## Trailers behind title descriptions

Version **0.6.14-background-trailer-private** starts the selected title's trailer behind
the description. The circle stays until a first video frame is playing, then
disappears. The text and controls remain above the shaded video and keep focus.
Titles without trailers keep their artwork. Leaving the screen or starting the
movie stops the preview. The top-anchored content rail and locked arc are intact.

- [Signed APK](packages/android-tv/0.6.14/Disney-Hulu-Login-Private-0.6.14.apk)
- [Android source and sign-in instructions](source/android-tv/README.md)
- [Build instructions](source/android-tv/BUILDING.md)
- [Arc layout lock](source/android-tv/design/ARC_LAYOUT_LOCK.json)
- [Exact verification scope](source/android-tv/evidence/validation.json)

Real account checks verified licensed trailer and movie frames, advancing video,
the artwork/focus transition, Back and background/return. Exact evidence and
limits are linked above. Main/testing development upload only; no release promotion.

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
