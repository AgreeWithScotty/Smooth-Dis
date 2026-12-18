# Browsing performance development build 0.7.8

Catalog/session requests and artwork use one process-wide connection pool, with measured reuse and automatic gzip. Catalogs return an initial matching batch or actual inline previews without filling a 40-title waterfall. Verified profile-scoped catalog caching avoids repeat fetches on revisits; search no longer waits for six posters. Visible artwork has priority; disk decoding, writes and indexing stay off the UI thread. Long seasons append episodes ahead of focus. The full remote/player, hierarchy, studio and genre checks were rerun on the exact measured APK.

| Native input to usable screen | Before | After |
|---|---:|---:|
| Marvel revisit | 1.73s | 0.47s |
| Hulu studios revisit | 1.67s | 0.41s |
| ABC first entry | 1.95s | 0.55s |
| Search results | 2.52s | 1.19s |

Three samples per case on the retained signed-in TV emulator, including ADB/native polling overhead. Disk artwork was retained. These are measured emulator medians, not physical-TV guarantees. Cold-main startup is reported separately without an improvement claim.

Exact real-run evidence and limits: ../../../source/android-tv/evidence/validation.json. Main/testing development only; no release promotion.
