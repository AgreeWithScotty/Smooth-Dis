# TV browsing and navigation contract

Reviewed December 1, 2026 against primary provider and Android TV documentation.
The user's requested screen hierarchy and visual design take precedence over
provider-specific layouts. This document records behavior; it is not proof that
an unimplemented feature works.

| Entry or action | Destination | Remote Back |
| --- | --- | --- |
| Studio/network or genre | Its returned, paginated title collections | The selected originating studio/category |
| Collection All / TV / Movies | The same provider scope, filtered through every page; shorts/trailer entries hidden | No extra filter screen in history; title Back restores the chosen filter and position |
| Movie artwork or title | Movie description with Play, returned trailer and Watchlist when available | Same title and list position |
| TV show artwork or title, from any collection | Show description and all returned seasons; even a one-season show keeps this page | Same title and list position |
| Season | Only that season's returned episodes, following actual pagination | Season chooser with the selected season focused |
| Episode | Selected episode's authorized playback action | Same episode and scroll position |
| Player with controls visible | Back hides controls and retains playing/paused media | Another Back with controls hidden restores the launching menu |
| Foreground playback reaches its real end | Automatically restores the launching menu and selection | No extra Back required |
| Continue Watching Resume | The selected returned resume playback action | Same Continue Watching title |
| Continue Watching artwork/details | Canonical movie description or show/season hierarchy | Same Continue Watching title |
| Watchlist item | The same canonical movie or show route | Same saved title |

All visible controls must be reachable with the remote D-pad, with a clear coral
focus indicator and no frames. Season and episode lists scroll using Up/Down.
Back retraces the actual hierarchy and restores selection. Updated December 4,
2026: at the main menu the first Back displays “Hit Back again to exit”; a second
Back within three seconds closes the activity and removes its task without
signing out. Other input, navigation, dialogs, Home or expiration reset the
confirmation. Returning from a child is not an exit-confirmation press. No virtual
Back button, loading text or new intermediate account screen is introduced.
Preserve the immutable studio/genre arc and title art/trailer behavior.

Playback correction December 2, 2026: foreground transport controls have a finite
five-second inactivity timeout while playing. Pause keeps them available until
dismissed. Back hides visible controls without exiting media; with controls hidden,
Back returns to the saved launching screen and selected item. Actual completion
returns to that same screen automatically, once. Background trailer completion
retains its separate artwork-restoration behavior. Media3's documented native
controller timeout and visibility API are used; no simulated end event is proof.
[Media3 PlayerView controls](https://developer.android.com/reference/androidx/media3/ui/PlayerView).

Provider order and availability govern seasons/episodes. Never manufacture
missing seasons, sort by guessed chronology, or fetch an unreturned identifier.
Explicit selection, not provider order, chooses the season to open. A returned
empty list gets a useful availability message and diagnostics.

Search and discovery are distinct: provider-backed search returns the actual
ranked movie/show/actor results as the query changes, discarding superseded
responses. Clearing the query restores its prompt. Search details use canonical
movie or show/season routing; Back retains the query, title and scroll position.
Provider-declared search-set pagination is followed when present; a provider
empty/error response receives an actionable empty/retry state. Do not filter or
invent matches based on local title-name assumptions.

Playback positions and a bounded catalog history are saved per hashed profile on
this TV. Continue Watching combines them with the provider-returned collection.
Its explicit Resume action plays the saved episode; artwork opens canonical
show details. Trailers and live streams never enter this history. A real
completion removes the local item and returns to its launching menu. Home pauses
and retains the foreground player; return requires explicit user resume. Portable
language/text-Off and quality preferences apply to new players.

The configured cloud progress endpoint currently returns HTTP 404. This is a
recorded provider limitation, with backoff; it is not reported as a successful
sync. Do not guess alternate URLs or copy account/browser credentials.

Primary sources:

- [Disney+ navigation](https://help.disneyplus.com/article/disneyplus-navigate-app):
  hubs, personalized discovery, title/actor search, Movies/Series and Watchlist.
- [Hulu navigation](https://help.hulu.com/article/hulu-watching-hulu-on-site):
  Home, TV/Movies/Hubs, title search and separate saved content.
- [Hulu My Stuff](https://help.hulu.com/article/hulu-my-stuff): show details,
  episode-level saved items, and distinct Hulu versus Disney+ saved histories.
- [Netflix season selection](https://help.netflix.com/en/node/125348): explicit
  season selection, including when provider ordering starts with a later season.
- [Disney+ episode order](https://help.disneyplus.com/en-GB/article/disneyplus-en-pl-episode-order):
  returned order may follow broadcast order rather than episode numbering.
- [Android TV navigation](https://developer.android.com/training/tv/get-started/navigation):
  predictable hierarchy, previous-destination Back, clear focus, no virtual Back
  button, and actual D-pad testing of every control.

These sources support the general behavior. The separate Season and Episodes
pages, including the one-season case, are the user's explicit requirement.
