# Browsing performance development build 0.7.9

IPv4-first provider/artwork DNS, bounded connect/TLS waits and a single pre-send TLS-timeout retry are implemented. Actual navigation/deeplink mappings and recent profile-scoped catalogs persist encrypted on disk. Catalogs use two-minute freshness and ten-minute retention with quiet refresh; Watchlist/Continue Watching invalidate on edits/saves. Five read-only launch workers run concurrently while authentication refresh remains serialized. Supported unsigned image scale URLs use 400px JPEG posters, 900px JPEG title art and 500px PNG logos. The exact arc, native player, remote, parser and renderer are unchanged.

| Native input to usable screen | Before | After |
|---|---:|---:|
| Cold signed-in main | 1.69s | 1.36s |
| Recent Marvel after restart | 1.34s | 0.62s |
| Hulu studios after restart | 1.61s | 0.44s |
| Search results | 1.19s | 0.94s |

Three samples per case on the retained signed-in TV emulator, including ADB/native polling overhead. Disk artwork was retained. These are measured emulator medians, not physical-TV guarantees. All medians, including slightly slower cases, are in the performance design notes.

Exact real-run evidence and limits: ../../../source/android-tv/evidence/validation.json. Main/testing development only; no release promotion.
