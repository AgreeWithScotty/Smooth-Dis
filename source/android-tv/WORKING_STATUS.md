# Working status — December 19, 2026 UTC

## Current: 0.7.9 persistent browsing performance

Signed build `0.7.9-persistent-performance-private` (code 36), APK SHA-256
`a6235d2ef8953bcbdd7343c70dadcc54228e67959b3deb25157890b8b72b0fd4`.
All 33 final native loading measurements pass. The exact-APK full provider/native
audit passed 409 checks across 23 stages: all six Disney studios, 22 Hulu
studio/network entries, 31 visible genres, licensed movie/episode playback with
advancing decoded frames, actual media completion, remote/Home/Back/exit/reopen,
libraries, filters, long seasons, background trailers and a reversible live
Watchlist edit. Both edits were acknowledged and the original member restored.

IPv4-first provider/artwork DNS, seven-second connect/eight-second TLS/read
budgets and one strictly pre-send TLS-timeout retry are implemented. Actual
global navigation and deeplink/page mappings persist. Recent profile-scoped
catalogs use encrypted/compressed disk records, two-minute freshness and ten-minute
retention, with quiet revalidation and fenced invalidations. Five read-only
workers warm For You, Disney brands, Hulu studios, Genres and Watchlist while
account refresh/profile mutations remain serialized. Unsigned supported scale
URLs request 400-pixel JPEG posters, 900-pixel JPEG title art and 500-pixel PNG logos.

The new live run has real disk reads, compressed writes, five concurrent readers
and selection-preserving stale refresh. Median recent Marvel entry after process
restart is 0.625 seconds versus 1.344 in 0.7.8; Hulu studios 0.437 versus 1.609;
Search 0.937 versus 1.187; cold signed-in main 1.360 versus 1.687. Some other
medians are 15–94 ms slower. Three samples per case include native/ADB polling
and retained artwork/catalogs; these are not empty-cache or physical-TV claims.

The complete UI/rail/remote/player/parser/artwork-renderer classes, session and
progress storage, native playback selection and every arc section/asset remain
unchanged from 0.7.8. `verify_persistent_source.py` and `build-snapshot.json` bind
that scope to the tested APK. Debug/release builds and both lint variants pass.
OkHttp 5.5.1 was reverified December 19; all dependencies/toolchain are unchanged.
Only main/testing development delivery is authorized. The existing wrapper-missing
GitHub workflow skip is not compilation proof. See `design/PERSISTENT_PERFORMANCE.md`.

## Historical December 18 status

# Working status — December 18, 2026

## Current: 0.7.8 browsing performance

Signed build `0.7.8-browsing-performance-private` (code 35), APK SHA-256
`0bafee8285803a7f19eb901bd8303ad167c60a70a3ad06fc0f2572c874138533`.
Real loading measurements passed 33 before and 33 after samples. The matching-APK
native/provider audit passed 390 checks across 22 stages: all six Disney studios,
22 Hulu studio/network entries and 31 visible genres, licensed movie/episode
playback with advancing decoded video, actual completion/return, remote controls,
Back/exit/reopen, filters, libraries, saved watch times, automatic long-season
paging, superseded search and the background trailer/circle fade.

Median Marvel revisits fell from 1.734 to 0.469 seconds, Hulu studio revisits from
1.672 to 0.407 seconds, ABC first entry from 1.953 to 0.547 seconds and Search
from 2.516 to 1.187 seconds. Cold signed-in main was 1.593 before / 1.687 after;
no startup improvement is claimed. These are three-sample API 36 TV emulator
measurements with retained disk art and native/ADB polling overhead, not physical
TV guarantees. All raw samples and original export receipts are retained.

Catalog/session JSON and artwork now use the process-wide connection pool and
gzip. Scoped memory caching, incremental first batches, deferred watch-state
hydration and priority artwork remove blocking work. Disk decoding, persistence
and amortized directory indexing/trimming run off the UI thread; fresh bitmaps
do not wait for disk writes. Long seasons append pages before focus reaches them.
The complete arc lock, native player/license/media source, remote mappings,
existing parser/classification/source parameters and encrypted account storage
are preserved. Source and APK are bound by `build-snapshot.json`.

Debug/release compilation and both lint variants pass (zero errors). Exact proof
and limits are in `design/BROWSING_PERFORMANCE.md`, `full-audit-run.json` and
`account-check/performance-verification.json` under `evidence/releases/0.7.8/`.
The existing GitHub workflow skips compilation without a wrapper; a green skip
is not remote build proof. No public release is authorized; delivery is
main/testing only. Dependencies/toolchain are unchanged; OkHttp 5.5.1 was
reverified December 18 and other maintainer receipts keep their original dates.

## Historical December 16 status

## Current: 0.7.7 integrated streaming repair

Signed build `0.7.7-streaming-repair-private` (code 34), APK SHA-256
`d1a8127107f79346e1363016a727ea022b8e949bb5b7c1534b11aa736c7d0d91`.
The final real-account integrated audit passed all 18 stages and 307 consolidated
checks for this exact APK. All six Disney studios, 22 Hulu studio/network entries
and 31 visible genres were checked through native D-pad navigation. Movie and
episode players received accepted licenses and decoded advancing video beyond
the clear lead; both actual media ends returned once to the correct menu.
Remote controls, Home/pause/resume/Stop, Next Episode, season/episode hierarchy,
libraries, filters, root exit/reopen, local watch times and background trailers
passed. Nickelodeon's provider-declared empty page retains explicit availability.

Reproduced 0.7.6's pending-root-request Back failure. The candidate cancels the
request before root exit handling, stops stale catalog work between safe network
steps, keeps account requests serialized across Activity recreation, avoids a
stale prefetch retry delay on a new screen, applies progress to appended rows,
and pauses playback whose plan finishes after Home.
Canceling an operation restores focus to its invoking control, including when
Android moved focus to Diagnostic report while the controls were disabled.
Reopening a canceled menu starts a fresh request after safe account rotation.

The broader audit found an unavailable title being treated as an empty catalog.
Known returned title references now open their own raw entity details, preserving
provider actions and selected movie/series classification. Unavailable movies
keep their description and an availability message; unavailable shows keep their
season page. Distinct provider entities are retained: the current search returns
both unavailable series `Toy Story That Time Forgot` and playable movie special
`Toy Story: That Time Forgot`. They must never be merged by display name.

Only Diagnostics, DisneyAuth, MainActivity, a conditional movie availability
message/focus in TvUi, and the app version changed. Native player, parser, media
transport, storage, filtering, artwork, dependencies and the whole arc lock are
preserved. Build and debug/release lint pass. Prototype evidence is retained in
`evidence/audits/20261216/`; earlier candidate hashes are not final-build proof.
Final evidence: `evidence/releases/0.7.7/full-audit-run.json` and
`account-check/streaming-repair-verification.json`, with one consolidated report
and original Content-URI export receipts. Authorized delivery is main/testing
development only; the upload pipeline records the commit and independent download
hashes. No public release is authorized.

Verification used the retained authorized account on an API 36 TV emulator.
Physical TV/L1/HDR output, fresh authentication, protected other-profile/PIN/Junior
challenges, live events and injected outages were not exercised. Completion used
real near-end playback rather than full uninterrupted watch-throughs. Watch
history is local per profile; cloud progress synchronization is not claimed.
Dependencies were reused with their original maintainer verification dates.

## Prior: 0.7.6 watched and remaining times

Signed private build `0.7.6-watch-times-private` (code 33), APK SHA-256
`af52f966cde44e266e80dfdb28aaf70d10764b76b59e95a81401a46ef3452e98`,
adds Smooth Prime's played/left clocks to content cards, title circles, movie
descriptions, Continue Watching and individual episode rows. Explicit completed
and zero states display Watched/Unwatched. Unknown state stays blank;
percentage-derived clock estimates carry `~`.

The actual authorized API 36 TV emulator played Finding Nemo and a Marvel TV
episode with accepted Widevine licenses and decoded advancement beyond the
clear lead. Paused native position/duration match the returned movie/episode
labels. Nemo's card, circle, Continue Watching and cold-reopen state agree.
The two safe gallery screenshots show readable labels; protected playback and
the episode page's secure trailer surface were not captured. Original complete
reports have Content-URI read-permission, byte-count and SHA-256 receipts.
Fifteen production-class formatter cases separately cover unknown, explicit
zero/completed, exact/estimated/partial clocks, hours and media/catalog duration
mismatch. No provider account state was fabricated for those checks.

The provider parser/authentication, shorts policy, native player/DRM, storage
write/completion policy, cache, artwork and background trailers are unchanged.
The exact source comparison preserves rail scroll/anchor/preload behavior,
main navigation and all six arc sections/assets/lock. Build and both lint
variants passed. No dependency version was changed; receipts retain their
original dates. Physical TV hardware, fresh sign-in, completed account titles
and cloud progress synchronization were not exercised.

Evidence: `evidence/releases/0.7.6/account-check/watch-time-verification.json`,
the native movie/episode traces and their original complete reports.
Delivery remains limited to main/testing development branches, with no public
release promotion. See `design/WATCH_TIMES.md`.

## Prior: 0.7.5 provider-only shorts/trailer classification

Signed private build `0.7.5-provider-classification-private` (code 32), APK SHA-256
`896da96c217e79fbaa60eefeb33493158e26631bf11b3dc8ec5c441da153464f`,
passed 44 focused checks, including real provider/native navigation checks.
The user explicitly rejected the 0.7.4 runtime cutoff; it is removed and must not
be reintroduced. Runtime is display metadata, never an exclusion rule.

Only explicit Disney short/trailer type fields, exact genre/badge markers and
labeled short/trailer collections hide content. Ordinary movies, TV episodes and
specials without those markers stay available regardless of duration. Teaser or
promo labels alone do not imply a trailer. Mixed Series and Shorts shelves remain
sources. Description background trailers, All / TV / Movies controls, pagination,
Back history and the complete arc are unchanged.

The actual signed app now shows and opens Olaf's Frozen Adventure (reported
1,661,000 ms) and Toy Story: That Time Forgot (1,340,000 ms), with exact Back
restoration. Animation Movies retains short-length movie entries. Marvel TV
seasons/episodes and filtered-list restoration passed. Three provider-marked row
records were excluded in the checked responses. Tests used real D-pad input and
original Content-URI reports with permission, byte-count and SHA-256 receipts.

Runtime changes are limited to CatalogBrowser classification/policy diagnostics
and app version. Strict comparison to 0.7.4 preserves every other runtime source,
authentication, source actions, cache, UI, artwork, player, background trailers,
DRM and all six arc sections/assets/lock. Build and both lint variants passed.
Dependencies are unchanged and retain original maintainer verification dates.
Playback was not repeated for this parser correction; no physical TV remote was
tested. Unmarked content remains visible rather than receiving a guessed type.

Evidence: `evidence/releases/0.7.5/account-check/provider-classification-verification.json`
and its three native traces/original complete reports. Development delivery is
restricted to main/testing; no public release promotion is authorized.

## Previous: 0.7.4 network and genre browse filters

Signed private build `0.7.4-browse-filters-private` (code 31), APK SHA-256
`9456b21df9e25671155eeac58718d599fcaef69ce3e9fcd2af6a21423b09b883`,
passed 128 focused real-run checks. Development delivery is restricted to main
and testing; no release promotion is authorized.

Network and genre title collections offer frameless All / TV / Movies choices.
Each filter walks the same actual provider collections and every continuation;
it does not substitute a global catalog or filter only the first batch. Shorts,
trailer entries and pure short/trailer shelves are excluded. Mixed shelves such
as Series and Shorts remain sources, with individual shorts removed. Standalone
films of at most forty minutes count as shorts; TV episode runtime does not use
that cutoff. Description background trailers are explicitly retained by the user.

Live API 36 TV emulator D-pad checks cover Marvel, Hulu FX/A&E, Drama, Animation
and Sitcoms. They verify both filters, returning to All, fifty movie scroll steps,
top anchoring, a one-movie collection's end, descriptions, show seasons/episodes
and exact Back restoration. Sitcoms returned only TV and omitted Movies before
selection. The zero-result recovery branch was not exercised. Verified provider
records include 727 accepted Movie rows, 706 TV rows and 332 excluded rows across
the checked scopes/pages; these are row records, not unique catalog totals.
Actual Content-URI reports retain permission, byte-count and SHA-256 receipts.

