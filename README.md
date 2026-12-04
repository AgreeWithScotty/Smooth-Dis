# Smooth Disney+

## Streaming behavior audit

Version **0.7.0-streaming-basics-private** adds real Disney/Hulu search, Restart,
per-profile saved positions and Continue Watching, remembered audio/subtitles,
playback settings, retained paused playback after Home and actionable recovery.
Watchlist changes refresh their parent list. Shows open to seasons and episodes;
Back restores selection, dismisses visible player controls first, and actual media
completion returns to its menu automatically. The locked arc remains unchanged.

- [Signed APK](packages/android-tv/0.7.0/Disney-Hulu-Login-Private-0.7.0.apk)
- [Android source and sign-in instructions](source/android-tv/README.md)
- [Build instructions](source/android-tv/BUILDING.md)
- [Behavior audit and research](source/android-tv/design/STREAMING_BEHAVIOR_AUDIT.md)
- [Exact real-run verification and limits](source/android-tv/evidence/validation.json)
- [Arc layout lock](source/android-tv/design/ARC_LAYOUT_LOCK.json)

The configured Disney progress-write endpoint returns HTTP 404. Resume/history
are retained on this TV; cloud synchronization is not claimed. The authorized
emulator account is preserved. No protected media or account credentials were
captured or uploaded. Main/testing development only; no public release.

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
