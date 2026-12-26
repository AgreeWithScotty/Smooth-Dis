# Smooth Disney+

## Episode autoplay in 0.7.10

When an episode finishes, Smooth Disney+ starts the next playable episode in the show's order. The manual Next button remains available. Back and Stop still leave playback. At the end of a movie or when the next episode is unavailable, the player returns to the menu.

For episodes saved in Continue Watching before this update, start once from the season list so the player can remember the season. The app never treats the next title in Continue Watching as the next episode.

The Android TV emulator played the end of one episode and advanced to the next without remote input. Back selected the new episode and returned to the correct season. Pagination, season changes, resumed episodes and physical TV autoplay were not covered in this run.


One Android TV app for both services, using Disney+ as the initial shared
provider. Current version **0.7.10-episode-autoplay-private** opens to the profile landing
screen after sign-in. The circle shows the actual active profile avatar; the
right-hand menu offers For You, Disney+, Hulu, ESPN, Watchlist and Continue
Watching. Disney+ opens the curved brand screen. The main screen shows Sign in while signed out and Sign out when connected.
Click the profile picture to choose another profile in a popup; there is no
intermediate account screen. Back navigation uses the remote. Controls have no
frames, outlines or focus boxes. The supplied Smooth Disney+ logo is used in the app,
sign-in screens and launcher branding.
Collections use one frameless left rail with continuous preloaded scrolling.
The nearly full-height 500-pixel hero circle opens details directly and displays a transparent provider
title logo (text fallback) plus rating/year/runtime inside its bottom edge.
Title details, Continue Watching, season and episode pages use the same styling. The existing native
Media3/Widevine player uses the same coral/ivory palette. The user previously
reported login, profiles, home titles and all requested 0.3.0 browsing tests passed.

Version 0.7.9 adds IPv4-first provider/artwork DNS, shorter connection/TLS budgets,
a single pre-send TLS-timeout retry, persisted provider navigation and recent
catalogs, quiet refresh after two minutes, and five parallel read-only launch
workers. Authentication refresh remains serialized. Requested unsigned CDN
scale sizes are 400-pixel JPEG posters, 900-pixel JPEG title art and 500-pixel
PNG logos. On the retained signed-in TV emulator, median Marvel entry after
relaunch fell from 1.34 to 0.63 seconds, Hulu studios from 1.61 to 0.44 seconds,
and Search from 1.19 to 0.94 seconds. Some other medians were slightly slower;
all 33 samples and cache/network limits are retained. See
[design/PERSISTENT_PERFORMANCE.md](design/PERSISTENT_PERFORMANCE.md).

Version 0.7.8 adds measured connection reuse/gzip, scoped catalog caching,
incremental first results, asynchronous watch-state/artwork work and automatic
episode-page append. On the authorized TV emulator, median Marvel revisits fell
from 1.73 to 0.47 seconds, Hulu studio revisits from 1.67 to 0.41 seconds, and
Search from 2.52 to 1.19 seconds. These three-sample native measurements include
ADB/polling overhead and retained disk artwork; cold startup is reported without
an improvement claim. See [design/BROWSING_PERFORMANCE.md](design/BROWSING_PERFORMANCE.md).

Version 0.7.7 corrects pending-request Back, abandons stale catalog work at safe
boundaries, retains account serialization across reopening, and keeps playback
paused if preparation finishes after Home. Newly appended pages receive the
same local watch state as their initial page. The full remote, player, TV
hierarchy, library, studio and genre matrix is documented in
[design/STREAMING_BEHAVIOR_AUDIT.md](design/STREAMING_BEHAVIOR_AUDIT.md), with exact
native/provider evidence and limits in the packaged validation report.
Canceled requests restore focus to the invoking button and can be reopened.
Known titles open their own movie or season page even when Disney returns an
unavailable state, retaining the provider's artwork and available actions.

Version 0.7.6 adds Smooth Prime's watched/remaining labels to cards, title circles,
movie descriptions, Continue Watching and episode rows. Exact saved timelines
show `8:10 played · 1:36:26 left`; percentage-derived estimates show `~`.
Completed and explicitly unwatched entries show Watched/Unwatched. Unknown
progress stays blank. Real movie and episode playback, returned labels and
app-reopen persistence were checked on the signed TV emulator build. Details:
[design/WATCH_TIMES.md](design/WATCH_TIMES.md).

