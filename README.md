# Smooth Disney+

IPv4-first provider/artwork DNS, bounded connect/TLS waits and a single pre-send TLS-timeout retry are implemented. Actual navigation/deeplink mappings and recent profile-scoped catalogs persist encrypted on disk. Catalogs use two-minute freshness and ten-minute retention with quiet refresh; Watchlist/Continue Watching invalidate on edits/saves. Five read-only launch workers run concurrently while authentication refresh remains serialized. Supported unsigned image scale URLs use 400px JPEG posters, 900px JPEG title art and 500px PNG logos. The exact arc, native player, remote, parser and renderer are unchanged.

| Native input to usable screen | Before | After |
|---|---:|---:|
| Cold signed-in main | 1.69s | 1.36s |
| Recent Marvel after restart | 1.34s | 0.62s |
| Hulu studios after restart | 1.61s | 0.44s |
| Search results | 1.19s | 0.94s |

Three samples per case on the retained signed-in TV emulator, including ADB/native polling overhead. Disk artwork was retained. These are measured emulator medians, not physical-TV guarantees. All medians, including slightly slower cases, are in the performance design notes.

## Remote controls and catalog corrections

Version **0.7.9-persistent-performance-private** implements documented minimal-remote playback:
Center plays/pauses, Left/Right seeks, held directions scrub, and Up/Down reveals
the controls. Explicit focus paths connect every screen region, and profile
popup cancellation returns to the avatar. Nested provider collection tiles are
expanded into actual titles, with pagination and selected collection scopes kept.
Shows open to seasons and episodes; Back restores selection, dismisses visible
player controls first, and actual completion returns to its menu automatically.
The locked arc remains unchanged. Selected studio logos and genre names keep their
normal colors; the underline alone indicates focus. Dedicated media keys also
route through the foreground system media session.

- [Signed APK](packages/android-tv/0.7.9/Disney-Hulu-Login-Private-0.7.9.apk)
- [Full source and redacted run evidence](packages/android-tv/0.7.9/Disney-Hulu-Login-Source-0.7.9.zip)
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