The final source comparison preserves all six arc sections, lock/reference files,
artwork, rail, startup, profile/account handling, root double-Back confirmation,
selected media, native player, background trailers and license transport. Runtime
changes are CatalogBrowser, DisneyAuth catalog assembly, MainActivity filter state,
TvUi format controls, MenuCache optional cursor fields and gallery remote focus,
plus app version. Compound Hulu IDs and parameter maps remain intact. Builds and
both lint variants passed. No dependency changed; maintainer receipts retain their
original verification dates. Native playback was not repeated for this discovery
change; its prior real proof remains separately identified. No physical remote
was tested.

Unshipped trials exposed an overly broad mixed-shelf exclusion and harness
assumptions about episode control classes/small-list end focus. The final build
and checks correct those issues. Prototype-only evidence is excluded from the
source archive. Evidence: `evidence/releases/0.7.4/account-check/browse-filter-verification.json`,
six native traces and their original complete diagnostic exports.

## Previous: 0.7.3 main-menu exit confirmation

Signed private build `0.7.3-back-exit-private` (code 30), APK SHA-256
`497ac67973f7fe1683ee491a464c4fe32eace09c5b48f78c176d5c6f2645a23c`.
First Back at the main menu displays “Hit Back again to exit”; a second within
three seconds calls finishAndRemoveTask without clearing the account. Other
remote input, scene changes, window/dialog focus loss, Home and expiration reset
the confirmation. A child-screen Back returns to its parent before exit can be
armed. This explicitly supersedes the previous stay-on-root rule.

Thirty focused checks passed against the installed signed APK on the API 36 TV
emulator. Actual checks include first/second Back, timeout, intervening input,
child return, dialog dismissal, held Back, gamepad B and Home/reopen. Five exit
pairs removed the real Android task; nine native Toast callbacks confirmed the
exact message was displayed. Account verification succeeded again on reopening.
The complete redacted report was read through the real shared Content URI with
permission, byte count and SHA-256 verified. An early harness sampled task
removal during Android's exit animation; final checks wait for the transition.

Only MainActivity exit handling/reset hooks and the app version changed at
runtime. Strict comparison to the 0.7.2 source archive preserves all other
activity behavior, player, authentication, catalog, cache, artwork, rail and arc
bytes. Debug/release builds and both lint variants passed. Dependencies are
unchanged; prior maintainer receipts retain their original timestamps. Playback
was not retested for this main-menu change; its real 0.7.2 proof remains prior
evidence. A physical TV remote was not tested. No public release is authorized.

Evidence: `evidence/releases/0.7.3/account-check/back-exit-verification.json`,
the actual key/task observations and complete original diagnostic export.

## Previous: 0.7.2 startup performance

Signed private build `0.7.2-startup-private` (code 29), APK SHA-256
`a7dff9fc7d30f1e45bec7c99315b10b0398595ca502f5a9a6bfc8d99abfa9cdd`, passed 56 focused real-run checks. The account remains signed in.
Main/testing development upload is authorized; no release promotion is authorized.

The old startup made 21 requests and consumed about 4.71 MB of response bodies
before showing the actual profile picture/unlocking the menu. Three old runs
showed the picture after 6,152 / 5,307 / 5,338 ms from diagnostic initialization.
Current picture readiness is 1,203 ms median; Android's complete cold-launch
fully-drawn measurements are 1,526 / 1,384 / 1,310 ms. Reopens make four requests
and consume about 125 KB. Account and profile verification still happen on every
launch; cached menus are not authentication.

Startup now resolves the profile/avatar and loads only the real Brands set and
global navigation. Full genre metadata is deferred to first Genres entry, using
the unchanged provider page query and original artwork. Navigation/genre data
is cached with AES-GCM, keyed to the freshly verified profile/avatar and full
presentation/restriction context, with a fifteen-minute freshness bound. Sign-out
clears the presentation cache. Background menu preparation does not globally lock
the landing controls or replace the user's scene/focus. Initial title artwork
waiting is bounded to 200 ms, with existing preloading continuing asynchronously.

Actual checks cover all 31 genre actions/order, 21 Hulu studio actions, cached
Disney actions, a real combined movie/series genre and title description, twenty
top-anchored scroll steps, the compound A&E catalog and its show's season page,
provider search, actual encrypted Finding Nemo playback with accepted native DRM,
decoded/advancing frames, remote Back/pause/idle hiding and private chooser cancel.
Original provider genre artwork was visually reviewed after the smaller-response
prototype was rejected. Arc source/reference/lock bytes are unchanged.

Only MainActivity, DisneyAuth, Diagnostics, MenuCache, TvUi and the app version
changed. Selected-media/player/DRM, credential storage, rail, remote controls,
artwork loader and episode/trailer routing bytes match 0.7.1. No dependency changed;
all 39 runtime dependencies are the previously verified graph. Debug/release
builds and both lint variants passed. Diagnostics now retain environment in report
headers after rotation and include monotonic startup timings. Complete reports
have actual Content-URI receipts and verified hashes.

Evidence is in evidence/releases/0.7.2/account-check/startup-verification.json and
its original exports, native remote observations and Android framework timings.
The rejected/unshipped descriptor prototypes remain local and are excluded from
the source archive. Timings are emulator measurements; physical hardware/network
performance, fresh activation, other-profile/PIN/Junior changes, cache expiry,
live media, injected outages and cloud progress sync were not exercised here.
The broader 208-check 0.7.1 verification below is historical, not rerun wholesale.

# Prior working status — December 3, 2026

## Prior: 0.7.1 remote, catalog and focus corrections

Private signed build `0.7.1-remote-navigation-private` (code 28) passed 208 real
provider/native checks on the authorized Android TV API 36 emulator. Its APK
SHA-256 is `f38abeccf5488a40c24e532210eccf9d972ba4a8a4029710945d904b7ed92b12`. The account remains signed in. Main/testing development
uploads are authorized; release/public/stable promotion is not.

Selected studio logos and genre names keep their normal colors; their existing
underline identifies focus. The visible line, all six arc source sections, lock,
reference assets, slot positions, tangent, carousel and logo fitting are unchanged.
Three actual public screens were reviewed. The two studio screens matched all
2,124 sampled guide pixels exactly. A cross-screen genre comparison differed at
59 samples by one RGB level, with the original geometry and source unchanged.

Primary research and the input contract are in design/REMOTE_BEHAVIOR_CONTRACT.md.
Center toggles playback, Left/Right seeks, held directions scrub, and Up/Down
reveals native controls/settings without pausing. Explicit focus paths connect
all screen regions. Deferred rail callbacks cannot reclaim focus after leaving
it; profile-chooser cancellation restores the invoking avatar. Foreground native
media sessions route dedicated/global transport keys, report actual state and
public title/duration, deactivate on Home and release with the player. Stop
returns to the saved menu without marking completion. No dependency was added.

Returned collection IDs can be compound and require returned entity/layout/set
parameters. References, requests, identity and every next page preserve that
complete context. Nested sets expand to actual titles; direct movie/show roots,
root pagination and each catalog's own collections are retained. No selected
source, media action, license transport or authentication flow is substituted.

The exact APK passed 141 main/player/library checks, all 31 visible genres, all
6 Disney hubs and all 21 Hulu network entries. Twenty Hulu networks populated
real titles; Nickelodeon's selected response explicitly declared unavailable
with zero containers. ESPN's unavailable event showed an availability state;
a later explicitly selected returned program opened its canonical page. Back
restored each selection. Actual provider pagination loaded beyond preview shelves.
Six foreground sessions received accepted native DRM licenses and decoded frames;
three produced advancing playback heartbeats. Movie and episode actual completion
returned once each. Season/episode hierarchy, a one-season show, Next Episode,
Home pause/retention, Continue Watching Resume/Stop/Back, audio/subtitles and
Restart passed. No foreground player error occurred in the final run.

Evidence: evidence/releases/0.7.1/account-check/remote-behavior-verification.json,
its nine final remote proofs, and a merged complete run report. The report manifest
preserves hashes and actual Content-URI receipts for every original export; the
merged view removes identical overlap after bounded log rotation. Earlier pilots
remain local and are not final-APK playback proof. Native public-control inspection
never captured private account fields or protected movie pixels.

Limits: physical TV hardware/output, fresh activation, other profiles/PIN/Junior
exit, live-event playback and outage injection were not exercised. Progress/history
work on this TV; successful cross-device progress sync is not claimed. Existing
provider media/Widevine, preferences/history, app ID/signing key and all 39 runtime
dependencies remain unchanged. Debug/release builds and both lint variants passed.

# Previous working status — December 3, 2026

## Prior: 0.7.0 streaming behavior audit

Candidate code 27 implements provider-backed search, Restart, per-profile local
progress and history, Continue Watching, portable language/subtitle preferences,
quality/preview settings and actionable recovery. Home retains paused playback.
Canceled requests and dismissed dialogs restore native remote focus. Watchlist
mutations refresh their parent list. The existing show → seasons → episodes
hierarchy, selected source/Widevine, frame policy and all six arc locks remain.

The real configured Disney cloud progress route returns HTTP 404, including with
its declared headers and the verified latest maintainer 0.20.33 contract. Do not
claim cross-device sync. Save positions and a bounded actual catalog history on
this TV under hashed profile keys; exclude trailers/live. Back off that rejected
route for 15 minutes. Never guess a substitute telemetry or media URL.

All 40 final-candidate provider/native checks passed, including eight licensed
foreground players and two genuine movie/episode completions. APK SHA-256:
`f8a2dc2ba33117f933ca8b416fd5c3a40fb0bab20169398c60c93b23452b4935`.
Build and both lint variants passed. Subtitles None now remains off across new
titles and process restarts, preserving forced translations. See design/STREAMING_BEHAVIOR_AUDIT.md and
final evidence in evidence/releases/0.7.0/account-check. The account is preserved;
fresh sign-out/pairing, other profiles/PIN/Junior restrictions and physical-TV
output formats are not claimed. Emulator connectivity switches did not interrupt
real requests; those attempts are not presented as successful offline tests.

Uploaded and independently verified on main/testing at `9b60819dcec5d3286554d1fc03a390c02b284649`.
All 68 target blobs match; 76 non-target blobs are preserved (144 total). Release
remains `734f5e5fd03dc2201b0dd736ffef67c25a21e0f7`; both workflow blobs
are unchanged. The committed APK returned HTTP 200 and matches the tested bytes.
The numbered APK/source ZIP are immutable and were not rewritten after upload.
No public release or publication workflow was dispatched. Local verification
metadata is updated after upload; the numbered source archive records its package-time state.

# Prior working status — December 2, 2026

## Prior: 0.6.18 player controls, Back and completion

Foreground Media3 controls use an explicit five-second inactivity timeout with
automatic indefinite show disabled. Paused controls remain available until
dismissed. Remote Back hides visible controls and retains the current playing or
paused media. Back with controls hidden restores the saved launching menu and
its selection. Actual STATE_ENDED queues one return to that same menu, without
an ended banner or another Back press. Stale/released players cannot return over
a newer scene. Background trailers retain their separate finish/artwork behavior.

Native controller visibility/timeout and remote-input events record actual player
state and timings. Playback heartbeats include controls, position and duration.
Completion records the real terminal state and once-only return; the activity
records the restored menu/selection and reason. HTTP/CDM/media diagnostics remain
intact. Authentication, catalog parsing, show/season hierarchy, artwork, rail,
the whole TvUi file, all six protected arc sections and dependencies are unchanged.

All 25 real-run checks passed on the exact signed in-place upgrade. On Hulu's
The Simpsons episode The Children's Book Job, native controls became GONE with
a 5,000 ms timeout while licensed video kept advancing. One Back dismissal while
playing and one while paused retained that same player; resuming after the paused
dismissal advanced video. Back with hidden controls restored the selected episode.
Seven advancing foreground heartbeats and the actual accepted license/decoded
frames were captured. Main-screen Back and the original season/show hierarchy
also passed. Debug and release lint each had zero errors and 31 warnings.

