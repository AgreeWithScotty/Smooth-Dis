# Persistent browsing performance — 0.7.9

The follow-up adds the five requested changes without changing the complete arc,
UI/rail renderer, remote mappings, native player, DRM/license/media clients,
existing catalog parser/classification, session storage or watch-time formatter.
The source guard compares those complete files and playback selection with 0.7.8.

## Transport

The shared provider/artwork clients use system DNS results, retaining IPv4
addresses when an A record is present and using IPv6 when no A record exists.
Connect timeout is seven seconds. Read timeout is eight seconds, also bounding
the TLS socket read; this budget applies to provider JSON and artwork bodies.
Native streaming/license clients retain their original timeouts and transport.

One application-level retry is allowed only for a SocketTimeoutException during
an unfinished TLS handshake before request headers started. Cancellation,
navigation abandonment, response timeouts, HTTP errors and certificate errors
do not receive this retry. Generic connection retries remain disabled. The same
call and cancellation hooks cover both attempts. Reports contain redacted routes,
attempt IDs, address family, DNS/connect/TLS timings, headers-started state,
retry count and timeout budgets; certificates and credentials are unchanged.

## Navigation and catalog persistence

Parsed global navigation and actual deeplink-to-page mappings are retained in
the verified profile's encrypted cache. Mappings come only from Disney's browse
actions. A cached mapping bypasses deeplink resolution. A missing cached page
revalidates the same original deeplink once; it never substitutes another source.
The existing encrypted main-menu cache also retains destination actions.

Recent catalog pages/rails are fresh for two minutes and usable for ten minutes.
Older retained pages display first and refresh in the background. Existing visible
rows and selection remain stable; a fresh result can append to a visible rail.
Studio/genre arcs are not redrawn by that refresh. Authentication/profile/context
verification precedes cache use. Scope includes the profile, avatar, PIN/Junior
restrictions, country, language and maturity. Context changes/sign-out invalidate
the namespace and fence obsolete writers. Cache data never grants authentication.

Records contain parsed presentation fields, catalog references, complete scalar
parameters, pagination/feed cursors, genre maps and format selection. Opaque
Watchlist action/page context is omitted, and entity details remain in RAM with
the original two-minute lifetime. Tokens, sessions and media/license URLs are not
catalog records. Recognized signed artwork records are skipped. Records use
Android Keystore AES-GCM; serialization, gzip, encryption and writes occur on a
bounded background writer before atomic file replacement. Reads/decode stay off
the UI thread. The disk limit is 96 records/12 MiB, trimmed toward 80/10 MiB;
individual records are bounded to 2 MiB plain/256 KB compressed. The queue has
16 slots and an eight-MiB estimate bound. RAM remains bounded to 64/5,000 rows.

Watchlist mutation attempts invalidate Watchlist reads and discard opaque cached
entity actions. Each local playback save invalidates Continue Watching reads,
including across process restarts. Local per-profile timelines retain priority.
This does not claim provider cloud progress synchronization.

## Launch warming

Five workers warm For You and its first rail, Disney brands, Hulu studios,
Genres and Watchlist. They use short-lived read-only snapshots prepared on the
process-wide account executor. Workers do not refresh/persist authentication;
token rotation and profile selection remain serialized. Profile/epoch/context,
scene and generation checks fence results. Navigation cancels obsolete reads.
Warm work does not disable controls or introduce loading text. Actual diagnostic
events record overlapping readers and distinguish disk/memory/stale reads.

## Artwork

Supported unsigned BAMGrid scale URLs use 400-pixel JPEG poster cards, 900-pixel
JPEG title/orb art, and explicit 500-pixel PNG title/studio logos. Signed, unknown
and explicitly height-constrained URLs retain their provider form. Studio art
keeps alpha. The original crop/blend/fitting code and every arc coordinate remain
byte-identical. Menu-cache schema four rebuilds older sizing metadata.

## Measurements and limits

| Journey | 0.7.8 median | 0.7.9 median |
|---|---:|---:|
| Cold signed-in main | 1.687 s | 1.360 s |
| Marvel after process restart | 1.344 s | 0.625 s |
| Marvel same-process revisit | 0.469 s | 0.500 s |
| Genres menu | 0.453 s | 0.468 s |
| Comedy first entry | 0.515 s | 0.609 s |
| Comedy revisit | 0.469 s | 0.547 s |
| Hulu studios after restart | 1.609 s | 0.437 s |
| Hulu studios revisit | 0.407 s | 0.391 s |
| ABC first entry | 0.547 s | 0.578 s |
| ABC revisit | 0.469 s | 0.516 s |
| Search | 1.187 s | 0.937 s |

The adjacent packaged loading table and `loading-speed-verification.json` retain
every before/after sample. Three repeats per journey used the retained authorized
API 36 TV emulator. Input-to-named-actionable-control times include ADB/polling.
Disk artwork and recently browsed catalogs were retained. This tests recent-page
relaunches, not a first-ever install, empty cache or physical TV performance.
Some medians near the native polling floor increased; all cases are reported.

Real runs show encrypted disk reads, compressed writes, stale reads after natural
two-minute aging, selection-preserving quiet refresh and five overlapping workers.
The available network did not reproduce an IPv6 TLS stall, IPv6-only resolution
or a timeout retry; those branches are source-reviewed, not claimed as observed
outage recovery. There is no isolated ten-minute-expiry or injected-outage test.
The matching-APK audit passed 409 checks across 23 stages, including all six
Disney studios, 22 Hulu studio/network entries and 31 visible genres. Two native
players accepted licenses and decoded advancing video beyond the clear lead;
both actual ends returned once to their menus. The live Watchlist check removed
and re-added an existing member, received provider acknowledgements and reopened
the list with that original title. All final package gates passed.

Earlier prototype measurements and events remain historical evidence. Current
assertions use the exact installed APK and final-run cutoff. Original exported
reports are retained verbatim with Content-URI permission/byte/hash receipts.

OkHttp 5.5.1 was reverified from published Maven metadata December 19, 2026.
Dependencies/toolchain are unchanged; older receipts retain their original dates.
The GitHub wrapper-missing workflow skip is not remote compilation proof. Actual
local debug/release builds, lint and signed-emulator runs establish this build.
Only main/testing development delivery is authorized; no publication workflow runs.

References: [OkHttp DNS contract](https://github.com/lysine-dev/okhttp/blob/main/okhttp/src/commonJvmAndroid/kotlin/okhttp3/Dns.kt),
[OkHttp retry handling](https://github.com/lysine-dev/okhttp/blob/main/okhttp/src/commonJvmAndroid/kotlin/okhttp3/internal/http/RetryAndFollowUpInterceptor.kt),
[published release metadata](https://repo.maven.apache.org/maven2/com/squareup/okhttp3/okhttp/maven-metadata.xml).

A supplementary observer initially waited for status text outside the TV canvas.
Both original provider edits were already acknowledged and membership restored.
The corrected check observes settled native controls and original acknowledgements.
That failed observer attempt is retained as historical evidence; runtime code
was unchanged for the corrected check.