Version 0.7.5 removes the runtime exclusion introduced in 0.7.4. Only Disney's
explicit short/trailer type fields, genre labels, badges and labeled collections
hide content. Unmarked titles, regular episodes and specials remain available
regardless of length. Network and genre title lists retain All / TV / Movies,
provider-scoped pagination and Back restoration. Description background trailers
remain enabled, as requested. Runtime is display metadata, never a hiding rule.
See [design/BROWSE_FILTERS.md](design/BROWSE_FILTERS.md) for classification and scope.

Version 0.7.3 added main-menu exit confirmation. The first remote Back displays
“Hit Back again to exit”; another Back within three seconds closes the app and
removes its task without signing out. Other remote input, screen changes and
leaving the app reset the confirmation. Back from a child screen returns to its
parent first. This supersedes the earlier stay-on-root behavior.

Version 0.7.2 removed full genre/catalog setup from startup. The active profile
and its picture resolve first; only brands and provider navigation are needed
before browsing. Full genre metadata loads on first Genres entry with its original
artwork, then uses a profile-scoped AES-GCM cache for fifteen minutes. Cache data
never grants authentication: every launch still verifies the account and profile.
Menu preparation keeps the landing controls usable. Initial title artwork gets
a maximum 200 ms head start and continues preloading in the background.

Three real cold reopens on the API 36 TV emulator were fully drawn in
1.31–1.53 seconds. Picture readiness fell from a 5.34-second median to 1.20 seconds;
startup response bodies fell from 4.71 MB/21 requests to 125 KB/four requests.
See [design/STARTUP_PERFORMANCE.md](design/STARTUP_PERFORMANCE.md) for exact metrics,
real provider/native evidence and physical-device limits. Credential storage,
player/DRM, remote/rail behavior, artwork fitting and the full arc remain unchanged.

Version 0.7.1 follows Android's documented minimal-remote playback controls:
Center plays/pauses, Left/Right seeks, holding a direction scrubs, and Up/Down
reveals controls and enables native action/settings navigation. Explicit D-pad
paths connect the profile, menu, title rail, artwork, Collections and header
actions. Closing the profile chooser restores the invoking avatar. Delayed
artwork/layout callbacks cannot reclaim focus after leaving the title rail.
Studio logos and genre labels keep their normal colors while selected; their
existing underlines identify focus. The protected arc and logo fitting remain
unchanged, with actual rendered-screen comparison as well as source checks.
Dedicated media keys route through the foreground system media session. Home
deactivates that session and pauses playback; releasing the player releases it.
Stop returns to the saved menu without marking the title completed.

Provider collection tiles now expand into their actual nested title collections.
Compound set IDs and returned entity/layout parameters stay intact on requests
and every next page. This restores full Hulu network collections instead of
displaying category names as dead title cards.
Direct returned movie/show actions, root pagination and a new catalog's own
scoped collections are retained. Artwork alone never makes a collection a movie.
The documented behavior and verification method are in
[design/REMOTE_BEHAVIOR_CONTRACT.md](design/REMOTE_BEHAVIOR_CONTRACT.md).

Version 0.7.0 added provider-backed movie/show/actor search, Restart, per-profile
saved positions and Continue Watching, audio/subtitle preferences and playback
settings. Home retains the paused player instead of leaving the show. Back and
request cancellation restore remote focus. Watchlist changes refresh the saved
library. Foreground trailers and live streams never overwrite movie/episode
progress. Continue Watching uses provider-returned collections plus the actual
catalog actions for titles played on this TV, including after app relaunch.

The earlier 0.7.0 run passed 40 provider/native checks, but its tap-directed routes
did not establish minimal-remote navigation. Its eight
foreground player operations loaded real licenses, decoded frames and advanced;
Finding Nemo and a Hulu Simpsons episode reached real completion after near-end
seeking and returned to their saved menus. Subtitle None remained off across a
new title and process restart, with forced translations preserved. The original
Watchlist and account were retained. Exact limits remain in the audit report.