An isolated Android instrumentation observer read only the native player control
values after the emulator's usual idle-waiting UI dump stalled. The actual paused
timeline showed 00:09 / 21:42 and the player's own seek increment was 15 seconds.
After 85 real remote fast-forward inputs, the native timeline showed 18 seconds
remaining. Resumed media decoded to actual STATE_ENDED; exactly one completion
callback/release restored the saved episode menu and selected item without Back.
No simulated state, media substitution, video capture or account-storage read was
used. Initial inspection failures and the successful native-reader receipts are
retained. The streaming APK was unchanged throughout these real-run checks.

APK SHA-256:
`0acefd256366e3221eda401a86f20a7533a14ee59560b8c6a4445f3fd7a5183b`.
The complete exported report has 20,634 JSON lines and 12,671,788 bytes, SHA-256
`50749743fb3b4556fba0a189c1d54ab4263e5dec3aeae28dfc31455520a6c773`.
See `evidence/releases/0.6.18/account-check/player-behavior-verification.json`.
The 39 resolved dependency coordinates and all six protected arc sections remain
unchanged. Scope is the authorized emulator with saved-account restoration and a
real episode ending after a near-end seek; no full-episode watch-through, fresh
pairing or independent physical-TV run is claimed. No public release is authorized.

Uploaded to main and testing at `fdac0b6e8d5f4f522049363c9c4a37c13a42edcc`.
Independent GitHub reads verified 63 target blobs and preserved 73 non-target
blobs (136 total); release and workflow files are unchanged. The committed APK
download returned HTTP 200 and matched the exact tested 5,884,722-byte signed APK
and SHA-256. Receipts are in `github-upload-0.6.18-20261202/`. The numbered APK and
source ZIP remain immutable. The temporary native-control observer was removed
from the emulator; the streaming app and its account were preserved. No public
release promotion or publication workflow was dispatched.

## Prior: 0.6.17 show, season and episode hierarchy

The user's latest correction supersedes the 0.6.16 automatic first-season route.
Every TV show opens a populated Season page. Selecting a season opens its own
Episodes page; selecting an episode starts its returned playback action. One
available season still has an explicit chooser. The season list uses the existing
circle, wordmarks, auto-scrolling summary and frameless coral focus treatment.
The episode screen identifies the selected season rather than displaying sibling
season tabs. Back restores the actual selected episode, season and show.

The common title route also applies to Continue Watching artwork/details, without
rewriting a resolved series as a Continue Watching list. Its explicit Resume
button retains its playback action. Provider-declared pagination for a selected
season is followed within that same season, retaining its complete episode list.
Provider auth/catalog parsing and URLs, artwork, rail, native player and DRM,
dependency pins, all six protected arc sections and the whole lock are unchanged.

Primary provider and Android TV navigation research, the behavior table and
explicit distinctions from general guidance are in `design/TV_NAVIGATION.md`.
Provider-backed search is still absent; no search implementation is claimed.

All 33 real-run checks passed on the exact signed in-place upgrade. Hulu FOX's
The Simpsons returned one available season (Season 38) with nine episodes; the
chooser remained visible until explicit selection. Disney Marvel's Loki returned
two seasons; remote selection of Season 2 opened its six episodes. Back restored
the selected episode, chosen season and original show; repeated root Back kept
the same app process. There were 94 verified native top anchors and 58 native
screen observations. No season request shared a series-open operation: the show
never silently fetched its first season. Every episode matched a returned raw
provider row from the same operation, and all selected-season cursors completed.

The Simpsons episode Diary of a Chimpy Kid obtained an Android-accepted license,
decoded a video frame and produced nine advancing playback heartbeats. Returned
background trailers still rendered and played. All six arc sections, references
and the whole lock passed; debug and release lint each had zero errors and 32
warnings. The 39 resolved dependency coordinates are identical to 0.6.16.

APK SHA-256:
`54e17317bb6fd4590f2a41cdc2d32a0681450095fa9f17c3d8915f5501439cc1`.
The complete exported report has 19,344 JSON lines and 11,844,027 bytes, SHA-256
`4350196d553e8461ab9a54f9e128a65cbe5143725053d3ac2366b57c3a6b2635`.
See `evidence/releases/0.6.17/account-check/season-navigation-verification.json`.
The emulator could not dump its native hierarchy during protected full-screen
video; playback proof uses the real player/CDM diagnostics, and native focus was
checked after Back. Secure video also masks some screenshots, so those images
are not visual proof. A test's unavailable studio-label assumption was corrected
using the actual Marvel action and returned Loki title; the failed observation
and correction remain in the evidence. No fresh pairing, provider search or
independent physical-TV run is claimed. Watchlist/Continue Watching share the
corrected canonical route but were not separately exercised in this run.

Uploaded to main and testing at `2c13ef5b88b801df1291af00e478b09d906bca59`.
Independent GitHub reads verified all 63 staged blobs, preserved 70 non-target
blobs (133 total), and confirmed release/workflows unchanged. The committed APK
download returned HTTP 200 and exactly matched the tested 5,881,986-byte APK and
its SHA-256. Upload/read/download receipts are in
`github-upload-0.6.17-20261201/`. The numbered APK and source ZIP remain immutable.
No release promotion or publication workflow was requested or dispatched.

## Prior: 0.6.16 catalog loading and remote Back

Remote Back restores the actual parent screen, studio selection, title selection
and scroll position. At the main landing screen it stays inside the app. Native
Back callbacks are explicitly enabled in the manifest. Series plus their first
returned season load in one navigation operation; Back does not traverse a blank
intermediate series shell. Cancelled navigation discards stale results while
serialized account refreshes are allowed to finish.

Studio/network hubs are expanded into actual movie/show rows from their returned
collection actions. Forty-item provider set pages are loaded ahead, queued with
immutable local cursors and deduplicated by returned content reference. Internal
hero containers do not become title cards. Hub preview requests remain unchanged
and bounded; complete lists come from collection pagination. Matching movie/series
category actions and actual provider Genres choices populate genre menus. Scoped
studio/network collections keep their source, parent screen and selected position.

When landscape art is missing, the same title's own poster/thumbnail is used.
A new selection cannot retain a different movie's old image. Details and series
circles use the same fallback. Layout, artwork fitting, the top-anchored rail,
all six protected arc sections, reference assets and the complete lock are intact.
The native player, DRM/license handling and authentication protocol are preserved.

The final signed APK was upgraded in place on the authorized Android TV emulator,
preserving its signed-in account. All 34 verification checks passed. Marvel's
returned collections yielded 212 distinct titles, with all source cursors
consumed; native scrolling reached item 144. Every expanded feed title was
matched to an actual provider response from the same operation. Action/Adventure
now combines three returned movie, series and genre actions under one choice.
The six excluded genre labels remain hidden. FOX-scoped categories retained
their source, and The Simpsons opened directly to the returned season and its
nine episodes; one Back restored the selected show in the FOX title list.

There were 283 verified native top-position anchors across 41 screen samples.
Repeated Back at the landing screen kept the app visible and its process alive;
detail, episode, genre and studio Back restored the recorded parent and focus.
A Bug's Life supplied an actual licensed feature frame and three advancing
video heartbeats. Its returned background trailer also rendered and played.
All six protected arc sections, reference assets and the complete lock passed.
Debug and release lint each reported zero errors and 32 warnings.

The tested APK SHA-256 is
`626eee46a1fb069aa2a85c9054622b6008f8a92b7efbe924de4a166a5b743ca2`.
The complete exported real-run report contains 17,138 JSON lines, 10,411,728
bytes, SHA-256
`8f3e064e6ba91098c1502a6911d05e46815d62ce6f588660df0e8a17dee2ddb4`.
Verification is recorded in
`evidence/releases/0.6.16/account-check/catalog-navigation-verification.json`.
This verifies saved-account restoration and the observed provider catalog and
playback on the emulator, without claiming fresh pairing, every region's catalog
or a separate physical-TV run. Unpublished response-size/artwork candidates and
the corrected movie-order test assumption are retained locally; they were never
uploaded as release builds. No public distribution is authorized.

Development upload completed to main and testing at
`ea05921fdd2ad020d98b34a7ecc7de534f34e821`. Independent GitHub reads verified all
62 allowlisted blobs and preserved all 67 non-target blobs (129 total). The
release branch and both workflow files stayed unchanged. A fresh HTTP 200
download from that exact commit matched the tested APK's 5,881,770 bytes and
SHA-256. Receipts are in `github-upload-0.6.16-20261201/`; the numbered local APK
and source ZIP remain immutable. No publication workflow was dispatched.

## Prior: 0.6.14 background description trailers

Movie descriptions automatically prepare the selected title's actual returned
trailer without blocking their controls. Series/season descriptions can use their
own or their parent series' returned trailer. A secure native player fills a
960-by-540 underlay, with a shaded layer below the existing description UI. The
circle stays visible during preparation and hides only after both a first video
frame and active playback. Sound starts at that transition. The preview has no
controller, cannot take focus and starts the trailer at its beginning.

No returned trailer retains the artwork. Completion/failure restores it.
Navigation, app backgrounding, full movie playback and destruction release the
preview. Generation/scene checks prevent stale plans from attaching after leaving;
serialized account refreshes finish normally before stale results are discarded.
Full movie playback retains its native controls and report/retry behavior.

The exact signed APK has real licensed trailer frames, advancing playback and
native underlay/circle/focus evidence. Play stays focused; the video is at layer
zero, shade at one and artwork/controls above both. Back releases the trailer and
restores the rail selection. Starting the full movie releases the preview; its
real license, decoded frame and three advancing heartbeats passed. Back restores
the description and its automatic trailer. No protected video was captured.

Only MainActivity, added unprotected Stage underlay helpers, PlaybackController's
background presentation mode and app version changed in runtime source. Provider/
authentication/catalog, returned source actions, media HTTPS transport, Widevine
configuration, cleanup transport, artwork/assets, top-anchored ContentRail, genre
exclusions, all six protected arc sections and the complete lock are preserved.
The exact 39-component dependency graph is unchanged. Build/lint pass with zero
errors and 31 existing warnings per variant. Main/testing development upload only.

The complete real-run report covers seven started previews, including six with
CDM-accepted licenses, 22 advancing preview heartbeats and three feature-movie
heartbeats. Eight preview attachments all retained art before playback; one was
released on navigation before its first frame. The trailer ended naturally and
restored its circle. Home/return and an actual title without a returned trailer
passed. All 20 relevant assertions passed, with 14 correct native top anchors and
no observed player, preview or logging failure. One complete report was exported
through a separate-UID content-URI receiver with verified read permission/bytes.
Its SHA256 is `5b5f5d92ae87cae1a70a93d43d306aa61c9a612426eeeb9839fbd0f8d99dd305`.
Signed APK SHA256: `9ecd9a733fa53153a000ebe390d6ea03db108352fcd1aa84efeae033600b501f`.
Forced provider errors and independent series trailers were not retested.

Uploaded 62 allowlisted files to main/testing commit
`8d65b3030db5cb08a6098a6dec72a011c988a70b`. Independent GitHub API reads matched every
staged blob hash/size and preserved 64 non-target files, including older
packages, workflows, Pages and LICENSE. Release remains unchanged. A fresh download
of the committed APK returned HTTP 200 and the exact tested SHA256/size.
Numbered APK/source ZIPs remain immutable; no public release was created.

Follow-up investigation: The Martian has no selected-title trailer action or
video artwork in either normal or preview-enabled authenticated Disney responses.
Both requests succeeded and matched the same movie/play action. The user also
confirmed no trailer on Disney's website, so retaining the circle is expected.
No alternate source or new development release was added. Probe source changes
were removed; all workspace runtime files exactly match the published 0.6.14 ZIP.
The emulator retains its authorized account and baseline behavior in a local-only
0.6.15-local-restore-private (code 23) build: Android refused a code downgrade,
so only the build version differs. Never clear account data to downgrade it.
Main/testing remain at 8d65b3030db5cb08a6098a6dec72a011c988a70b.
Investigation reports and the local recovery receipt are in evidence/releases/0.6.15.

## Prior: 0.6.13 top-anchored content-card focus

