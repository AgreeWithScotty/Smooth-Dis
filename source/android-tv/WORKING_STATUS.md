# Current development state — December 1, 2026

Version 0.6.0 removes app frames and on-screen Back controls. Sign in/Sign out
and a profile-image chooser popup operate directly from the main screen; the
intermediate account screen is removed. It uses the user's Smooth Disney+ wordmark and profile-avatar landing
screen. Disney+ opens the existing brand screen; other destinations retain their
provider navigation actions. The nearly full-height 500-pixel title circle opens details directly and
shows a transparent provider title logo (text fallback) and metadata inside it.
It moves collection and Continue Watching cards into one left-hand
rail, preloads provider pages and artwork, and appends prepared titles without
rebuilding the screen or resetting focus. Gallery pagination buttons are removed.
Finite collections end when the provider declares no more pages. Filled content
is retained at a slow-network buffer edge. It preserves the supplied circular UI: main-menu Sign in,
curved brand/category selectors, collection browsing, title details, Continue
Watching, season tabs and episodes, and matching sign-in/profile/player styling.
Disney's returned browse/playback actions and artwork drive authenticated screens.
Generic menu photography comes from the user concepts; missing title art remains
a neutral placeholder. Optional trailers, Watchlist context and progress remain
conditional on real provider data.

The user reported earlier login, profile, home-title and browsing checks passed.
See `evidence/validation.json` for the exact installed APK, build/lint and actual
menu/genre/pairing/report checks. Pairing is separate from account authorization.
Real authorized-account playback was checked separately: Android CDM license
acceptance, first video frame and advancing rendered playback were observed.
The validation receipt records the exact checked build and native UI operations.
Anonymous pairing and compilation remain separate evidence.

Development uploads target main and testing. Preserve existing Pages/workflows,
old APKs, the release branch and license. No public distribution promotion.
Signing material, account/profile values, tokens and raw personalized responses
are excluded from this source.
