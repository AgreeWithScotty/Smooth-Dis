# Startup performance — December 3, 2026

Version 0.7.2 separates the profile/avatar and usable navigation from full genre
metadata. The old serial startup fetched several large pages and repeated profile
queries before resolving the avatar. Genre metadata now loads on first entry;
its original requests/artwork are preserved. Profile-scoped AES-GCM caching keeps
subsequent opens fast, while every launch still verifies the real account/profile.
Only one profile checkpoint is reused within each provider operation. There is
no cached authentication, alternate title/source or guessed playback endpoint.

[Android's startup guidance](https://developer.android.com/topic/performance/appstartup/analysis-optimization)
recommends measuring critical work and deferring nonessential initialization.
[Android's launch metrics](https://developer.android.com/topic/performance/issues/launch-time)
distinguish initial display from full interactivity. Both app milestones and
Android's `reportFullyDrawn` result were recorded here; displaying a shell alone
was not counted as startup completion.

| Actual metric | 0.7.1 | 0.7.2 |
| --- | ---: | ---: |
| Picture readiness from app diagnostic initialization, median | 5,338 ms | 1,203 ms |
| Startup HTTP responses | 21 | 4 on cached reopen |
| Consumed response bodies, median | 4,710,046 bytes | 124,608 bytes |
| Android complete cold-launch fully drawn, three runs | Not instrumented | 1,526 / 1,384 / 1,310 ms |

Runs used the same authorized API 36 TV emulator without data, account or artwork
cache clearing. First setup, three cache hits, fresh account/profile responses,
provider catalog actions and native licensed movie playback were verified. The
external UI observer adds polling overhead; its observation time is preserved
separately and is not substituted for app/framework measurements.

The initial inline-preview reduction lost provider genre artwork and was never
uploaded. The final build retains the original genre request and loads it only
when needed. A public genre screen was reviewed against the prior artwork/arc.
All 31 genre actions and 21 Hulu studio actions/order were retained; real catalogs,
series seasons, descriptions, scrolling, search, encrypted playback, remote and
profile-popup cancellation passed. A bounded 200 ms initial poster wait replaces
two potential 45-second waits; preloading continues in the background.

The source archive includes `evidence/releases/0.7.2/account-check/startup-verification.json`,
original exported reports/receipts, baseline/current timings and targeted remote
observations. Six runtime files changed; strict comparisons retain the arc,
player, DRM, credential store, remote/rail/artwork implementations and selected
catalog/season/episode/trailer routing. No library version was changed.

Physical TV timing, fresh login, another protected profile, the fifteen-minute
expiry path, live playback, injected network failure and cross-device progress
synchronization were not verified. The cache is presentation only and is removed
on sign-out. Report headers preserve environment after bounded log rotation;
no passwords, tokens, cookie values or private account/profile identifiers are
included in the exported evidence.