Each selected card aligns with the top of the left rail. Up/Down scroll the
list to that position instead of walking focus down the visible cards. Bottom
padding lets the final real item reach the same position; extra layout space
keeps subsequent cards rendered in the viewport. Restoring from details pins
the saved selected index to the top. Rapid key input tracks its pending logical
index while layout finishes, and default focus scrolling cannot move it away.
Queued activation waits for the correct bound card.

The first candidate's screen samples all showed the correct top position, but
two initial records accepted a stale NO_POSITION adapter binding. That candidate
was not uploaded and is preserved in candidate-1-unbound-initial-focus. The final
build waits for the bound index before focusing or reporting anchor success.

All eleven real-account assertions passed on the exact installed APK. Twelve
screen samples kept focused-card top equal to rail top (130 screen pixels).
Three poster cards stayed filled during normal, rapid and reverse scrolling.
The final item of the 15-row collection stayed at the top. Animation navigation
reached index 97, reversed to 77, opened details and returned to the same title
at the top without restarting. Four actual provider appends loaded 40 through
200 rows while preserving screen/focus. There was no observed buffer edge.
All 105 native anchors had row_top=0 and the correct focused bound index.

Only ContentRail and the app version changed. Card artwork/layout, click targets
and the preloading method are preserved. MainActivity, all genre exclusions,
TvUi, ArtworkLoader, the six protected arc sections, the whole lock, provider/
authentication, player/DRM and dependency pins remain unchanged. Build/lint pass
with zero errors and 31 warnings per variant. Prior real licensed playback from
0.6.9 is retained separately; no new stream test was performed.

Complete report SHA256:
`273e1a0b3cc70fadcf874fe842aad8d9898e0427140c04301f785a3749702f0c`.
Main/testing development upload only.

Signed APK SHA256: `ac2c3e294fd35529a9da74c49d03a0c7e2cb2079b2ec4f509c95e4c3a1e25a84`.
Uploaded 62 allowlisted files to main/testing commit
`8f13b2e30ca7dd7599b370d8810dbcdbdccf62f6`. Independent GitHub API reads matched
all blob hashes/sizes and preserved 61 non-target files, including older
packages, workflows, Pages and LICENSE. Release stayed unchanged. A fresh
committed-APK download returned HTTP 200 and the exact tested SHA256.
Numbered APK/source ZIPs remain immutable.

## Prior: 0.6.12 requested genre-menu removals

The category/genre presentation filter hides Audio Description, Sports,
Stories Matter, Genres, Music Videos and Shorts. Normalization handles case,
nonbreaking spaces and repeated whitespace. Other page types return unchanged.
Remaining rows retain the original provider objects, order, art and actions.
The same display hook covers signed-out placeholder and restored genre menus.
Diagnostics record input, removed and visible labels/counts plus completion.

The exact signed APK passed all nine real-account checks. The actual provider
returned 23 entries; all six requested entries were removed, leaving 17. The
entire remaining list was traversed in order to its finite end and reversed.
Comedy opened the provider catalog and Back restored focus without restarting
the process. Actual arc pixels are identical to 0.6.11, no loading text appeared,
and no uncaught exception occurred. Signed-out behavior was verified in source
through the shared filter; the existing authorized account was preserved.

Only the presentation filter/display hook and app version changed. TvUi,
ArtworkLoader, ContentRail, provider/auth, player/DRM, all six protected arc
sections, the complete arc lock, assets and dependency pins remain unchanged.
The Genres navigation button and playback audio/subtitle controls are intact.
Prior real licensed playback from 0.6.9 is retained separately; no stream was
retested for this menu-only change. Main/testing development upload only.

Complete report SHA256:
`01b12f02cad8cc402aa6369726cb4d25eea1d77ae0750c6fc0305d1843b34bb7`.

Signed APK SHA256: `5f4bfde10ba76768c7bdbbf5deefa408e245d08773bc15ff5511d3653dae6c96`.
Build/lint passed with zero errors and the existing 35 warnings per variant.
Uploaded 62 allowlisted files to main/testing commit
`4552660870c4c1875b80b9f65a71f4f65b165394`. Independent GitHub API reads matched
all blob hashes/sizes and preserved 58 non-target files, including older
packages, workflows, Pages and LICENSE. Release stayed unchanged. A fresh
committed-APK download returned HTTP 200 and the exact tested SHA256.
Numbered APK/source ZIPs remain immutable.

## Prior: 0.6.11 full-width genre art with top/bottom blending

The sharp image spans the circle's complete width. Side feathering is zero;
only the top and bottom transition into a blurred cover made from the same
provider image. Original image aspect ratios are retained. Wording remains
sharp, and the rectangular card boundary is gone. The existing circle is the
outer clip. Left-hand cards retain their 0.6.10 fitting and size.

The first preview still showed horizontal seams, including a fractional edge
pixel outside the mask. It failed the real native edge check and was not
published. Its APK, source, screenshots and failure evidence are preserved in
candidate-1-seam. An intermediate side-fade build was compiled but not published;
the user's correction then made the sharp artwork full width with no side fade.
The final mask covers the entire layer, avoiding unmasked edge pixels.

All ten real-run assertions passed on the exact installed signed APK. Seven
native circle draws reached both sides with zero horizontal feathering; ten
card draws retained whole-image fitting. Actual top/bottom transition mean RGB
deltas were 2.82 and 0.83. Four native screenshots were visually reviewed, with
readable Featured and Seasonal embedded lettering. All genre selector pixels
and the entire Hulu ABC screen remain identical. Scroll/Back and no-loading-text
checks passed; there were no uncaught or blend failures.

Only the genre-circle drawable and app version changed. MainActivity, TvUi,
ContentRail, studio logos, every protected arc section and the complete arc
lock remain byte-identical. No expected hash was updated. Provider/auth, player,
DRM, dependencies and assets are unchanged. Prior real 0.6.9 playback proof is
retained separately; no new playback test is claimed.

Complete report SHA256:
`dc53e220751e9f7a6a1c35d62c024188947541f11334ad7516a4e9c699be1519`.
Main/testing development upload only.

Signed APK SHA256: `996f534f7c18819bafb5e113396987bc535c60af2aa74a50ba7af9b7bb74a7cf`.
Build/lint passed with zero errors and the existing 35 warnings per variant.
Uploaded 62 allowlisted files to main/testing commit
`00e2220372686e1f4709112640495d76056b11ce`. Independent GitHub API reads matched
all blob hashes/sizes and preserved 55 non-target files, including older
packages, workflows, Pages and LICENSE. Release stayed unchanged. A fresh
committed-APK download returned HTTP 200 and the exact tested SHA256.
Numbered APK/source ZIPs remain immutable.

## Prior: 0.6.10 complete genre and card artwork

Genre images now fit entirely inside the existing circle, keeping lettering
near their edges visible. Left-hand cards fit the complete poster at its original
aspect ratio and use their available width for landscape art. No frames were
added. Fitting is a per-view artwork policy configured outside the locked arc
renderer. Profile artwork, studio logos, title orbs and circle bounds are intact.

Actual signed-in checks passed all eight assertions across six genre selections,
seven circle draws, and ten card draws. Real genre images included 1200x675 and
1200x900; real cards included 320x180 landscape and 320x451 portrait. All circle
image corners fit inside the circle, and Android's actual card image matrices
fit the full source drawable inside its view. Screenshots show the complete
Seasonal COLLECTION lettering and readable whole card artwork. The entire genre
selector region and entire Hulu ABC screen are pixel-identical to prior builds.
Remote card scrolling and Back focus restoration passed without a process restart.

All six protected sections, both reference assets, and the entire arc lock are
unchanged; no expected hash was updated. Provider/auth, player/DRM, preloading,
scrolling behavior, loading-text policy and dependency pins are unchanged.
The first check used Android's internal view traversal order; its assertion was
corrected to use actual visible left-to-right positions. That failed check is
retained separately. No failed app build was uploaded.

Complete report SHA256:
`5b2800e6f5114343fcca5d4f5d2e5df8c8fad2ee66b3721248c59ae78ce6e36f`.
Build/lint passed. The actual licensed playback proof from 0.6.9 is carried
separately; no new playback test is claimed. Main/testing development upload only.

Signed APK SHA256: `ad759f463652960e72eab7e0572ae330b6a9643202875acd9639137b81bb3e44`.
Uploaded 62 allowlisted files to main/testing commit
`93bb5d429997702d977e5e0c3df6472bfa92912f`. Independent GitHub API reads matched
all blob hashes/sizes and preserved 52 non-target files, including older
packages, workflows, Pages and LICENSE. Release stayed unchanged. A fresh
committed-APK download returned HTTP 200 and the exact tested SHA256.
Numbered APK/source ZIPs remain immutable.

## Prior: 0.6.9 no loading text

Transient labels are removed from saved-session restoration, sign-in requests,
studio/genre/title browsing and playback preparation. The player starts with
its banner hidden and keeps it hidden during buffering and ready states. Error,
cancellation, completion and required sign-in instructions remain available.
Operation-start and player-state events record actual status/banner visibility.

The real signed-in run passed all nine checks: no loading text across UI samples
and operation starts, hidden buffering/ready banner, accepted Widevine keys,
first frame, three advancing rendered heartbeats, Back without a process restart,
and clean player release/transport cleanup. Email/code sign-in screens were
inspected in source only; the authorized saved account was preserved. Complete
report SHA256: `3da70d3cad0a9ae4dbb5a7424b6ff9b253d2f3e6b4683d09efaeab53d05d7d31`.

The entire native loaded Hulu ABC screen is pixel-identical to 0.6.8. TvUi,
ArtworkLoader, the arc lock, references, scrolling, provider transport and DRM
are unchanged. Source validation permits only status text, banner visibility
and related diagnostics; failures, retry and player lifecycle stay intact.
Build/lint passed, with zero errors and the existing 35 warnings per variant.
No dependency pins changed. Main/testing development upload only.

Signed APK SHA256: `ddaed6384d1bad693c3a052cda4ed4fcdfc7340f4aeb61a499afc5da395c5abf`.
Uploaded 62 allowlisted files to main/testing commit
`4d59c184deabad5f679458675a6c81572024651e`. Independent GitHub API reads matched
all blob hashes/sizes and preserved 49 non-target files, including all older
packages, workflows, Pages and LICENSE. Release stayed unchanged. A fresh
committed-APK download returned HTTP 200 and the exact tested SHA256.
Numbered APK/source ZIPs remain immutable.

## Prior: 0.6.8 small studio logo aligned with its underline

The previous change fixed the large image but left the small ABC mark offset.
The small-logo drawable now centers visible nonzero-alpha bounds in its existing
slot, using the shared cached bounds helper and retaining the original scale.
The actual ABC screenshot's error along the arc dropped from 25.82 to 0.75
screen pixels. Its visible size remained within one rasterization pixel.
The red underline and guide pixels are identical to 0.6.7, as are the large
circle pixels. All 51 observed native mark draws centered visible bounds.

TvUi.java, all slot positions/tangents, highlight drawing and Hulu scrolling
are unchanged. Only StudioLogo drawing/diagnostics and its constructor call
changed. The user's explicit small arc-logo centering request authorizes the
single studio-mark fitting lock update. The independent line lock, five other
protected source sections and reference assets are unchanged. The pre-change
lock is preserved in this release's evidence; it was not refreshed wholesale.

Actual authorized-account checks passed for populated Hulu studios, ABC mark
and underline pixels, all three guide types, native alpha bounds, rapid bounded
focus, and the same app process. Complete report transfer SHA256:
`1461470066da32e3cd9e4d107a7641366a6bf80c9fe32b86300dee2d77e94d8e`.
Build/lint passed. Provider/player/session/rail and dependency pins are unchanged.
No new playback test is claimed. Main/testing development upload only.

Signed APK SHA256: `86e69c364e23624ff7b3ea79d692e529d8c824b5578f119105feec9093317e8c`.
Build/lint: 0 errors and 35 warnings per variant. All ten targeted native
assertions passed on the exact installed APK. The emulator is left at ABC.

Uploaded 62 allowlisted files to main/testing commit
`82c30d1f4682aaa548045ce1c7f04c5c00dc7bd7`. Independent GitHub API reads matched
all hashes/sizes and preserved 46 non-target files, including earlier packages,
workflows, Pages and LICENSE. Release stayed unchanged. The committed APK
returned HTTP 200 and the exact tested SHA256 when downloaded independently.
Immutable numbered APK/source ZIPs were not replaced.

