# Combined Disney+ / Hulu Android TV app

- December 19 persistent-performance correction supersedes the old two-minute
  catalog expiry: recent rails are fresh for two minutes and retained for ten,
  encrypted on disk after fresh profile/context verification. Preserve complete
  parameters/cursors/formats; exclude tokens, media URLs and opaque Watchlist
  context. Encode/compress/encrypt/write off the delivery/UI path with bounded
  queues/files. Fence scope changes and invalidate Watchlist/CW on edits/saves.
  Provider/artwork DNS chooses IPv4 when A exists, IPv6 when no A exists. Keep
  one TLS-timeout retry only before headers start, with cancellation respected.
  Five parallel catalog readers use verified short-lived snapshots; authentication
  rotation stays serialized. Preserve all UI/arc/player/parser/remote code.
  Test real disk reuse and naturally aged stale refresh, retain original reports
  and all timing samples, and do not claim an unavailable IPv6 outage was reproduced.

- December 18 performance correction: verify real before/after loading speeds,
  then rerun the full native/provider journeys before main/testing delivery.
  Keep the arc and native player unchanged. Provider JSON/artwork share a
  process-wide pool with gzip and redacted DNS/TLS/reuse/byte timings; never
  evict that shared pool or cancel unrelated calls when a page closes.
  Preserve safe token rotation while abandoning obsolete idempotent reads.
  Catalog caching is bounded and scoped to a freshly verified profile and its
  restrictions/context, expires after two minutes, and never grants auth.
  Catalog reads may reuse a verified profile for 30 seconds; playback/profile
  selection keep independent checks. Invalidate on profile/context/sign-out and
  Watchlist mutations. Preserve exact provider references, parameters and filters.
  Show matching inline/first-batch titles without filling a 40-title waterfall;
  hydrate optional watch state after display. Search must not wait for posters.
  Keep disk bitmap decoding off the UI thread and prioritize visible art over
  distant preload. Preserve logo alpha and the selected title's own artwork.
  Deliver fresh bitmaps before asynchronous disk persistence; bound that writer's
  task/byte queue and amortize off-UI cache indexing/trimming. Cache-only native
  tests must retain sign-in, profile and saved watch state.
  Long seasons append pages ahead of selection; do not fetch every page first.
  Record every native timing sample and original report; retain cache/polling
  limits. Do not call cold startup faster when the measured median is higher,
  or count GitHub's wrapper-missing workflow skip as a successful compilation.

- December 16 whole-app correction: verify streaming journeys together, using
  actual D-pad input and licensed playback. Back cancels pending catalog/profile
  reads or playback preparation before the root exit confirmation. Abandon stale
  navigation only at safe boundaries; finish in-flight token rotation, then stop
  before another catalog source. Never let abandoned prefetch delay a new screen
  with its retry timer. Apply local progress to appended pages. A foreground plan
  completing after Home must remain paused until the user resumes. Preserve the
  exact arc and all prior user navigation, filtering and artwork requirements.
  Keep the account executor scoped to the process across Activity recreation;
  do not shut it down with a closing Activity and race a new session restore
  against its in-flight token rotation.
  Canceling a request restores its invoking control even if Android moved focus
  while controls were disabled. Reopening an abandoned menu must start a fresh
  request; never reuse the abandoned preparation or redirect focus to diagnostics.
  Known provider movie/show/episode references open their own entity page, not
  an aggregate of recommended collections. Preserve returned unavailable-title
  details, actual type, artwork and Watchlist/trailer actions. Distinct IDs with
  similar names remain separate; current search has an unavailable series named
  `Toy Story That Time Forgot` and a separate playable `Toy Story: That Time Forgot`
  movie special. Test the intended returned entity instead of matching a name fragment.

