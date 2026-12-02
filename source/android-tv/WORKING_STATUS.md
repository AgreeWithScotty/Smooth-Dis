# Catalog loading and remote Back — December 1, 2026

Version 0.6.16 keeps remote Back within the app. It restores the actual parent
screen, studio selection, title selection and scroll position. Main-screen Back
stays on the landing page. Native Back callbacks are explicitly enabled. Series
and their first returned season load together without an empty intermediate page.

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

Real Marvel, genre, Hulu/FOX/The Simpsons, direct details and Back checks are
recorded against this exact signed APK, with native top-card positions and
provider membership. Actual returned trailer and licensed feature playback verify
the preserved player path. No protected video was captured. Authentication,
raw provider requests, title/season/play/trailer/save actions, media/CDM transport,
ContentRail, ArtworkLoader and dependency pins are preserved. Exact assertions
and limitations are in evidence/validation.json. Main/testing development only.