Disney's configured progress-write endpoint currently returns HTTP 404 even
with its declared headers and the verified maintainer contract. Local resume and
history remain functional; cross-device progress sync is not claimed. The endpoint
has bounded backoff and its complete redacted failure is recorded. The behavior
audit, primary sources, actual checks and limits are in
[design/STREAMING_BEHAVIOR_AUDIT.md](design/STREAMING_BEHAVIOR_AUDIT.md).

Version 0.6.18 hides foreground controls after five seconds without input during
playback. Back dismisses visible controls while retaining the playing or paused
stream; Back with controls hidden restores the launching menu and selection.
Actual playback completion automatically restores that same menu once. Background
trailer completion keeps its separate artwork-restoration behavior. Native
visibility, timeout, remote-input and completion diagnostics record the real run.

Version 0.6.17 opens every TV show to its Season page. Select a returned season
to open its Episodes page, then select an episode to play. A single available
season still has its chooser. Back restores the selected episode, season and
show in order. Continue Watching keeps its explicit Resume action; opening its
show artwork uses the same season hierarchy. Selected-season pagination follows
the provider's returned actions and retains all episodes. The behavior contract
and primary research sources are in [design/TV_NAVIGATION.md](design/TV_NAVIGATION.md).

Version 0.6.16 restores actual parent screens and selected items with remote Back.
At the main screen Back stays within the app. Studio/network hubs are expanded
into actual title lists using their returned collections and paginated sources.
Genres combine matching movie/series category actions; studio/network collections
retain their scope. Shows retain the explicit Season and Episodes hierarchy described above. Missing landscape artwork uses the same title's poster/thumbnail. Native
layout, the content rail, all six protected arc sections and the entire lock are
preserved. No guessed titles, media URLs or alternate provider source is used.

Version 0.6.14 automatically plays available returned trailers behind descriptions.
Artwork stays until the first playing video frame, then disappears. Controls keep
focus. Without a returned trailer, such as The Martian in the observed account,
the artwork remains. Navigation and full playback release the background trailer.

Version 0.6.13 keeps the selected content card at the top of the left-hand rail.
Up/Down move the list to that position, with the next prepared cards visible
below. The final item and restored selections also align at the top. Native
focus records wait for the correct bound card; rapid key input retains the
requested logical index. Provider pagination, poster preloading, card artwork,
source actions, genre exclusions, the arc and playback behavior are preserved.

Version 0.6.12 removes Audio Description, Sports, Stories Matter, Genres,
Music Videos and Shorts from the genre menu. The remaining provider entries
keep their order, artwork and browse actions. The actual account menu now has
17 entries instead of 23. The shared presentation filter also applies to the
signed-out placeholder. The arc, full-width artwork, card fitting, scrolling,
player and sign-in behavior are unchanged. Diagnostics record the complete
input, removed and visible genre labels, counts and explicit filter completion.

Version 0.6.11 extends sharp genre artwork to both sides of the existing circle.
There is no side fade; only the top and bottom blend into a soft fill made from
the same image. Lettering stays readable and the rectangular card boundary is
removed. Left-hand poster cards keep the 0.6.10 fitting. The arc, selectors,
studio logos, scrolling and loading-text policy are unchanged. Actual native
screenshots and image-edge measurements record the checked result.

Version 0.6.10 fits complete provider genre artwork inside the existing circle,
keeping image lettering and edges visible. Left-hand cards contain the whole
poster at its original aspect ratio and use the available image width for wide
artwork. There are no new frames. The arc, selectors, studio marks, profile art,
title orbs, scrolling and loading-text behavior are unchanged. Native diagnostics
record complete circle-image bounds and the card's actual Android image matrix.

Version 0.6.9 removes transient loading text from saved sign-in, sign-in code
requests, studio/genre/title browsing and playback preparation. The player's
connecting/buffering/ready banner stays hidden. Failure, cancellation, code-entry
instructions and playback-end messages remain available. Complete diagnostics
record actual operation and player status visibility. The arc, logos, artwork,
scrolling, provider requests and media transport are unchanged.