## Prior: 0.6.7 centered studio artwork

ABC's provider bitmap includes asymmetric transparent padding. Center-circle
art now aligns its nonzero-alpha bounds to the existing circle center while
preserving the original pixel scale and drawing the whole bitmap. Measured
native ABC pixels moved from x=822.5 to x=959.5 in a circle centered at x=960;
its 351 by 350 pixel visible bounds retained their size. Alpha bounds are cached
with weak bitmap keys. Non-logo artwork keeps its prior placement.

All of TvUi.java and the arc lock are byte-identical to 0.6.6. No selector,
small studio logo, circle bounds, path, rotation, focus or scroll code changed.
The original six protected sections and two reference assets still pass without
updating any expected hash. Native screenshots compare the entire selector
region pixel for pixel with 0.6.6; complete verification is recorded in the
current package-validation.json. This is an artwork-only change; no new
streaming result is claimed. Main/testing development upload only.

Signed 0.6.7 APK SHA256: `1591f67b5eea32f2eba9f4169b6b3c2dd95cf77d13281cb3c8659ac449fde444`.
Build/lint passed (0 errors; 35 warnings per variant). Native checks confirmed
all seven assertions, with the actual 21-studio list and a complete exported
report matching the report-transfer SHA256. The first pixel measurement was
corrected to mask the circular image itself, excluding a neighboring logo that
entered its rectangular bounding box; this check failure is retained separately.

Uploaded 62 allowlisted files to main/testing commit
`61990d7a855ffc7d0a0abc946ee90df998953ca1`. Independent GitHub reads matched all
62 blob hashes/sizes and preserved 43 non-target files. Release stayed unchanged.
A fresh committed-APK download returned HTTP 200 with the exact tested hash.
The earlier numbered APKs and source ZIPs remain immutable.

## Prior: 0.6.6 fully populated Hulu carousel and stable focus

Hulu starts with the first five provider studios visible and focus at the far
left. Focus moves to center without scrolling. The bounded window then scrolls
under center focus until the last studio occupies the far-right slot; focus
continues right after that window stops. Reverse navigation is symmetric, with
finite boundaries and no wrapping or fabricated items. The short coral focus
underline follows the selected logo with the same tangent and normal gap.

The faint arc line itself is unchanged on every studio and genre screen. Its
fingerprint, painting, reference assets, Disney/genre placement and circle bounds
are preserved. Only the two arc-lock sections affected by the user's explicit
Hulu navigation request were updated. The independent line lock was not updated.
The 384-pixel circles remain at y=20 and bottom y=404.

The real pre-change run showed three visible studios initially, four after Right,
and three again after Left. A prototype passed normal scrolling but rapid input
caused focus to escape to the diagnostic button when focused controls were
removed. That failed prototype was not uploaded. The fix keeps physical controls
attached in a bounded pool, updates their studio bindings, gates initial/restored
focus and discards stale focus requests. It reuses cached studio art in the same
UI pass and preloads future marks, with explicit prefetch completion diagnostics.
The failed prototype's report and the successful run are both retained.

Exact tested signed APK SHA256: `a42c3e64099fffa9365345060b41a2a7c210e21b7e1987d71bbac7d175c42735`.
Actual account/provider checks passed for all 21 returned studios, initial,
centered and terminal focus phases, full five-slot windows, reverse navigation,
finite edges, repeated rapid key bursts, catalog opening and Back restoration.
The app process survived the whole check, with no focus-assignment failure or
uncaught exception. All 122 Hulu layout events used five persistent slots.
Actual screenshot pixels confirmed the moving coral underline and the retained
faint arc. Disney studio and genre navigation/Back also passed. Measured item
centers stayed within 0.620 design pixels of the unchanged
arc, tangent error below 0.011 degrees and marker error below
0.561 pixels. Complete report/transfer checksum and public
screenshots: `evidence/releases/0.6.6/account-check/`. The legacy runtime receipt
filename explicitly identifies the carousel scope, not a new activation or stream.

Build and debug/release lint passed. Packaging restricts runtime differences to
TvUi.java, studio prefetch/UI callback timing in ArtworkLoader.java and app
version metadata. Provider/authentication, player, session store, rail, assets,
cache limits, worker counts and dependency pins are unchanged. The runtime graph
remains 39 components. Prior real licensed playback remains separately identified
under 0.6.0; no new stream/physical-TV/audio result is claimed. Upload targets are
main and testing only, preserving release, old packages, Pages, workflows and license.

Signed 0.6.6 source/APK uploaded to main and testing at
`c6022614dd1b0e19b6d0ce445e97421c3e2cbf04`. Independent GitHub reads matched all
62 staged blobs/sizes and preserved all 40 non-target files. The downloaded
HTTP200 APK matched the exact tested checksum. Release, older APKs, Pages,
workflows and license remain unchanged; no publication workflow was dispatched.
Receipts: `github-upload-0.6.6-20261201/`. Numbered artifacts remain immutable;
this note records the subsequent upload. Current verification tool:
`tools/check_hulu_carousel.py`; older always-centered presentation checks are
historical fixtures and must not override the newest requested focus phases.

## Prior: 0.6.5 follow the existing visible arc; permanent arc lock

The visible line is retained unchanged on Disney studios, genres and Hulu.
Its exact path remains M(220,356) Q(480,500) (740,356). Disney studio logos now
use the same measured guide position, normal gap and tangent as that line.
The independent ellipse and pre-rotated screenshot fragments are no longer
used for those studio controls. Actual transparent provider marks are preferred,
with studio-name fallback. Original studio order, selection behavior and returned
browse actions are preserved. The 384-pixel circle remains at y=20, bottom y=404.
Genre and Hulu placement algorithms are unchanged.

The user's hard rule is recorded in root/project AGENTS.md and design/UI_DIRECTION.md:
NEVER remove, reshape or relocate the visible arc line. Content follows the line.
Build, packaging and upload preparation run tools/verify_arc_lock.py against
six protected source sections, two reference assets and an independent original
line fingerprint in design/ARC_LAYOUT_LOCK.json. The guard also rejects a circle
that would cover the line. It has no automatic baseline update mode. In-memory
mechanism checks confirmed removal, reshaping, gap drift and covering the line
are rejected; those checks are source-lock proof, not provider/playback proof.

The exact tested signed APK SHA256 is `8fb2acb2371e723b9faf41e73cae13698114cb1dcf643f82cafe239c0d69d954`.
Actual signed-in checks confirmed visible line pixels on all three screen types,
all original Disney studio selections in order, transparent provider logos,
populated studio and genre catalogs and remote Back. Across 21
native layouts, item centers stayed within 0.662
design pixels of the guide offset and tangent errors below
0.011 degrees. The line pixel sample
remained visible at every captured state. Public screenshots and a complete
separate-UID diagnostic export/checksum are in `evidence/releases/0.6.5/account-check/`.

An initial interpretation proposed removing the line. The user explicitly rejected
that interpretation. That candidate was never installed or uploaded; its lock
receipt is retained as cancelled. The corrected, installed and tested candidate
keeps the line. The earlier 0.6.4 check proved unchanged control bounds but missed
that the Disney studio logos used a different curve. Do not use that visual
arrangement as an approved arc baseline.

Build and debug/release lint passed. Packaging requires the visible line and
placement algorithm source to match 0.6.4 exactly, and restricts runtime changes
to arc rendering, studio-mark presentation and the existing studio-art parsing
flag for the returned Brands set. Authentication/transport, player, session store,
rail, assets and dependency pins are unchanged. The runtime graph remains 39
components. Prior licensed playback is identified separately under 0.6.0; no new
streaming or physical-TV/audio result is claimed. Only main/testing development
uploads are authorized; release, older packages, Pages, workflows and license remain.

Signed corrected 0.6.5 source/APK uploaded to main and testing at
`e25fc4f50f8c4011e39c72741e84fe93dcb17137`. Independent GitHub reads matched
all 62 staged blobs/sizes, including the arc lock and portable verifier,
and preserved all 37 non-target files. The downloaded HTTP200 APK matched
the exact tested checksum. Release, older APKs, Pages, workflows and license remain
unchanged; no publication workflow was dispatched. Receipts:
`github-upload-0.6.5-20261201/`. Numbered artifacts remain immutable; this note
records the subsequent upload.

## Prior: 0.6.4 larger Disney circles, selectors unchanged

Only the Disney+ studio and genre center circles are enlarged from 340 to 384
design pixels. Their tops move from y=64 to y=20; their bottoms remain at y=404.
Their horizontal centers remain x=480. Logo/category selection, positions, focus,
styling, guide and navigation are unchanged. Hulu retains its existing presentation.

The product edit is one circle geometry line plus an actionable native-layout
diagnostic. Packaging restores that line to its previous value and removes the
new diagnostic, then requires the entire TvUi.java source to match the signed
0.6.3 source exactly. Among app/runtime/build files, only TvUi.java and app version
metadata may differ. The artwork loader, provider/auth requests, parser, player,
session store, rail, assets and dependency pins are unchanged.

The exact tested signed APK SHA256 is `384db691cfa6c3a8ab3ee50a8161b9fd1c3f2c53e4fd54e6549b44e78172a2f0`.
Actual native before/after snapshots compared 7 studio/genre
states, including initial selection, Pixar, Seasonal, Comedy and remote Back.
Every visible control's label, bounds, focused/selected state and enabled state
matched the previous build exactly. Circle bounds measured 384 pixels with y=20
and bottom y=404. A real returned genre populated its catalog and Back restored
it. Signed-in account restoration and complete separate-UID diagnostic transfer
passed. Evidence and public screenshots: `evidence/releases/0.6.4/account-check/`.
An initial baseline check expected Pixar on returning to Disney root; the app's
existing behavior selects Disney. That check was retained, its expectation was
corrected, and both complete comparisons passed without changing app behavior.
The legacy runtime receipt filename identifies circle-only scope, not a new
TV activation-code or playback check.

Build and debug/release lint passed. The resolved runtime remains 39 components
with unchanged pins and notice assets. Prior real licensed playback evidence is
identified separately under 0.6.0; no new streaming, physical-TV or audible host
audio test is claimed for this geometry-only update. Development uploads target
main and testing only, preserving release, old APKs, Pages, workflows and license.

Signed 0.6.4 source/APK uploaded to main and testing at
`64e8e5192683b298498e899a2634b5ec2754e45b`. Independent GitHub reads matched
all 60 staged blobs/sizes and preserved all 34 non-target files.
The downloaded HTTP200 APK matched the exact tested checksum. Release, older
APKs, Pages, workflows and license remain unchanged; no publication workflow was
dispatched. Receipts: `github-upload-0.6.4-20261201/`. Numbered source/APK artifacts
remain immutable; this note records the subsequent upload.

## Prior: 0.6.3 larger studio circle, whole names and centered selection

The Hulu studio circle is now 384 design pixels instead of 340. It grows upward
from y=64 to y=20 while its bottom remains at y=404; the guide position is
unchanged. The circle prefers each provider's complete transparent studio
wordmark, with fully contained provider artwork as fallback. The complete bitmap
fits inside the circular clip, with no cut-off name or rectangular logo tile.

The selected studio logo stays at the midpoint of the same visible guide, with
a fixed underline directly beneath it. Up to two available neighbors on each side
follow the guide and its tangent. Returned studio order, navigation bounds and
browse actions are retained; no wrapping or fabricated studios are introduced.
The on-screen studio counter is removed. The existing Disney and genre layouts
remain unchanged, as do account, player and rail behavior.

The exact tested signed APK SHA256 is `b3ad5fa19090f58cbf424fb372715e476760ae2dbc0eab6fbf5bb772e08d7a33`.
On the authorized emulator, all 21 returned studios stayed focused at the screen
center. Actual native view bounds confirmed the larger circle's top y=20 and
unchanged bottom y=404. Every center bitmap fit completely inside its circle and
all center wordmarks were actual transparent provider logos. Counter text was
absent at every selection. The selected logo and underline shared x=480. The
last studio opened its real populated catalog and Back restored it centered.
Across 23 native layouts and 25 artwork
presentations, guide placement error stayed below
0.613 design pixels and tangent error below
0.008 degrees. Public screenshots and
complete separate-UID report transfer receipts are in
`evidence/releases/0.6.3/account-check/`. An initial local visual check was explicitly
cancelled before the final transparent-wordmark treatment; its receipt is retained
and is not used as proof of the final APK. The legacy filename
`runtime-check/actual-pairing-check.json` identifies the presentation scope, not a
new activation-code pairing test.

