# Smooth Disney+

## Android TV app — Smooth Disney+

Combined Disney+/Hulu app, version **0.6.0-rail-private**, using Disney+ as the
initial provider and the supplied circular UI concepts. Content cards now use
one frameless left-hand rail, with provider pages and artwork preloaded ahead
of scrolling. Finite collections stop at their actual provider end.

- [Signed UI APK](packages/android-tv/0.6.0/Disney-Hulu-Login-Private-0.6.0.apk)
- [Android source and sign-in instructions](source/android-tv/README.md)
- [Build instructions](source/android-tv/BUILDING.md)
- [Observed UI data and field mappings](source/android-tv/UI_DATA_MAP.md)
- [Real-service verification summary](source/android-tv/evidence/validation.json)

Collection and Continue Watching cards appear only on the left. Up/Down scrolls
continuously without gallery page buttons; new pages append without focus resets.
All app controls and focus states are borderless, and remote Back replaces
on-screen Back buttons. The supplied Smooth Disney+ wordmark replaces the earlier app branding. The
first screen after sign-in shows the actual active profile avatar and a right-hand
For You/Disney+/Hulu/ESPN/Watchlist/Continue Watching menu without content cards.
Disney+ opens the curved brand screen. The nearly full-height browsing circle opens details
and shows the actual transparent title logo (text fallback) and metadata inside
its bottom edge; no arrow button is needed. The main screen directly shows Sign in or Sign out according to session state.
The profile image opens a chooser popup. There is no intermediate account screen,
no on-screen Back button and no control frames or focus boxes.
Disney categories, collection/title details, Continue Watching, season tabs and
episodes share the new styling. Play uses provider actions and Android's native
Widevine CDM through Media3. Optional trailer, Watchlist and progress controls
use actual provider context. Real Widevine movie playback, remote controls and Back were checked on the
Android TV compatibility emulator. UI, pairing and movie results are recorded
separately in the validation receipt. Earlier login/profile/browsing checks
passed according to the user. Development uploads target main and testing;
no release promotion is included.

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

