# Whole-app streaming behavior audit — December 3, 2026

## 0.7.1 correction and actual remote verification

The 0.7.0 tap-driven checks below are historical; they did not establish minimal
remote behavior. Before the 0.7.1 correction, primary Android TV/controller/player
and Disney+ documentation was researched in
[REMOTE_BEHAVIOR_CONTRACT.md](REMOTE_BEHAVIOR_CONTRACT.md).

The exact signed 0.7.1 APK passed 208 checks: 141 main/player/library checks,
31 genres, six Disney hubs, 21 Hulu entries, rendered normal-color focus and real
provider/native evidence. Dedicated keys were checked both through the focused
native view and Android's global media-session dispatch. Six foreground players
received native accepted licenses and decoded frames; three had advancing
heartbeats. Two actual media ends returned once to the exact launching menu.
Seasons, episodes, one-season shows, Next Episode, Home pause, Resume, Stop,
settings and Back restoration passed without navigation taps.

Compound set IDs and returned entity/layout parameters are preserved on all
pages. Twenty Hulu networks returned real titles; Nickelodeon's response explicitly
returned zero containers and a provider unavailable state. An unavailable ESPN
event was checked as availability, then a later returned program was explicitly
selected and opened. No automatic title/source substitution is used.

Selected marks and genre names keep normal colors with the existing underline.
All six protected arc sections and reference/lock bytes are unchanged. Public
screens were visually reviewed and rendered guide samples compared. No private
profile/credential values or protected video pixels were exported.

The private source archive contains `evidence/releases/0.7.1/account-check/`
verification, the complete merged real run, original export receipts/hashes and
nine matching-APK remote proofs. Older pilots are retained locally. Physical TV
output, fresh login/other protected profiles, live playback and injected outages
remain outside this emulator verification. Cloud progress synchronization is not
claimed; this TV's local history/progress remains functional.

## Historical 0.7.0 audit

This audit covers the existing Disney+/Hulu Android TV app. User requirements,
including the immutable studio/genre arc and return-to-menu at playback end,
take precedence over general platform recommendations. Real provider/native
evidence is required; a source review is identified separately from a real run.

| Area | Expected behavior | Initial finding / work |
| --- | --- | --- |
| Account | Saved sign-in restores; invalid input is actionable; cancellation is safe; sign-out clears this TV only | Review and preserve encrypted authentication; keep the authorized account during other checks |
| Profiles | Avatar opens chooser; cancellation preserves focus; switching clears old profile data; PIN restrictions are respected | Verify real chooser, isolation and cancellation; do not bypass protected challenges |
| Discovery | For You, studios, genres, Movies/Series and collections use actual provider actions and complete pagination | Recheck real scoped membership, deep scrolling and Back; remove fixed Continue Watching collection assumption |
| Search | Actual provider matches; responsive input; stale results discarded; empty/error states; title routing and Back preserve query | Missing; implement provider-backed search |
| Movie details | Description, real trailer, Play/Resume, restart and Watchlist behave consistently | Restart missing; add progress-aware actions and real mutation refresh |
| TV details | Show → seasons → selected season's episodes → selected playback, including one-season shows | Preserve 0.6.17 flow and exact focus restoration |
| Player | Controls time out; first Back dismisses visible controls; hidden-controls Back exits; pause/seek/restart work; actual end returns to menu | Preserve and broaden actual 0.6.18 checks; add explicit restart/available-next actions |
| Resume/progress | Save actual foreground position on pause/exit/interruption and periodically; restore per profile across relaunch; sync provider progress | Missing writes; implement actual returned telemetry context and local per-profile progress; exclude trailers/live |
| Audio/subtitles | Available tracks work; Off works; deliberate preferences survive a new title/relaunch | Verify native tracks; persist portable language preferences without stale track IDs |
| Lifecycle | Home/interruption stops foreground audio, retains paused playback/place; destruction persists position and releases resources | Home currently exits player; preserve a paused player while the activity remains alive |
| Watchlist/Continue Watching | Correct title actions, saved progress and refreshed lists; empty states; account/profile isolation | Recheck actual account lists and reversible Watchlist changes; discover CW from returned home data |
| Failures | Offline/HTTP/media failure offers useful retry/cancel/report, preserves prior content and progress; stale work never replaces a new page | Generic failures currently lack a direct retry; add recovery and preserve dialog focus |
| Settings | Accessible playback/preview preferences, diagnostics and clear state | Missing; add functional settings using the existing visual language |
| Visual/remote invariants | No frames/back buttons/loading text; clear D-pad focus; pinned left rail; auto-scrolling descriptions; exact arc unchanged | Lock and real native checks remain mandatory |