Build and debug/release lint passed. Packaging checks all app/runtime files
against the 0.6.2 signed source snapshot; only TvUi.java, ArtworkLoader.java and
app version metadata may differ. Provider/authentication requests, content parser,
player, session store, rail, assets and dependency pins are unchanged. The resolved
runtime graph remains 39 components with existing notice declarations. Earlier
licensed playback proof remains separately identified under 0.6.0; no new stream,
physical-TV or audible host-audio test is claimed. Main/testing development upload
is authorized; release, prior packages, Pages, workflows and license are preserved.

Signed 0.6.3 source/APK uploaded to main and testing at
`af5a66624a15b4a82b992d8c81c2127156e69033`. Independent GitHub reads matched
all 60 staged blobs/sizes and preserved all 31 non-target files. The downloaded
HTTP200 APK matched the exact tested checksum. Release, earlier APKs, Pages,
workflows and license remain unchanged; no publication workflow was dispatched.
Receipts: `github-upload-0.6.3-20261201/`. Numbered artifacts remain immutable;
this status note records the subsequent upload.

## Prior: 0.6.2 Hulu studios with transparent logos on the visible guide

Hulu on the main screen now discovers and opens the authenticated hub's returned
Studios and Networks collection directly. The current account returned 21 studios
and networks. Their order and browse actions are retained; pagination follows
only returned references. The product does not hardcode this observed studio list.

The circular studio screen uses transparent provider logos, trying explicit logo
art first and then the returned tile/thumbnail variants. Opaque images retain the
name fallback. The clickable/focusable label remains present when its text becomes
a logo. The extra network/brand artwork mapping is isolated to studio items.

Hulu logos use the same exact visible Bezier guide and measured path placement as
the corrected genre menu, with a constant normal gap and local tangent rotation.
The fixed-angle studio placement is not used for Hulu. The original Disney studio
screen remains available. No content rail or frames are introduced on studio menus.

The tested signed APK SHA256 is `d355b63420332f03f6b96c52876a252313d2850228f5d29eace4bbe52cddb0f2`. The real signed-in app
restored its existing account and populated all 21 studio options. Every option
was reached in provider order using D-pad navigation. ABC, FX and Searchlight
Pictures each opened actual populated catalogs; Back restored each selected studio.
Disney/Pixar studio navigation remained functional. Across 61
native Hulu layouts, all 366 logo presentations were
transparent, with no text fallback required for this account. Native view centers
were within 0.620 design pixels of the
intended guide offset; tangent rotation error was below
0.011 degrees. Public screenshots,
complete redacted report and separate-UID export checksum are under
`evidence/releases/0.6.2/account-check/`. The legacy runtime receipt filename
`runtime-check/actual-pairing-check.json` explicitly identifies the Hulu studio scope;
no new TV-code pairing is claimed.

Build and debug/release lint passed. The resolved runtime graph remains 39
components, with unchanged dependency pins and notice assets. Packaging compares
all app/runtime files with the prior signed source snapshot and verifies existing
authentication/playback transport methods are unchanged after the studio addition.
Player, session store and rail source are unchanged. No new movie, physical-TV or
audible host-audio test is claimed; prior real licensed playback remains separately
identified under 0.6.0. Development upload targets are main and testing only.
Release, older artifacts, Pages, workflows and license must remain preserved.

Signed 0.6.2 source/APK uploaded to main and testing at
`f17f2321acdc7a40c7eb35ee8ce351ff32f30cce`. Independent GitHub reads matched
all 60 staged blobs/sizes and preserved all 28 non-target files, including older
APKs, Pages, workflows and license. The downloaded HTTP200 APK matched the exact
tested checksum. Release remains unchanged; no publication workflow was dispatched.
Receipts: `github-upload-0.6.2-20261201/`. Numbered APK/source artifacts remain
unchanged after packaging; this status note records the subsequent upload.

## Prior: 0.6.1 genre labels follow the visible guide

Genre labels now derive their positions from the same quadratic path used to draw
the faint guide under the central image. Spacing is measured along the path using
actual text widths; rotation follows the local tangent. A consistent normal gap
keeps the words clear of the line. The independent ellipse and fixed genre-angle
table are removed. Remote focus, the provider's category order, frameless styling
and Back restoration are preserved. Brand-menu layout is unchanged.

The exact signed APK SHA256 is
`dd4d8b3e8ce7c8443c33c5a159f401a870050633aeedfb2623875874a737adb5`.
On the signed-in TV emulator, all six initial categories render along the line,
all 23 returned categories are reachable, a category populated from Disney, and
remote Back restored Comedy. Actual native layout diagnostics recorded 41 layouts;
centers stayed within 0.65 design pixels of the intended path offset after integer
placement. Public screenshots and complete report are in
`evidence/releases/0.6.1/account-check/`. The legacy runtime receipt filename
`runtime-check/actual-pairing-check.json` explicitly describes this UI-only scope.

This update changes TvUi.java and app version metadata only. Packaging checks the
remaining app/runtime sources and assets against the signed 0.6.0 source snapshot,
and verifies that dependency/build settings are unchanged. The resolved runtime
remains 39 components with identical notice assets. Actual account restoration,
menus and genre navigation were checked on 0.6.1. No new playback, 85-title rail or
profile-switch test is claimed. The full licensed movie/rail evidence for unchanged
code remains under 0.6.0. Only main/testing development uploads are authorized;
release, older numbered artifacts, Pages, workflows and license remain preserved.

Signed 0.6.1 source/APK uploaded to main and testing at
`c14a0a927a736fccf2e4e58e5c5c3c3e28f73ab6`. Independent GitHub reads matched
all 60 staged blobs/sizes and preserved all 25 non-target files, including older
APKs, Pages, workflows and license. The downloaded HTTP200 APK matched the exact
tested checksum. Release remains unchanged; no publication workflow was dispatched.
Receipts: `github-upload-0.6.1-20261201/`.

## Prior: 0.6.0 borderless main screen and full-height content circles

The latest user correction removes all app frames, outlines and focus boxes,
including Android's default focus highlight. On-screen Back/Main menu controls
are removed; remote Back handles navigation and closes popups. The unnecessary
account screen is gone. The main screen directly shows Sign in or Sign out
according to the connected account state. Clicking the active profile image
loads a popup of the other account profiles over the main screen, retaining PIN
and Junior Mode checks. This account returned one profile, so its actual popup
correctly reports that there are no other profiles; no profile was changed and
no sign-out was performed during verification.

The exact supplied Smooth Disney+ wordmark is used in the app/sign-in headers,
launcher icon and TV banner. The application ID and private signing identity are
preserved. Main profile artwork is enlarged to 430 design pixels, collection and
Continue Watching circles to 500 of the screen's 540 pixels, title-details art
to 420, and the series header art to 152. Provider square/4:3 backgrounds are
preferred when available before 16:9 fallback, using higher-resolution artwork.
The title circle directly opens details and displays a transparent provider title
logo, or text fallback, plus rating/year/runtime inside its lower area. Extra
text beneath the gallery circle is removed. Details retain automatic description
scrolling and full optional metadata. Focus uses an underline or small accent,
with no control borders or circular focus rings.

The right-hand main menu offers For You, Disney+, Hulu, ESPN, Watchlist and
Continue Watching. Disney+ opens the existing curved brand screen. Actual global
navigation supplies hub actions and the configured avatar endpoint supplies the
active profile image. Generic concept photography remains limited to brand/genre
navigation. Catalog, title, progress and playback fields come from Disney.

Content cards remain in one frameless left rail. Provider pages append in place
with up to 80 rows of lead; posters preload 64 positions ahead on six workers,
while hero images/title logos use two separate workers. Artwork caches are bounded
to 64 MiB decoded memory and 128 MiB compressed private disk storage. Only returned
next-page references are followed. Finite collections stop at the provider end;
slow forward buffers retain the filled viewport without a loading footer. Account
refreshes remain serialized and persist rotated tokens even if navigation changes.

Final installed APK SHA256:
`880a1244c93edb2b5d9bf9c100dc2ec0fa3a094c5e9f257a2f601d1158eb9e63`.
On this exact build the main Sign out caption, absence of on-screen Back/account
controls, profile popup and remote Back, actual avatar/wordmark, and all five hub
catalogs passed. The left rail passed 85 Down presses, loading 200 provider titles,
with three filled posters in five rendered-pixel samples, no loading messages or
buffer-edge waits, and preserved focus/history. The first movie-check attempt
tapped a disabled prior screen during loading; its failed receipt is preserved.
The helper now waits for enabled controls. Direct circle opening on the loaded
movie gallery was independently observed. This exact build then passed Disney
license HTTP200, native Widevine key acceptance, first video frame, nine advancing
rendered heartbeats, pause/resume and remote Back without a process restart.
Complete native export: 5,544,258 bytes, SHA256
`723dcc4eed43db2379eeb2ae190a83d8f5ea96e285e62569d695d42457ae6a36`.
Aggregate: `evidence/releases/0.6.0/runtime-check/actual-pairing-check.json`;
its filename is legacy and the scope does not claim a new pairing attempt.

Build/lint passes with zero errors and 36 warnings per variant. RecyclerView 1.4.0,
Media3 1.11.1, OkHttp 5.5.1, AGP 9.5.3 and Gradle 9.9.3 were verified from their
maintainers December 1. The 39-component runtime graph has matching collected
upstream notices. Complete real-run reports use an Android read grant to a
separate UID. Native export bytes are preserved without Windows newline conversion;
untimed report-status metadata is separate from timestamped events. Earlier
provider, build and harness failures remain as historical evidence. Passwords,
PINs, codes, tokens, account/profile identifiers and raw personalized responses
are excluded. These are real TV compatibility-emulator results; physical-TV and
audible host output are outside the observed scope. main/testing development
upload is authorized; release promotion remains unauthorized.

Signed source/APK uploaded to main and testing at
`8282da1073d1fcc0b132f660f0f6ebd114184c68`. Independent GitHub reads matched
all 60 manifest blobs/sizes and preserved all 22 non-target blobs, including
older packages, workflows, Pages and license. An HTTP200 download of the exact
commit APK matched the tested SHA256. Release remains
`734f5e5fd03dc2201b0dd736ffef67c25a21e0f7`; no publication workflow was
dispatched. Upload receipts: `github-upload-0.6.0-20261201/`. Numbered source/APK
artifacts remain immutable. The signed-in emulator is left on the new main screen.

## Prior: 0.5.1 circular UI and real playback verified

Implemented the supplied six concepts as native focusable TV screens: main-menu
Sign in and curved brands, Disney categories, featured/collection browsing,
title details, Continue Watching, seasons and episodes. Sign-in, profiles and
player controls share the warm black/ivory/coral styling. Long descriptions
scroll automatically after four seconds; there is no extra description button.
Only generic navigation scenes use concept photography. Actual title artwork,
metadata, actions, categories and progress come from Disney. Optional fields
remain optional; no fictional titles, fixed progress or subscription claims.

The user authorized Disney sign-in in the emulator. Real account verification,
profile selection (0.5.0), encrypted session restoration and fresh active-profile
checks succeeded. Provider menus returned six brands and 23 categories. Actual
artwork loads succeeded without account headers. Curved-menu D-pad navigation,
populated Comedy titles, collection paging and Back restoration were observed.
Series opens its actual first season automatically; season switching, selected
season indication, three visible episode rows, actual episode playback and
restored episode/season focus all passed on the final signed APK.

