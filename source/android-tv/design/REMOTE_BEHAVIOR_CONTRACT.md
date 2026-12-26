# Remote and discovery acceptance contract

Reviewed December 3, 2026 before the remote-control correction. A passed tap or
hardware media-key test does not establish D-pad behavior. Verification must use
Up, Down, Left, Right, Center and Back on the installed signed app, with native
focus/player state and the real provider run recorded. No simulated provider
response is account/playback proof.

## Primary documentation

- [Android TV navigation](https://developer.android.com/training/tv/get-started/navigation):
  every visible action is reachable with the D-pad, focused actions are clear,
  scrolling lists remain operable, and Back restores the previous destination.
- [Android TV controller mapping](https://developer.android.com/training/tv/get-started/controllers):
  the basic remote is sufficient; Center/Enter and gamepad A/Select are selection,
  and gamepad B is Back. Dedicated transport buttons are optional.
- [Android TV playback controls](https://developer.android.com/training/tv/playback/controls):
  Center toggles playback; Left/Right seek without changing play/pause; holding
  them scrubs; Up/Down exposes information without pausing.
- [Android TV quality requirements](https://developer.android.com/docs/quality-guidelines/tv-app-quality):
  all functionality supports five-way D-pad input without a Menu button.
- [Disney+ navigation](https://help.disneyplus.com/article/disneyplus-navigate-app):
  actual hub collections, Movies/Series, personalized lists and provider search.
- [Disney+ player controls](https://help.disneyplus.com/article/disneyplus-player-controls):
  playback supports audio/subtitle settings, Restart and available Next Episode.

The following app-specific requirements come from the user: at the main menu,
Back displays “Hit Back again to exit”; another Back within three seconds closes
the app without signing out (updated December 4, 2026, superseding stay-on-root).
Other input, navigation, dialogs, Home and expiration reset that confirmation.
Returning from a child screen is not an exit-confirmation press.
In the 0.7.10 local build a naturally completed episode advances to the
next known playable episode. Other completions return to the launching menu.
every show uses separate Season and Episodes pages; selection stays at the top
of the left content rail; the exact visible studio/genre arc is immutable.
These are deliberate requirements, not claims that Android mandates that layout.

## Required input behavior

| Context | Expected behavior |
| --- | --- |
| Main-menu Back | First press shows the exit message and retains focus; second within three seconds removes the task. Account and saved state remain available on reopening. A held Back is one press. |
| Main menu | Up/Down traverses the right menu including Search/Settings. Left enters the profile image; Right returns to the last menu action. Header account/report actions remain reachable. |
| Studio/genre arc | Existing Left/Right bounded carousel, slot placement, underline, tangent and guide line remain byte-for-byte protected. Up/Down provides access to other actions without stealing Left/Right. Back restores the selected parent. |
| Title collection | Up/Down moves real titles beneath the fixed top selection. Right enters the selected title circle; Left returns to that same title. Collection/genre/search actions and diagnostics remain reachable without scrolling to the end of the catalog. |
| Collection format | All / TV / Movies are frameless normal-color choices with an underline. Right from the title circle reaches them; Up/Down traverses choices and Left returns to the circle. Empty lists retain an actionable route to other formats. The selected provider scope, filter and title position survive description/season/episode Back. |
| Movie description | Text automatically scrolls without taking action focus. D-pad reaches every available Play/Resume, Restart, Trailer and Watchlist action. Center on artwork opens details. |
| Show/season/episodes | Every show opens all returned seasons, even one season. Each season opens its own paginated episodes. Up/Down scrolls lists; header actions remain reachable. Center opens exactly the focused season/episode. |
| Player, transport focus or hidden controls | Center toggles once per press, including when controls were hidden. Left/Right seeks, repeated key-downs scrub, and the playing/paused state is preserved. Up/Down reveals controls without pausing and enables navigation to settings/Restart/Next. |
| Player, settings or auxiliary controls | D-pad navigates the exposed controls and settings; Center invokes the focused action. Dismissal restores actionable player focus. Dedicated media buttons keep native handling. |
| Player Back | Visible controls are dismissed without leaving the stream, including paused media. Hidden-controls Back returns to the exact saved title/episode/selection. |
| Player idle/end/Home | Controls hide after five seconds while playing. A natural end automatically starts the next verified episode when available. Otherwise the saved menu returns. Home pauses and retains the stream until the user resumes. |
| Request/dialog | Back cancels pending navigation or closes only the active dialog. Completion/cancellation/failure restores an enabled actionable focus. Stale request, artwork and layout callbacks cannot move focus to a different zone. |
| Select variants | Center, Enter, numpad Enter, gamepad A and Select activate once; held Select never repeatedly opens scenes. Back/gamepad B have identical hierarchy behavior. |

## Discovery correctness

- Open the selected provider-returned action, retaining its scope and all declared
  pagination. Do not use a short preview shelf as the complete catalog.
- Aggregate matching movie and series genre actions without crossing studio or
  network scopes. Preserve the selected page's own collections when present.
- Expand nested collection sets while retaining direct movie/show actions and
  later pages; deduplicate canonical references without merging different shows
  solely because they have the same display name.
- Only the six explicitly excluded genre labels are hidden. No provider title is
  replaced or fabricated. Missing optional artwork must never block a catalog.
- Preload ahead, retain prepared cards while fetching, and discard stale results.
  Back restores exact originating selection and position.

## Evidence and diagnostics

Record input code/action/repeat, before/after public focus, screen/zone,
handled/outcome and elapsed time; never record typed credentials or profile
names. Catalog diagnostics include source kinds, pagination, rows/actions parsed,
deduplication, expanded collections and rejected structures, plus redacted HTTP
attempt/stage/status/error information. Licensed playback requires real accepted
license, decoded frame and advancing position evidence. Physical TV output and
other account/profile restrictions require their own real-device checks.

Foreground dedicated-media routing also follows Android's
[media session guidance](https://developer.android.com/training/tv/playback/media-session).
The native platform session advertises only available transport actions, reflects
actual player position/state and public title/duration, deactivates on Home and
releases with the player. Trailers do not own a system session. Stop returns to
the saved menu without marking the title completed; Next uses the actual next
episode action. No new dependency, service or exported receiver is required.

Nickelodeon's real selected page returned HTTP 200, an explicit provider
`generic_unavailable` empty state and zero containers on December 3. Treat this
as provider availability, retain a clear empty message and actionable focus,
and verify Back to the same studio. Never substitute a different collection.
