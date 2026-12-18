# Browsing performance — 0.7.8

The December 18 repair uses a process-wide OkHttp pool for provider JSON and
artwork, automatic gzip, a bounded profile-scoped catalog cache, incremental
catalog batches, deferred optional watch-state reads, asynchronous disk artwork
decoding/persistence and reserved visible-artwork workers. Superseded idempotent reads can
be canceled without canceling in-flight authentication token rotation. Playback
manifests, native DRM/license handling and selected stream actions are preserved.

Catalogs use actual returned inline titles where available. Otherwise they
return after a matching source produces titles, retaining the full provider
cursor for subsequent prefetch. Provider identifiers, compound set parameters,
classification, scope and query limits remain intact. No runtime cutoff or
guessed provider URL was introduced. Metadata-only genre setup avoids decoding
title previews and is warmed before other idle catalog roots.

The memory catalog cache expires after two minutes and is bounded to 64 entries
and 5,000 rows. Its scope includes the freshly verified profile, avatar,
restrictions, region, language and maturity context. Read-only catalog operations
can reuse a verified profile snapshot for 30 seconds. Playback and profile
selection retain independent fresh checks. Sign-out, profile/context changes
and Watchlist mutation attempts invalidate the relevant cache. Presentation data
does not grant authentication, and the cache does not persist media URLs/tokens.

Image sizing modifies only an existing unsigned Disney CDN scale URL. Signed,
unknown and explicitly height-constrained URLs remain intact. Opaque title art
requests JPEG and a bounded width; studio art and title logos preserve alpha.
Decoded/disk caches remain bounded. Two poster and two hero workers remain
available while four workers prepare distant art. Current matching artwork is
prepared ahead; another title's image is never retained as its replacement.

Fresh bitmaps are delivered before disk persistence. A low-priority writer has
a 16-task/eight-MiB queue; an intentional skip never blocks display. Cache size
is indexed off the UI thread once per loader, with bounded trimming only at the
128-MiB limit toward 112 MiB. The old per-image full-directory scan and blocking
write are removed. Actual writes, skips, trimming and failures are diagnosed.

Long seasons show their first page immediately and append ahead of selection.
The real Bluey Season 1 check opened 40 episodes, appended 12 more at selection
28 without moving focus, reached 46 distinct episode selections, and restored
the exact season and show on Back. The row styling and playback actions retain
their original source. Every locked arc section and reference asset is unchanged.

## Measured native loading

Three repetitions of each journey were measured before and after on the retained
authorized API 36 TV emulator. Times run from the real input command through
native actionable-screen observation, including ADB/polling overhead. Disk art
was retained; a cold process is not an empty disk cache. Genre-menu measurements
include cache hits/misses and are not an isolated uncached-menu benchmark.

| Journey | 0.7.7 median | 0.7.8 median |
|---|---:|---:|
| Marvel first entry | 1.672 s | 1.344 s |
| Marvel revisit | 1.734 s | 0.469 s |
| Comedy first entry | 1.015 s | 0.515 s |
| Comedy revisit | 0.906 s | 0.469 s |
| Hulu studios first entry | 1.890 s | 1.609 s |
| Hulu studios revisit | 1.672 s | 0.407 s |
| ABC first entry | 1.953 s | 0.547 s |
| ABC revisit | 1.796 s | 0.469 s |
| Search results | 2.516 s | 1.187 s |
| Cold signed-in main menu | 1.593 s | 1.687 s |

Cold-main samples were 1.609, 1.687 and 2.765 seconds after the change. Startup is
reported without an improvement claim; no authentication check was removed to
obtain a faster number. Search includes text dispatch, dialog/keyboard dismissal
and debounce. An actionable screen does not imply all offscreen art is loaded.

The measured new run recorded 110 API calls, 104 connection reuses, six TLS
handshakes and 95 gzip responses. Baseline TLS handshakes were not instrumented;
do not claim it established a fresh TLS connection per request. Cached catalog
operations displayed without API requests and recorded 25–49 ms from job start
to the next UI frame. Those app diagnostics exclude host input/polling overhead
and cannot be substituted for the native times above. Timing-run artwork came
from retained disk cache; the full regression run separately records actual new
artwork requests, decoded dimensions and native bitmap presentation.
The fresh-art check uses actual additional provider titles with the disk cache
retained. An emulator cache-only shell command timed out; that attempt is
archived and is not counted as cache clearance or as a passing test.
The matching-APK fresh-art phase downloaded and decoded 156 new images, delivered
all 156 before disk persistence, and recorded 156 successful off-UI writes with
zero artwork HTTP failures. Its one directory index scanned 3,314 files in
128 ms off the UI thread; that scan no longer holds up bitmap delivery.

## Evidence and limits

`evidence/releases/0.7.8/account-check/loading-speed-verification.json` contains
every sample, comparison hash, cache/transport facts, limits and original
Content-URI report receipts. `performance-baseline.json` and
`performance-final.json` retain the native journeys. The final performance
verification additionally requires the matching-APK playback/navigation/studio/
genre run, accepted licenses, advancing decoded frames and real completion.
That final run passed 390 checks across 22 stages, including all six Disney
studios, 22 Hulu studio/network entries and 31 visible genres. A focused real
Finding Nemo description check held the screen open eight seconds and captured
the trailer's first playing frame with the circle hidden and controls above it.
Original reports preserve their full contents; assertions use the exact APK and
recorded run cutoff, excluding earlier prototypes of the same version.

Physical TV performance, L1/HDR output, fresh authentication, protected other
profiles, live events and injected outages are outside this emulator evidence.
History is local per profile; cloud synchronization is not claimed. Dependencies
and toolchain versions are unchanged; OkHttp 5.5.1 was reverified from its
published Maven metadata December 18. Other receipts retain their original dates.

The existing GitHub Build APK workflow skips compilation when a Gradle wrapper
is absent. A green result from that workflow is not counted as a build. Local
debug/release compilation, both lint variants, exact installed APK checks and
real provider/native evidence are recorded separately. Publication workflows
remain manual and are not dispatched; delivery is main/testing development only.

References: [Android HTTP performance](https://developer.android.com/reference/java/net/HttpURLConnection#performance),
[Android worker threads](https://developer.android.com/topic/performance/threads),
[OkHttp connection events](https://github.com/lysine-dev/okhttp/blob/main/docs/features/events.md),
[published OkHttp metadata](https://repo.maven.apache.org/maven2/com/squareup/okhttp3/okhttp/maven-metadata.xml).
