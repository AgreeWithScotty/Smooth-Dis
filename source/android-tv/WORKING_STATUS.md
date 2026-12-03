# Player controls, Back and completion — December 2, 2026

Version 0.6.18 hides foreground controls after five seconds without input while
playing. Back dismisses visible controls without leaving playing or paused media.
Back with controls hidden restores the saved launching menu and selection. Real
media completion returns there once, automatically, without an ended banner.
Background trailer completion keeps its separate artwork-restoration behavior.

Version 0.6.18 keeps remote Back within the app. It restores the actual parent
screen, studio selection, title selection and scroll position. Main-screen Back
stays on the landing page. Every TV show opens a populated Season page, including
single-season shows. Selecting a season opens its Episodes page, then selecting
an episode plays that episode. Back restores the selected episode, season and
show. Explicit Continue Watching Resume retains its playback action; opening the
show artwork uses the same canonical hierarchy. Selected-season pagination follows
only the returned references for that season and retains all returned episodes.

Studio/network hub cards are expanded into actual titles using only the selected
provider hub's collection actions. Forty-item collection pages are queued with
immutable cursors, loaded ahead and deduplicated by returned content reference.
Internal hero containers do not become movie cards. The hub preview size remains
bounded; the full catalog comes from collection pagination. Genre menus combine
matching movie/series category actions and the provider's actual Genres choices.
Scoped studio/network collections retain their original source and Back history.

A missing landscape image immediately uses that title's own poster/thumbnail,
never another selected movie's image. Existing geometry, frames policy, title
logos, all six protected arc sections and the complete arc lock are unchanged.

Real licensed playback, native control visibility, playing/paused Back dismissal
and actual media-end return are recorded against this exact signed APK. The
selected episode and its menu focus are restored. No fake end event is used.
General provider and Android TV research is in design/TV_NAVIGATION.md. Search is
not implemented or claimed. No protected video was captured. Authentication,
raw provider requests, title/season/play/trailer/save actions, media/CDM transport,
ContentRail, ArtworkLoader and dependency pins are preserved. Exact assertions
and limitations are in evidence/validation.json. Main/testing development only.