Final installed APK SHA256:
`ea662213177e0c6cefe91019f538b39b9874a81d1072e6e5e3adb319ced9f91d`.
On that exact build, Romy and Michele's High School Reunion and a Bad Batch
Season 2 episode passed native Widevine key acceptance, video first frame,
advancing rendered playback and Back with successful background transport
cleanup. Luca also played at 1280x720 during 0.5.1 development; remote pause,
resume and Back passed on the prior candidate with identical player code.
Final menu/genre navigation and automatic description scrolling were verified.
The actual Continue Watching page returned one item and a matching progress
object; positive remaining-time/resume values were not supplied in this check.
Progress display reads provider state; this build does not write playhead markers.
Watchlist Add/Remove and Trailer use actual returned action context. No Watchlist
mutation was performed during verification.

The original real media HTTP400 was `client.bad-request`: "Header
x-application-version was not found (field applicationVersion)". The app now
sends its application version, the configured Bearer and edge-protocol headers
and the maintained SDK User-Agent format. Streams preserve the first actual
provider source; native CDM security is never overridden. The first successful
movie run exposed TLS pool cleanup on Android's main thread; transport cleanup
now runs in a background thread and the actual Back regression passes. Large
on-screen log previews are bounded while Save / share exports the full report.
Earlier failed checks, crashes and complete reports remain as evidence.

Complete final report: 1,786,841 bytes / 3,261 JSONL lines, transferred under a
content-URI read grant to a separate UID, SHA256
`837b7a71120d6121be16f4b535a679914071b647bd285e6ad1456c6ef9857a0c`.
Run `38e9c647-ca95-40a9-8629-848e48d9a2f7`, final UI operation
`8eebfc6c-45bd-41cc-af77-81805eecd8cf`. No uncaught exception in that run;
logging_failure=false. Account names, IDs, tokens, codes and raw personalized
responses are excluded. Exact-build aggregate:
`evidence/releases/0.5.1/runtime-check/actual-pairing-check.json` (legacy filename;
its scope is authorized-account/movie verification, not a new pairing attempt).

Final build/lint succeeds. Media3 1.11.1, OkHttp 5.5.1, AGP 9.5.3 and Gradle
9.9.3 were reverified December 1. The actual 35-component runtime graph matches
0.4.0, retaining its published license declarations and bundled notices. The
interactive TV compatibility emulator remains signed in and open. These are
real emulator results, not a claim about a physical TV or audible host output.
The numbered 0.5.0 artifacts remain immutable. Build/lint: zero errors and
31 warnings per variant. Signed 0.5.1 source/APK uploaded to main and testing at
`3475d9bbe9e0570534698c55823b63ff1f021463`. Independent GitHub API verification
matched all 54 manifest blobs/sizes and preserved all 19 non-target blobs,
including older APKs, workflows, Pages and license. An independent HTTP200
binary download matched the exact tested APK SHA256. Release remains
`734f5e5fd03dc2201b0dd736ffef67c25a21e0f7`; no release promotion or workflow
was dispatched. Receipts: `github-upload-0.5.1-20261201/`. One preparation
failure referenced the older 0.3.0 user-test receipt with the new date; corrected
to its original November 30 filename before any upload. Product/APK bytes did
not change. Earlier milestones below are historical evidence.

## UI concepts received

The user supplied four high-fidelity concepts covering featured/home, title
details, Continue Watching and series/episodes. Original JPEGs are preserved
under `design/references/`, with verified hashes in `design/reference-import.json`.
`design/UI_DIRECTION.md` records the visual mapping, D-pad behavior and actual
provider-data requirements. This reference-only change does not alter the APK
or claim that the visual redesign, trailers/watchlist or progress UI is built.

## Current: 0.4.0 actual playback and genres

User reported all requested 0.3.0 checks passed and explicitly requested watching
a stream and populated genres. Do not repeat earlier milestones as blockers.
0.4.0 adds Media3 1.11.1 (verified newest stable from Google Maven November 30),
provider playback-action resolution, authenticated media payload, original first
source URL, Widevine through Android CDM and fixed configured Disney license
endpoints. Stream requests carry no account Authorization; license headers are
restricted to the exact configured endpoint, including on redirects. Real DRM
security level selects the maintained ctr-high/ctr-regular request contract;
no security-level override or DRM/key extraction. Provider SGAI media URL is
preserved intact. Player supports native remote controls, seek, audio/subtitles,
resume when provided, explicit retry of the same selected title, Back and stop
on background. Tokens/signed URLs stay in memory and never enter reports.

Genres are populated from actual movie/series page title metadata; if necessary
the first four returned collections are fetched to obtain genre-bearing titles.
Genre menus use localized provider values and actual returned title actions.
This is a loaded-title index, not a fabricated exhaustive catalog. User-reported
browsing success is in `evidence/user-test-0.3.0-20261130.json`.

Diagnostics include media/license/provision attempts and correlated redirect
hops, HTTP/status/structure/timings, native DRM environment, license-accepted and
first-frame events, Media3 error codes/exception locations and explicit cleanup.
Media3 raw exception logging is disabled to prevent signed URL leakage; complete
structured app diagnostics remain active. The actual resolved 35-library runtime
graph and Apache license declarations/notices are recorded before final build.

Final 0.4.0 build/lint passed with zero errors / 25 warnings per variant. The
initial compile failure was a checked JSONException in a diagnostic fallback;
it was fixed without changing provider behavior, and its build log is retained.
Resolved 35 runtime components and their published/inherited Apache license
declarations were collected; complete Apache text and component notices are
bundled in the final APK. New dependency APIs were inspected from maintainer
1.11.1 source artifacts before use. Existing Gradle/AGP/OkHttp versions were
reverified current; provider config remains byte-identical to the prior contract.

Exact installed APK SHA256
`055958025eeec6a2466a984063b1ecfa388d18eeacce0d2aac772da430147fce`
passed signed 0.3.0->0.4.0 upgrade, cold launch, actual Widevine environment
initialization (isolated emulator L3, Media3 1.11.1), real Disney code/HTTP201
pairing/HTTP101 authenticated handshake, remote Cancel and complete report export.
Operation `6ad36f1b-df0c-49f6-b60c-b1c490f3e73c`, Android run
`d635fe9b-0745-4315-b77a-3ad4394f7446`; report 73775 bytes/148 JSONL lines,
history retained, code excluded, logging_failure=false. This machine has no
authenticated account session: protected Disney licensing/first-frame playback
and populated Genres were not exercised here and are not claimed as verified.
The implementations are in this build; this is not another browsing-only APK.

0.4.0 source and signed APK uploaded to main/testing at
`0b8943e942e1414f8365629f1470c8af5d3c91d1`. GitHub API independently verified
all 38 manifest blob hashes/sizes and preservation of non-target files/old APKs.
Pages/workflows/license unchanged; release remains 734f5e5. No publication
workflow dispatched. Receipts: `github-upload-0.4.0-20261130/`. The isolated
emulator started for the checks was stopped after remote verification.

## Current: profiles/home passed by user; 0.3.0 browsing milestone

The user reported profiles and home titles working in 0.2.0, and requested next
steps. Evidence: `evidence/user-test-0.2.0-20261129.json`. PIN/Junior exit,
restoration and playback were not separately confirmed. Preserve those limits.
0.3.0 adds selectable home collections, collection pagination, title metadata,
seasons/episodes and in-memory Back/focus/scroll history. Provider-declared
actions/IDs/configured endpoints drive requests; no generated entity/stream URL
or silent content substitution. The final UI remains the user's design work.
No playback, watchlist writes or resume/progress mutations. New authenticated
catalog navigation paths still require the user's TV test.

Build/lint for 0.3.0 passed with zero errors / 16 warnings per variant. Exact
installed APK SHA256 `562fbc278f380cd1a6bd13ba111392a8d5f2ee07a2d3c18c2558abd8df5c9f3a`
passed the signed 0.2.0->0.3.0 upgrade and current-run real provider pairing check
`8eb99182-f020-4974-bd9d-a781f96e66d0`. Android run
`39277e4e-7aa7-490d-a12d-93d925773615` confirmed initial D-pad focus/entry, actual
TV code and expiry, HTTP201 setup, HTTP101 socket/authenticated handshake and
D-pad Cancel. Complete 60461-byte/121-line report exported to a separate UID,
retained history, excluded the code and reported logging_failure=false. The
emulator has no signed-in account; this check is not proof of collection,
details, pagination, episode access or browser Back navigation working on TV.
Those paths are implemented from the inspected maintained provider contract.

0.3.0 source and signed APK are uploaded to main/testing at
`c3bf3c72aed60a58e6391271caa49b9588179168`. All 35 manifest blob hashes/sizes
were independently verified through GitHub. Previous APKs and every existing
non-target file, including Pages/workflows/license, were preserved. The release
branch remains at 734f5e5; no publishing workflow was dispatched. The workflow
blobs were checked against the inspected baseline before the atomic push. Upload
and verification receipts are in `github-upload-0.3.0-20261129/`. The isolated
emulator started for these checks was stopped after verification.

## Current: user reported successful 0.1.1 test; profile/data milestone

The user said "The test succeeded please proceed with next steps" after the
0.1.1 upload. Treat login as user-reported successful. No account report was
provided, so do not invent method, device, refresh/restoration or playback proof.
0.2.0 adds fresh account profile retrieval, explicit profile switching with PIN
where required, encrypted rotated-session persistence and independent active
profile confirmation, followed by a bounded read-only home-data preview. The
final UI is still the user's design work. No playback or watchlist mutation.
New profile/catalog network paths require the user's authenticated TV test.

0.2.0 is uploaded to main and testing at
`6068d4e1a383f55719cc40dcd1f2d4066a9b5b4b`; all 33 prepared blob hashes and
sizes were independently verified through GitHub. Old APK 0.1.1 is preserved.
The repository had external commits f2615ca/67e2087 that removed the Kodi scaffold
and added Android workflows; they were inspected and preserved. The baseline
release head was already 734f5e5 before our upload and remains unchanged. Existing
Pages/workflow/license files were not changed. No workflow was dispatched.

Automatic approval review initially rejected the push due to an inferred public
release side effect. Read-only evidence established that Build APK is the only
push-triggered workflow, with contents:read and no publishing commands, while
Update repository has workflow_dispatch only. Its prior runs had completed.
After these checks the normal Git upload was approved and succeeded atomically.
The review was not bypassed. Trigger evidence and upload/verification receipts
are in `github-upload-0.2.0-20261129/`. Additional preparation failures were caught
before any push: local default text encoding, changed remote baseline and an
index operation that would remove the previous APK. UTF-8 and exact manifest
paths fixed the preparation; preserved-file assertions passed before pushing.
The isolated emulator started for this run was stopped after verification.

0.2.0 build/lint passed (0 errors, 17 warnings per variant); signature/packaging
verification follows. Lint initially rejected the legacy Back override; the
implementation now registers Android's API33+ Back callback and handles legacy
TV Back keys separately. The failed lint XML and successful build log remain in
`evidence/releases/0.2.0/`. The log-display wrapper later looked in a duplicated
relative directory after build.ps1 changed its shell location; the actual build
completed successfully, verified from its log and both lint XML reports.

Exact signed APK SHA256
`d74af357f1a63e31737aba341ab0c6ece427ed367c68f198f806763ea51b75ea`
passed in-place 0.1.1->0.2.0 upgrade and real-service login regression on the
isolated TV compatibility emulator. Initial Send-code focus, D-pad entry to TV
pairing, eight-character code/expiry, HTTP201 pairing setup, HTTP101 socket,
authenticated handshake, D-pad Cancel, preserved report history and complete
47954-byte/96-line report export to a separate UID were confirmed. Current run
`b61aebcc-3c36-48d7-abae-87b6819b7193`, check operation
`c06afbbd-f507-4256-8396-4d66a84dba48`. No activation code entered the report;
logging_failure false. This regression did not authenticate an account and does
not verify the new profile/catalog paths. They are implemented against the
inspected maintained contract and require the user's TV test.

Published build versions were reverified unchanged before this implementation;
the current fetched provider configuration also matches the prior SHA256.
Explore v1.10 is an inspected provider contract, not a claimed latest app version.
The original maintainer reference remains Slyguy 0.20.33. Do not bundle its source.

## Current repository authorization

The user now explicitly requests uploading the current source and signed login
APK to `AgreeWithScotty/Smooth-Dis`, to `main` and existing `testing`. They
clarified that "test" means `testing`; do not create `test`. Repository access
is verified. This supersedes the historical local-only gate below. Preserve
the Kodi scaffold, Pages files, release branch and existing license. Final
account authorization/restoration and playback remain unverified. Upload
receipts are retained in `github-upload-20261129/` after the operation.