- December 11 progress presentation: match Smooth Prime's `6:00 played · 24:00
  left` clocks on cards, title circles, movie descriptions, Continue Watching and
  each episode's own row. Prefer exact per-profile saved playback timelines;
  percentage-derived estimates must show `~`. Explicit completed/zero state may
  show Watched/Unwatched, but duration alone means unknown and stays blank.
  Preserve the existing completion policy, provider-only shorts classification,
  remote behavior, native player, artwork and complete immutable studio/genre arc.

- Latest December 4 correction overrides every runtime-based exclusion: NEVER
  infer shorts or trailers from duration, a time threshold, or a title's name.
  Hide only Disney-returned short/trailer classifications and explicitly labeled
  short/trailer collections. Preserve unmarked movies, TV episodes and specials
  regardless of length. Do not assume teasers/promos are trailers without that
  provider classification. Keep description background trailers enabled.

- December 4 browsing correction: hide Disney-identified short/trailer
  entries and short/trailer collections from browse/search results. Keep the
  selected title's description background trailer, explicitly retained by the
  user. Each network/genre title collection offers All / TV / Movies as applicable.
  Filter using returned title metadata, never guessed provider URLs or unrelated
  global collections. Keep the filter through every cursor/append and Back from
  descriptions/seasons/episodes. Scan onward before presenting a filtered empty
  batch; keep actionable format controls when a type has no results. Runtime must
  never exclude a film, TV episode or special.
  Preserve all source parameters, the visible arc, art, startup and native player.

- December 4 root Back correction supersedes every older stay-in-app instruction:
  Back on the main landing menu shows "Hit Back again to exit". Another Back
  within three seconds closes/removes the activity task without signing out.
  Other input, navigation, a popup, Home/background or expiration cancels the
  confirmation. Returning from a child screen must not arm it. Preserve player
  Back behavior and all arc geometry. Verify a real shown prompt and task exit.

- Startup performance correction: fetch the active profile/avatar before large
  catalogs. Cache only presentation/navigation data with AES-GCM and the freshly
  verified profile, avatar, language, region, maturity and restriction scope.
  Never treat cached menus as authentication. Startup loads only brands/global
  navigation; fetch full genre metadata on first Genres entry, preserving original
  artwork and all movie/series actions. Keep the provider page query unchanged;
  reducing inline previews dropped genre artwork in an unshipped prototype.
  Warm/cache work must not disable the entire landing menu or steal focus.
  Bound the initial poster head start to 200 ms; continue preloading in background.
  Record actual avatar/menu readiness, Android fully-drawn timing, cache hit/miss,
  response bytes/requests and rendering outcomes. Retain environment in report
  headers after rotation. Preserve credential storage, selected media and the arc.

- Latest December 3 presentation correction: selecting a studio logo or genre
  label keeps its normal colors. Use the existing underline alone for focus;
  never tint the selected mark/text red. Preserve the exact arc, slot positions,
  tangent, underline placement and carousel behavior. Keep the arc lock intact.

- Foreground playback owns a native system media session for dedicated keys.
  Update actual state/position, expose public title/duration only, deactivate on
  Home and release with the player. No session for background trailers. Stop
  restores the saved menu without marking completion; Next uses the returned
  next episode. Keep native DRM and transport unchanged. Provider-declared empty
  collections retain an availability message, actionable focus and exact Back.

- Hulu collection protocol: returned set IDs can be compound 73-character IDs
  with a pipe, and their `params` carry entity/network, layout, page resolution,
  set resolution and style context. Preserve the complete actual scalar parameter
  map in the reference, request and every next page. Include it in reference
  identity/deduplication. Never split IDs or infer another set/source. Keep IDs
  encoded within the declared fixed-host route and log only parameter names,
  lengths/types and fingerprints. Dropping this context returned dead category
  cards or failed requests. A&E's real titles loaded after forwarding the context.

- December 3 remote correction: read design/REMOTE_BEHAVIOR_CONTRACT.md before
  changing controls or discovery. Research primary Android TV/provider behavior
  before testing it. Tap-driven navigation and dedicated media-key checks are
  not proof of a usable minimal TV remote. Center toggles foreground playback;
  Left/Right seek and held directions scrub without changing play/pause;
  Up/Down reveals controls and enables native action/settings navigation.
  Preserve the exact arc Left/Right handler and geometry. Explicit region focus
  keeps all actions reachable; deferred rail layout/art callbacks must not steal
  focus after leaving the rail. Capture a profile popup's return target before
  disabling its invoking avatar. Distinguish provider collection tiles from
  titles using returned metastrings/actions, expand nested returned collections,
  retain direct movie/show actions and root pagination, and preserve a newly
  opened catalog's own scoped collections. Never infer a film from artwork alone.
  Use explicit UTF-8 for source reads and writes on Windows; the locale is CP1252.

- Whole-app audit December 3: preserve real provider search, stale-query guards,
  per-profile local progress/history and portable audio/subtitle/quality settings.
  Home pauses and retains foreground playback. Restore focus on canceled requests
  and dismissed dialogs. Refresh Watchlist after mutations. Continue Watching
  combines returned collections with only actual catalog actions played on this
  TV, excluding trailers/live and completed items. Never claim cross-device sync:
  the declared telemetry route returns 404 in this real account run; keep bounded
  backoff and explicit diagnostics rather than guessing another endpoint.

- This is a separate native Android TV project. Do not modify SMooth Prime or Kodi.
- Foreground playback controls hide after five seconds without input while
  playing. Back dismisses visible controls and retains playback, including when
  paused; Back with controls hidden returns to the saved launching menu and
  selection. A real STATE_ENDED returns there automatically, once, without an
  ended banner or another Back press. Background-trailer completion only restores
  description artwork. Preserve DRM, returned media actions and the arc. Verify
  native visibility, retained licensed playback and real media completion.
- Remote Back restores actual parent screens and selection/scroll positions. At
  the landing page use the December 4 double-Back exit confirmation above.
  Keep the native Back callback enabled. Latest user correction: every TV show
  opens a populated Season page, including shows with one available season.
  Selecting a season opens its Episodes page; selecting an episode plays it.
  Never automatically select the first season. Back restores the exact episode,
  season and title selections at their respective parent screens. Continue
  Watching keeps its explicit Resume action; opening show details uses this same
  hierarchy. Read design/TV_NAVIGATION.md before changing discovery/navigation.
- Studio/network and genre content comes from the selected provider collection
  actions and their paginated sets, with deduplication and preloading. Internal
  hero/container entries are not movie cards. Local feed cursors hold only actual
  returned references and never become provider URLs. Keep hub previews bounded;
  increasing inline item limits can exceed the provider-response size boundary.
  Genre categories retain matching movie and series actions. Scoped collections
  stay within their studio/network and keep Back history. Record source membership.
- A missing landscape image uses that same title's poster/thumbnail immediately.
  Never retain another title's image while metadata changes. Keep studio/logo
  fitting, geometry and the complete arc lock unchanged.
- Description pages automatically play only the selected title's returned trailer
  behind the UI. Retain circular art until both first frame and active playback;
  never let previews take focus. Preserve readable text/controls above the video.
  No trailer keeps the artwork. End/failure restores it. Release previews on page
  navigation, foreground movie playback and app background/destroy. Discard stale
  media plans after serialized refreshes finish; never discard a rotated session.
  Keep native secure playback, no loading text, and full redacted diagnostics.
- HARD RULE: preserve the arc. Never change its path, logo/text spacing, tangent
  rotation, selection placement, guide visibility or reference assets as a side
  effect of other work. Circle-size and artwork changes do not authorize arc edits.
  The existing visible line must NEVER be removed, reshaped or relocated. Every
  studio logo and genre label follows that exact line with a consistent gap and
  tangent rotation. Never use a separate ellipse, fixed angles or pre-rotated
  screenshot fragments. Preserve selection order, focus behavior and actions. Read design/ARC_LAYOUT_LOCK.json
  and run tools/verify_arc_lock.py before building or packaging. Never regenerate
  the lock to make a failure pass. Updating it requires an explicit user request
  to change that arc and visual verification against the supplied references.
  Unchanged control bounds alone do not prove the rendered arc is correct.
- Hulu on the main menu opens the provider-returned Studios and Networks collection
  directly as a circular studio menu. Use transparent provider studio logos when
  available, names otherwise. Its logos must follow the exact visible guide path
  and tangent, using the same measured placement as genres. Preserve actual returned
  studio browse actions, ordering, pagination and Back focus restoration.
- Latest studio presentation correction: show the whole center artwork/wordmark;
  prefer the transparent studio logo and fit every visible pixel inside the circle.
  Enlarge the Hulu studio circle upward to 384 design pixels at y=20, preserving
  its previous bottom at y=404 and the existing arc position. The newer Hulu
  scrolling request below supersedes the old always-centered focus behavior.
  Remove the on-screen studio counter. Preserve returned actions and remote Back.
- Prior circle-only request (later arc-alignment correction takes precedence): enlarge only their center circles upward
  to 384 design pixels at y=20, retaining the bottom at y=404. Do not alter any
  logo/category selection positions, focus, styling, arc or navigation. Keep the
  existing Hulu presentation. Verify the selector stays identical before/after.
- Latest Hulu scrolling request (user corrected the start to FAR LEFT): fill all
  five visible slots initially. Focus moves left-to-center without scrolling,
  remains centered while the bounded window scrolls, then moves center-to-right
  after the last studio reaches the far-right slot. Reverse symmetrically; never
  wrap or fabricate studios. The short coral focus underline moves with the
  selected logo. The faint arc line itself NEVER moves or changes. Keep windows
  filled, avoid stale/reentrant focus callbacks and artwork flicker, retain Back.
- Center-circle studio art must center its visible nonzero-alpha bounds, retaining
  the existing pixel scale and every source pixel. Provider transparent padding
  must not offset a mark such as ABC. This never authorizes selector or arc edits.
- Latest explicit correction: center visible alpha bounds of the small studio
  mark inside its existing arc slot over the unchanged red underline. Keep its
  bitmap scale and every source pixel. The single studio-mark fitting lock update
  covers that drawing correction; the line, slot geometry and scrolling stay fixed.
- Content-rail selection stays at the top. Up/Down scroll the content beneath
  that fixed position; focus must not walk to the bottom first. Preserve three
  visible prepared cards where available, provider pagination and preloading.
  Pin the final real item and restored selections to the same top position.
  Do not accept an anchor until its actual bound adapter index is correct.
- Hide these exact genre-menu labels, ignoring case and repeated whitespace:
  Audio Description, Sports, Stories Matter, Genres, Music Videos and Shorts.
  Filter only category/genre menu rows, including signed-out placeholders and
  restored menus. Keep all remaining provider order, artwork and browse actions.
  Preserve the Genres navigation button and playback audio/subtitle controls.
- Latest circle-art correction supersedes the inscribed rectangular image:
  extend sharp genre artwork to the circle's left/right edges with no side fade;
  blend only the top and bottom into a soft fill from the same provider image.
  Keep lettering readable and show no inner square/card edge. Review actual
  screenshots as well as native geometry. Left-hand posters retain FIT_CENTER.
  Keep fitting outside the protected arc renderer and preserve every arc lock.
- No loading/progress text anywhere in the product UI, including saved session,
  sign-in requests, browsing and playback connecting/buffering/ready. Keep the
  current screen while work runs; preserve actionable errors, sign-in instructions,
  cancellation/completion feedback and complete diagnostics. Never alter the arc.
- Long title descriptions must scroll automatically; do not require a Read more
  button. Keep title, metadata and playback controls visible while text scrolls.
- Genre labels must follow the exact faint guide path beneath the center art,
  with measured spacing, a consistent gap and rotation matching its tangent.
- Latest December 1 correction overrides earlier outlined controls: no frames on
  any app controls, cards or circles, including focus states. Remove on-screen
  Back/Main menu buttons; use the remote. The main screen directly offers Sign in
  or Sign out according to session state; remove the intermediate account screen.
  Clicking the profile image opens a chooser popup of other account profiles.
  Enlarge browsing circles to 500 design pixels, profile artwork to 430, details
  artwork to 420, retaining title/logo and metadata at the bottom inside the circle.
- Use the supplied Smooth Disney+ wordmark instead of Smooth Dis text branding.
  Preserve the application ID and signing key for compatible upgrades.
- Latest December 1 UI changes: post-login first screen uses the supplied main-menu
  reference with the active profile avatar, no content cards, and a right-hand
  For You/Disney+/Hulu/ESPN/Watchlist/Continue Watching menu. Disney+ opens the prior
  curved brand home. Collection/Continue Watching cards use one frameless left
  rail with automatic provider pagination and preloaded artwork. The larger
  circle opens title details directly; remove its arrow button. Show title logo
  (transparent provider image when available, text fallback otherwise) and
  rating/year/runtime inside the circle at its bottom.
- Current explicit request December 1: implement the supplied six UI concepts,
  add Sign in to the main menu, finish Disney genres and all functional screens,
  and verify actual movie playback. Keep working beyond a browsing-only milestone.
  Version 0.5.0 contains the UI implementation; preserve accurate verification
  limits until an authorized account produces actual DRM/frame/playing evidence.
- User confirmed one app for both services, starting with Disney+ as the shared
  provider. Disney's current documentation says most Hulu on-demand content is
  available through Disney+, with exceptions including Hulu Live TV and add-ons.
- The user supplied four UI concept images November 30. The visual direction is
  recorded in `design/UI_DIRECTION.md`, with original references in
  `design/references/`. Use the circular artwork, warm black/ivory/coral palette
  and serif hierarchy when implementing the visual UI. Preserve working app
  functions and treat pictured catalog/subscription values as illustrative.
- User designated `AgreeWithScotty/Smooth-Dis`, verified accessible November 29,
  2026. The latest instruction authorizes uploading the current login build now
  to `main` and the existing `testing` branch. The user explicitly clarified that
  "test" means `testing`; do not create a separate `test` branch. This supersedes
  the earlier working-prototype gate without claiming account login is verified.
- Latest instruction November 30: all requested browsing checks passed; implement
  actual stream playback and populated genre browsing now. Do not stop at another
  browsing-only milestone or request reconfirmation of already passed checks.
- Preserve login, profiles and browsing. Use the selected provider playback action,
  real authenticated media response, Android Widevine and current Media3. Never
  guess stream URLs, extract keys, weaken DRM or substitute a different title/source.
- The user reported the 0.1.1 test succeeded on November 29 and asked to proceed.
  Record this as user-reported login success, without inventing a captured account
  response or claiming restoration/playback testing. Profiles and browsing were
  implemented in later milestones; the new UI request supersedes the plain UI.
- This project has authorization for main/testing development uploads. Never push to
  release/public/stable branches, create public distribution releases, dispatch
  publication workflows, or update ScottyWins under this authorization.
- The user also reported 0.2.0 profiles and home titles working, and authorized
  the next steps. Record this as user-reported success; PIN, Junior exit and
  playback were not separately confirmed. Next: selectable collections/title
  details, provider-declared pagination, seasons/episodes and Back navigation.
- Never upload signing keys, account data, verification codes or tokens.
- Preserve the local private-signing directory for compatible future updates.
- Read README.md, WORKING_STATUS.md and evidence/validation.json before
  resuming. Follow root privacy, diagnostics and current-version requirements.
- Real anonymous device registration is NOT proof of account login or playback.
  Account verification requires Disney's authenticated account response.
- TV activation-code generation and the encrypted pairing handshake were observed
  on Disney's real service; this also is NOT account-login proof. Do not copy the
  user's Brave session into Android. Final account authorization must occur in
  Disney's own activation flow. Keep activation codes out of logs and artifacts.
- Never ask for passwords or email verification codes in chat. Enter them only
  in the TV app/provider interface when the user tests the app.