Version 0.6.8 also centers the visible small studio logo within its existing
arc slot. ABC now aligns with the original red underline at the original size.
The faint guide, underline pixels, all slot positions and rotations, large
artwork and scrolling are unchanged. Native pixels and visible-bounds diagnostics
verify the corrected alignment. No new streaming result is claimed.

Version 0.6.7 centers the visible studio artwork inside the large circle, fixing
ABC's asymmetric transparent padding. Its pixel size is retained; no logo is
cropped. Circle bounds, every selector, the faint arc and Hulu scrolling are
unchanged. Diagnostics record source alpha bounds and rendered visible bounds.

Version 0.6.6 starts Hulu studios with five filled slots and focus at the far
left. Focus advances to the center, stays centered while the bounded window
scrolls, then moves right after the last studio reaches the far-right slot.
Reverse navigation is symmetric, with finite ends and no wrapping. The short
coral underline follows the selected logo. Window views are reused when possible,
stale/reentrant focus work is rejected and cached studio art is presented in the
same UI pass. The faint arc line is unchanged on every studio and genre screen.
Build, package and upload checks enforce its original fingerprint and geometry.
Actual provider UI, scrolling, rapid remote input, Back and arc rendering checks
record the observed scope; earlier licensed playback is identified separately.
The exact APK, complete report and observed scope are in
`evidence/package-validation.json`. No physical-TV or audible host-audio test
is claimed from the compatibility emulator.

The app installs separately from SMooth Prime with application ID
`com.scotty.disneyhulutv`. Its local signing identity is independent of Prime.
The user authorized uploading the current build to `AgreeWithScotty/Smooth-Dis`
on `main` and the existing `testing` branch. This supersedes the earlier
prototype gate. The user reported the 0.1.1 login test succeeded; its method and
session-restoration outcome were not separately specified. No release/stable
branch or public distribution promotion is authorized.

## Sign-in

Install `../../packages/android-tv/0.7.9/Disney-Hulu-Login-Private-0.7.9.apk` over the earlier build. The app
keeps its signing identity, saved session and diagnostic history.

## Watch and browse genres

1. Open the main menu and choose **Sign in**, or select a brand/category.
2. Complete Disney sign-in. The main screen uses your verified active profile.
   Click its profile picture to choose another profile in a popup. Saved sessions are reverified.
3. Choose Disney+ on the profile landing screen, then use Left/Right on the curved
   brand/category selectors and Enter to browse. Hulu opens its studio/network selector.
   Use Up/Down on the left content rail.
   Click the large title circle to open its description and playback actions.
4. Open a title and choose **Play**, or open a series, season and episode.
5. Use the remote for pause, seek, audio/subtitles and Back. Leaving stops playback.

The signed-in menus retain Disney's returned collection/title actions, including
additional available brands. The public genre layout before sign-in uses the
concept's navigation labels; selecting one requires sign-in and actual provider
availability. Returned categories can vary by profile, region and subscription.
No fictional titles, fixed progress values or invented stream URLs populate the UI.

Content cards appear only in the left rail on collection and Continue Watching
screens. Up/Down scrolls continuously. The next provider page is requested up to
80 titles ahead; posters warm up to 64 titles ahead and nearby hero art warms
on a separate download queue, keeping large images out of poster downloads.
New pages append without screen replacement or focus reset. There
are no More/Previous buttons or background loading messages. Slow-network buffer
edges retain the filled viewport until prepared cards arrive. Collections end
when the provider declares no more pages; titles are not invented or repeated.

Artwork loads without account headers and uses a bounded 64 MiB memory cache
and a private 128 MiB compressed disk cache. Title
art, descriptions, metadata and service attribution remain optional provider
fields. Long descriptions scroll automatically in their own reading area. Continue Watching shows returned progress/remaining time. Missing title
art uses a restrained placeholder; the generic menu scenes use concept photography.