Upload completed and independently checked through GitHub's Git-data API:
commit `61058349feaa4e003d53bd5384e3cd0caecb7007` is on both `main` and `testing`.
All 28 uploaded file blob hashes/sizes match the prepared manifest. Existing
files other than the root README are byte-identical, including the Pages/Kodi
scaffold and license. `release` remains at its previous head; no `test` branch
was created. The connector's write request returned integration HTTP403; normal
Git credentials completed an atomic fast-forward of both branches. A local
line-ending staging mismatch was caught before pushing, corrected by disabling
Git normalization for this upload, and its failed receipt retained. APK/runtime
code did not change. Exact source files match the tested APK's source snapshot.

## Latest: 0.1.1 TV-code login implemented; real handshake verified

FINAL CHECK PASSED for APK SHA256
`0cf8c071510b2ff85b62b3d84c00b7fb00f654f7745d059122c7aab096f35e6f`.
Current-run receipt `cb1ec7e1-9414-4773-a639-9de7e23aa127` independently confirms
the installed APK hash, eight-character code/expiry UI, HTTP200 activation,
HTTP201 pairing setup, HTTP101 socket and authenticated HMAC/challenge handshake,
remote Cancel, and complete35394-byte/71-line report transfer to another UID.
The code was absent from the report, prior0.1.0history survived, logging_failure
false, and account_never_marked_verified true. Initial entry on this final run
used the observed native button; D-pad mode was then established and Cancel
focus/activation verified. Do not claim the initial-entry path was a D-pad click.
Build/lint:0errors/13warnings per variant, plus successful signature verification
in packaging. Old0.1.0APK/source SHA256 values were rechecked unchanged.

User requested continued login work. Added an explicit “Sign in using another
device” option alongside the existing email-code form. It requests Disney's
actual license plate, uses the region returned by real device registration to
select configured connection-pairing/WSS endpoints, verifies the provider's
encrypted challenge and authenticated acknowledgement, then displays the actual
TV code with the server expiry interval. The user authorizes it only through
`https://www.disneyplus.com/begin`. The account event/token exchange/refresh/fresh
account verification path is implemented; none is treated as verified merely
because an anonymous device or pairing socket was authenticated.

Real signed emulator run obtained an eight-character code, a ten-minute expiry,
pairing service HTTP201, WSS HTTP101, verified HMAC/challenge/acknowledgement,
and usable code/expiry UI. Remote Cancel closed the socket and returned to the
email form. The complete 16404-byte/34-line report transferred to a separate UID,
retained0.1.0history, and excluded the actual code. No email/code/account data was
submitted to authorize an account. This is actual service/transport evidence,
not login-success, token-exchange, profile, content-entitlement or playback proof.

After that initial run, tightened null/missing authentication-value checks and
added the complete runtime notices. Final same-code-path live check results are
in `evidence/auth-pairing-20261129/actual-pairing-check.json`; its exact APK hash
must match packaging. Individual runs and complete reports remain alongside it.
The0.1.0->0.1.1 signed upgrade was exercised in the first run; later same-version
candidate installs also preserve history. The final version is0.1.1-login-private,
versionCode2, with the same independent local signing identity as0.1.0.

Also added “Retry saved sign-in,” cleared stale verified-status text during a
recheck/failure, stopped treating isSubscriber alone as proof of actual content
access, honored cancellation before local sign-out, and rejected null/empty
account/token values. Ready-state focus now explicitly selects Send sign-in code
and logs the actual focus result. Real saved-account restoration and OTP/security-action
roundtrips remain unverified. No fabricated account or mock-provider tests.

Final-check setup failures remain in the per-run JSON receipts. One launch did
not bring the expected window forward; a retry used an unsupported Android shell
option; later the emulator's touch mode had no focused control, making the first
D-pad key establish focus instead of navigate from an assumed selected button.
Verified the app cold-launched, inspected the actual missing/email focus, added
the explicit ready-state focus, and corrected the harness to inspect controls and
leave touch mode before navigating. No protocol change was made to hide these
failures. The exact final installed APK hash was independently read back from
Android. Its active real pairing attempt was continued without requesting another
provider code. The older 0.1.0 checker now refuses to run on TV-code builds, so
its historical file-based UI dump cannot accidentally save a verification code.

Diagnostics now include redacted pairing routes, handshake HTTP status, attempt
IDs, stage timings, frame sizes, HMAC/sequence/structure checks, explicit cancel/
cleanup/failure. Activation codes, session/connection IDs, keys and payloads never
enter diagnostics. The UI inspection streams XML in memory so no code-bearing
hierarchy or screenshot artifact is saved. Expired/canceled codes are removed
from the display; code expiry and post-authorization failure paths are implemented
but were not artificially forced to claim real server results.

Newest stable OkHttp5.5.1 verified from published Maven metadata November29;
AGP9.5.3/Gradle9.9.3 reverified unchanged. Disney's actual TV config was re-fetched
HTTP200 and byte-identical to the inspected contract. Slyguy latest listed
research package0.20.33 reverified. Runtime graph: OkHttp Android5.5.1, Okio JVM
3.18.1, Kotlin stdlib2.2.21, JetBrains annotations13.0, AndroidX annotation1.10.0,
startup-runtime1.2.0, tracing1.0.0. Transitives follow the current maintainers'
resolved dependency graph, not independently guessed pins. Published license
declarations and Apache text were checked and bundled in assets. No application
license change. Build/lint pass; current warnings recorded by package validation.

Package tooling derives artifact versions from built metadata, requires the real
check's matching APK SHA256, verifies signature/non-debuggable/CRC/lint and refuses
to overwrite an existing numbered APK/source ZIP with different contents. Old
0.1.0APK/source artifacts remain unchanged; old validation is archived before the
current pointer is updated. Preserve the signing key and all report history.

WORK REMAINS LOCAL. Smooth-dis main/test gate stays unmet until a real account
login/working prototype is demonstrated. No repository writes, release workflows,
public distribution or ScottyWins changes. User continues designing the final UI;
no catalog/player/visual redesign or neighboring Prime/Kodi code changes.

## Latest: conditional Smooth-dis repository authorization

User designated `Smooth-dis` on GitHub and explicitly restricted pushes to
`main` and `test`, only when there is a working prototype. Recorded in AGENTS.md,
README.md and `evidence/repository-policy.json`. Keep current work local. Current
0.1.0login APK has no real verified account login and does not meet the gate.
No extra feature checklist was imposed; active implementation scope remains
login first while the user designs the UI. Prime's `testing` branch convention
must not replace this project's explicitly requested `test` branch.

Read-only connected GitHub lookup for `AgreeWithScotty/Smooth-dis` returned 404.
That owner is inferred from existing projects; repo existence/access is not
verified. No repository, branch, commit, upload, release or workflow was created
or changed. No product code, version, signing key, APK or source ZIP changed.
Historical “no destination authorized” statements below describe the earlier
state and are superseded by this conditional main/test authorization.

## Latest: UI data discovery from signed-in Brave

User asked what Disney returns to guide their own UI design, then supplied that
Disney+ was already signed in through Brave. Read-only inspected the existing
Hulu hub, a real movie-details XHR (200/213ms, second 200/141ms), movie Details,
and a series/episode/Details page. No Play/Trailer/Watchlist/profile actions or
account changes. DevTools closed and original Hulu hub restored afterward.
Saved the evidence-qualified field/design map in `UI_DATA_MAP.md` and sanitized
observation in `evidence/brave-ui-data-observation.json`. No browser session or
credentials were copied to Android; account login there remains unverified.

Actual response root `data.page`, with visuals/actions/containers/style/refresh.
Confirmed art references, descriptions, title, metadata, badges, network and Hulu
subscription attribution. Website confirmed runtime/year/genres/maturity rating,
director/creator/cast, format flags, seasons/episodes, suggestions and extras.
Keep optional variants/title metadata optional. Quality in Details advertises
title formats, not guaranteed device playback. Personal progress/profile data
remain mapped from the current published client rather than observed in our
Android account responses. Native DevTools editor exposed partial virtualized
text; do not claim a complete raw authenticated catalog capture exists.

Reverified newest listed Slyguy Disney+ research package0.20.33; mapper provenance
and diagnostics in `evidence/ui-contract-inspection.json`. New inspection script
is research-only; no product APK changes, rebuild or publication in this pass.
The prior0.1.0APK/source ZIP and their recorded hashes remain unchanged.

## Login milestone

User confirmed one combined Disney+/Hulu Android TV app with a different UI
from Amazon. Latest steering: the user is designing the UI; work on login first.
No UI preview was delivered, and no app/repository distribution was authorized.

Implemented a separate app, `com.scotty.disneyhulutv`, version
`0.1.0-login-private` / code 1. Plain MyDisney email-code login, explicit OTP
verification/action-grant exchange, fresh authenticated account check before
success, encrypted Android Keystore session storage, refresh/reverification,
local sign-out, resend cooldown, cancel/attempt invalidation and original-style
read-only report attachment sharing are present. No passwords are requested.
No catalog, video player, profile switching, source substitutions or guessed
stream URLs were added. Prime/Kodi product source remains unchanged.

Real signed-APK Android 16 TV compatibility-emulator run completed:

- Installed/started the non-debuggable signed app.
- Actual Disney TV configuration HTTP 200, 298 ms.
- Actual Disney anonymous device registration HTTP 200, 157 ms.
  Device attributes came from the real emulator, not an invented NVIDIA device.
- Initial D-pad focus on Send sign-in code, remote Cancel, cleared form and
  remote opening of complete report observed in actual UI hierarchy.
- Original sharing action transferred the complete 4267-byte/10-line JSONL
  report to a separate UID under a content-URI read grant. Declared/read sizes
  matched, recipient saved it, logging_failure false.
- Debug/release builds and lint passed, zero errors / eight warnings each.
  Warnings concern vector banner size, fixed orientation and untranslated UI
  literals in this deliberately plain private milestone. APK signature verified.

Evidence: `evidence/actual-emulator-check.json`,
`evidence/signed-app-complete-report.jsonl`, `evidence/package-validation.json`.
The report has explicit anonymous_device_only true / account_verified false.
NO real email was entered, NO OTP was sent, NO account login/restoration was
verified, and NO playback or ONN-specific result is claimed. The next real test
is installing the supplied APK on the user's TV, entering their MyDisney email,
requesting/entering their code and checking the server-confirmed outcome. If it
fails, the app's complete report provides stage/status/protocol/error evidence.
Do not ask for email/password/verification-code values in chat.

Two report-check harness failures were retained: Android uppercased its dialog
button labels, then directly opened the only sharing target instead of showing
the chooser the script expected. The actual app export already succeeded.
The harness now handles both behaviors; the receipt was collected without
repeating another provider login/bootstrap run. These were harness failures,
not evidence of provider-login failure or app-export failure.

Version metadata from maintainers verified November 28: AGP 9.5.3, Gradle 9.9.3,
Android SDK 37.2 / Build Tools 37.0.0. No runtime library dependencies were added.
Selected newest published Windows x64 Temurin artifact jdk-27.0.1.0.2+1, checksum
verified. Later overall jdk-27.0.1.1+4 has no Windows artifact; the Adoptium API
returned HTTP 403, so GitHub release metadata supplied the selection. Final
build uses the verified project-local JDK27, not the old installed JDK21.
Initial sandbox network/local-daemon restrictions were resolved through normal
reviewed escalated calls; no permission/configuration controls were changed.

Slyguy's newest published Disney+ package was verified as 0.20.33 from the
maintainer's directory and inspected only as protocol evidence. The actual
provider SDK configuration returned HTTP 200 and its hash is in
`evidence/initial-research.json`. Do not call SDK19 the newest Disney app; it is
the inspected wire-contract configuration. Account/catalog coverage and any
future provider SDK changes still require real evidence.

Keep private signing keys for future in-place updates. Source package excludes
signing material, downloaded tools, raw public reference Python and marketing
HTML. No GitHub/public/release/ScottyWins writes occurred. Prime's standing
main/testing upload authorization is project-specific and does not apply here.
