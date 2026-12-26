# Smooth Disney+

## Episode autoplay in 0.7.10

When an episode finishes, Smooth Disney+ starts the next playable episode in the show's order. The manual Next button remains available. Back and Stop still leave playback. At the end of a movie or when the next episode is unavailable, the player returns to the menu.

For episodes saved in Continue Watching before this update, start once from the season list so the player can remember the season. The app never treats the next title in Continue Watching as the next episode.

The Android TV emulator played the end of one episode and advanced to the next without remote input. Back selected the new episode and returned to the correct season. Pagination, season changes, resumed episodes and physical TV autoplay were not covered in this run.

- [Signed APK](packages/android-tv/0.7.10/Disney-Hulu-Login-Private-0.7.10.apk)
- [Full source and redacted run evidence](packages/android-tv/0.7.10/Disney-Hulu-Login-Source-0.7.10.zip)
- [Android source and sign-in instructions](source/android-tv/README.md)
- [Build instructions](source/android-tv/BUILDING.md)
- [Behavior audit and research](source/android-tv/design/STREAMING_BEHAVIOR_AUDIT.md)
- [Documented remote behavior](source/android-tv/design/REMOTE_BEHAVIOR_CONTRACT.md)
- [Exact real-run verification and limits](source/android-tv/evidence/validation.json)
- [Arc layout lock](source/android-tv/design/ARC_LAYOUT_LOCK.json)

Resume/history are retained on this TV; cloud synchronization is not claimed. The authorized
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



The test link points to the testing prerelease. A branch update and a prerelease asset update are separate steps.



## Install with Downloader



1. On the Android TV, install **Downloader** by AFTVnews from the Play Store if it is not already installed.

2. Open Downloader.

3. Enter the test URL or the public URL above and start the download.

4. When the APK finishes, install it. If Android asks, allow Downloader to install unknown apps, then install again.

5. Open **Smooth Dis** from the app list.



## Actions



**Build APK** runs on pushes to `main` and `testing`, and manually. It succeeds with a notice when the branch has no Android project, or when the project has no Gradle wrapper yet.



**Update repository** runs manually from Actions (`workflow_dispatch` on `main`). It publishes the newest versioned APK under `packages/android-tv` on `testing` as the `testing` prerelease (`SmoothDis-testing.apk`, not Latest). When `release` has an APK, it publishes `v<version>` as Latest, including `SmoothDis.apk`.