Sources checked December 3:

- https://help.disneyplus.com/article/disneyplus-navigate-app
- https://help.disneyplus.com/article/disneyplus-player-controls
- https://developer.android.com/training/tv/get-started/navigation
- https://developer.android.com/docs/quality-guidelines/tv-app-quality
- Maintainer-published SlyGuy Disney+ source, newest package 0.20.33 verified from
  its repository directory: search and foreground playback-progress protocol.

Do not claim unobserved fresh authentication, PIN entry, a protected Junior exit,
unsupported subscriptions, device-specific output formats or physical-TV tests.
Do not add account purchases, billing changes or public distribution under this audit.

## Real-run results

Completed on the final signed **0.7.0-streaming-basics-private** build (code 27),
APK SHA-256 `f8a2dc2ba33117f933ca8b416fd5c3a40fb0bab20169398c60c93b23452b4935`. All **40 concrete checks passed**.
Eight foreground player operations loaded actual Widevine licenses, decoded video
and advanced playback. Finding Nemo and Hulu's The Children's Book Job each
reached real media completion after real remote near-end seeking, then returned
once to their saved movie/episode menus. This is not a full watch-through claim.

Verified paths include provider title/actor search and query clearing/reuse,
For You/Disney+/Hulu/ESPN, all 21 Hulu studios, actual genre actions/exclusions,
Marvel pagination through its last real item (213 loaded titles at the
largest observed rail), pinned top focus, parent and canceled-request Back,
profile-popup cancellation, nested settings focus, reversible provider Watchlist
add/remove and refreshed library, explicit multiple- and single-season choosers,
selected episodes, native Restart, movie-details Restart, 10-second seeking,
controls timeout/paused Back, Home pause/retain/user resume, real following-episode
selection, saved positions/history across force-stop/relaunch, audio/subtitle
selection, 480p cap/Automatic restoration and completed/watched state.

The final cross-title test caught and corrected native subtitle None persistence.
Media3 1.11.1 preserves forced translations by ignoring other selection flags and
clearing preferred text language; it does not disable the text renderer. The app
now stores/reapplies those semantics. None remained selected on the Hulu episode
and again on Loki after another process restart. Language preferences retain only
portable values; ephemeral track/group identifiers never enter preferences.

Returned movie trailers actually played beneath details after a decoded playing
frame, with separate artwork restoration. Trailers/live never write foreground
positions or enter local history. The whole arc lock, all six protected sections,
reference assets, manifest, encrypted SessionStore, ContentRail, ArtworkLoader and
39 resolved dependency coordinates are preserved. Native selected media/Widevine
and media/license transport are preserved.

The real configured progress POST returned HTTP 404. The provider-config and
verified published-client contracts were checked; no alternate route was guessed.
This TV's profile-scoped positions and bounded actual catalog history work.
Cross-device progress sync remains unverified and is not claimed. The rejected
route has bounded backoff and complete redacted failure details.

Other limits: this account has one profile, so another-profile/PIN/Junior challenge
was not exercised; fresh OTP/pairing and sign-out were not repeated; physical-TV
output formats/full uninterrupted playback were not tested. Emulator airplane-mode
and console-latency changes did not interrupt actual provider requests and were
restored. Outage/player-retry behavior is implemented/source-reviewed, not claimed
as a passed fault-injection test. Arbitrary search terms returned fuzzy suggestions;
a provider-empty response and search-set pagination were not encountered or faked.

Exact assertions, native control values and eight complete report hashes are in
`evidence/releases/0.7.0/account-check/whole-app-verification.json` and
`native-observations.json`. Prototype failures/limitations are retained separately.
The account, original provider Watchlist and emulator connectivity are preserved.
No protected video, credentials or private account identifiers were captured.