Play resolves the exact selected provider action, requests its media payload and
uses its first returned source unchanged. Android's Widevine CDM handles the
configured Disney license endpoint through Media3 1.11.1 (newest stable verified
from Google's Maven metadata December 1). Account tokens are never sent to
stream CDNs. Signed URLs/tokens remain in memory, internal raw-URL logging is
disabled and the app records redacted media/license/CDM/decode diagnostics.
DRM security level is measured, never overridden; supported quality remains a
provider/device/plan decision. Provider SGAI stream data is preserved.

**Retry this title** resolves a fresh session and the same title again. Failures
show a player error and offer the complete diagnostic report. The report records
license HTTP results, CDM key acceptance and first video frame independently;
an accepted login or a successful build is not recorded as streaming success.
No protected Disney playback result is claimed without a real account/device run.

## Profiles and home-data preview

After sign-in or saved-session verification, the app loads the account's real
profiles and opens the main screen. Clicking its profile picture opens a chooser
for the other profiles. Select one and enter its four-digit PIN on the TV if required.
The app submits the selection, encrypts the server's rotated session and makes
a fresh account/profile query. It proceeds only if Disney confirms the selected
profile. Profile names, identifiers and PINs never enter reports or artifacts.
Profile administration and Disney's Junior Mode exit challenge are not
implemented; an exit-protected Junior profile cannot be switched away from here.

Select **Home**, then open a collection or title with the remote.
Collections and seasons request up to 40 items at a time. Collection pages
preload and append automatically only when Disney returns `pagination.hasMore=true`.
Season episode lists retain their Next page control; missing pagination is recorded
in the diagnostic structure. Title details show the descriptions, genres, year, maturity rating,
runtime, network and format labels actually supplied. Format labels describe
the title's catalog metadata, not negotiated playback capability.

Series pages offer the returned seasons; seasons list episodes in provider
order. An item without a supported details/browse action is labeled explicitly.
No entity/stream URL or title replacement is guessed. Playback and license
requests occur only on Play. Trailer appears only with its own provider action.
Watchlist appears only with actual provider context; its explicit Add/Remove
action requires a provider acknowledgement. Progress display reads provider state; this build does not write playhead markers.
The current display is
bounded to 100 rows per response; unusually large/unexpanded responses are
reported explicitly. It does not claim to enumerate the complete catalog.

**Back** restores the previous page, row focus and scroll position from memory,
with up to 12 prior pages retained. Switching profiles clears that history.
Every new content request refreshes/verifies the session and confirms the
selected profile. No raw personalized catalog response is saved in reports.

The diagnostic report records request stages/status/timings, profile/control
structure and catalog field/collection counts. It excludes raw personalized
responses, profile values, PINs and tokens. Cancel stops the active operation;
it does not claim to undo a profile change already accepted by Disney.

The user's successful 0.1.1 login test is recorded in
`evidence/user-test-0.1.1-20261129.json`. Profiles and home titles were reported
working in 0.2.0 (`evidence/user-test-0.2.0-20261129.json`); PIN and restoration
were not separately confirmed. The user reported all requested browsing checks
passed in 0.3.0 (`evidence/user-test-0.3.0-20261130.json`). Player/genre results
are recorded independently from the UI and pairing checks. Automated checks verify only the behaviors
stated in their receipts.

### Sign in using a phone or computer

1. Select **Sign in using another device** on the TV.
2. The app requests a real Disney TV code and verifies the encrypted pairing
   connection before displaying it. The displayed countdown uses Disney's
   actual expiry interval; the observed interval was ten minutes.
3. On your phone or computer, open `https://www.disneyplus.com/begin`, enter the
   TV code, and complete Disney's own sign-in/approval steps.
4. The TV waits for Disney's account event, exchanges it for its own session,
   refreshes it, and makes a fresh authenticated account check before showing
   success. A code or socket handshake alone never marks the account signed in.

**Cancel / use email instead** clears the code display and stops the connection.
**Get a new TV code** becomes available after an expiry or failure. The app does
not silently switch login methods. Codes and pairing keys never enter reports.

### Sign in using an email code on the TV

1. Open the app's email form.
2. Enter the MyDisney email used for the Disney+ and Hulu subscriptions.
3. Select **Send sign-in code**, then enter the code Disney emails you.
4. Select **Verify sign-in code**. Success requires a fresh server response
   containing an authenticated account and active session.

No password is requested. Email and code are kept only in memory and are not
written to diagnostic reports, Android saved form state or session preferences.
An accepted code request alone does not mark the account signed in. A fresh
anonymous device token also does not mark the account signed in.

Verified session tokens are encrypted with an app-specific Android Keystore
AES/GCM key. Backups and device transfer of app data are disabled. Reopening the
app refreshes and re-verifies the saved account. The refreshed tokens are saved
before the account check so a network interruption after rotation does not lose
the new refresh token. The UI remains unverified until that check succeeds.
**Sign out on this TV** removes the local saved session; it does not claim to
revoke sessions on other devices. **Cancel** clears the current form and pending
attempt, without revoking a previously saved account.

Resending has a one-minute local cooldown. Disney may impose additional limits.
Additional account security steps are reported explicitly. This milestone does
not automate them or substitute another login method.

## Failure report

Select **Diagnostic report**, then **Save / share**. Android's original attachment
sharing chooser receives a complete `diagnostic-report.jsonl` through a read-only
content URI with a temporary read grant. The app retains its report if export
fails; no storage permission or account information is required to view it.

Reports include app/Android environment, operation and attempt IDs, stage,
timings, status codes, redacted routes, rejected redirect destinations, JSON and
GraphQL structure, recognized server error codes/categories/source positions,
exception types/owned-code locations, cancellation and logging failures.
They exclude passwords, email addresses, verification codes, account/profile
identifiers, cookie values, access/refresh tokens and raw provider messages.

## Evidence and limits

The current signed APK was checked on the authorized Android TV emulator.
Back restores parent screens and selected items. At the main menu, the first
Back shows 'Hit Back again to exit'; a second within three seconds exits
without signing out.
Studio/network lists contain actual titles from their returned collections,
with provider pagination and duplicate removal. Genre selections retain their
real movie/series collection actions; scoped collections stay within the
selected studio or network. Every show opens to seasons, then the selected
season's episodes. Explicit Resume keeps its own playback action.
Same-title poster artwork fills missing landscape images. Exact native checks,
Search, saved progress, settings, recovery and playback evidence are in
`evidence/validation.json`. All six arc sections remain unchanged.

The public TV configuration and anonymous registration were observed on Disney's
real services. Login mutation structure was researched from the maintainer's
published Slyguy Disney+ 0.20.33 archive, verified from its repository directory.
That add-on is a research reference, not an application dependency; its Python
implementation is not bundled in the APK or source package. Our native Android
implementation uses actual device attributes and an honest app user agent.

For 0.1.1, a real signed upgrade also obtained a Disney activation code, received
HTTP 201 from the pairing service, opened the WebSocket with HTTP 101, verified
the server challenge/HMAC and authenticated acknowledgement, displayed the code
and expiry, and canceled using the TV remote. The complete report transferred
to a separate UID and excluded the actual code. This is connection-handshake
evidence; final account authorization, token exchange, account verification and
saved-session restoration still require a real account test.

Provider endpoints come from Disney's fetched configuration and are checked
against the observed HTTPS origin/routes. Requests do not follow redirects or
forward authentication to a redirected destination. The public SDK client
identifier/key in the implementation is a published client configuration value,
not an account credential. Do not claim SDK 19.0.0 is the newest Disney app;
it identifies the directly inspected TV configuration contract.

## Build

See [BUILDING.md](BUILDING.md) for portable build instructions and verified tool versions.

Public references:

- [Disney: Hulu content available through Disney+](https://help.disneyplus.com/article/disneyplus-hulu-via-disney-plus)
- [Slyguy maintainer's published Disney+ packages](https://github.com/matthuisman/slyguy.addons/tree/master/slyguy.disney.plus)
- [Inspected Disney TV configuration](https://client-sdk-configs.bamgrid.com/bam-sdk/v7.0/disney-svod-3d9324fc/android/v19.0.0/google/tv/prod.json)
- [Android Keystore](https://developer.android.com/privacy-and-security/keystore)
- [Gradle Java compatibility](https://docs.gradle.org/current/userguide/compatibility.html)
