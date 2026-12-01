# Centered studio artwork — December 1, 2026

Version 0.6.7 fixes ABC's center artwork being offset by transparent padding.
Its visible source bounds are centered in the same circle at the same pixel
scale, preserving the complete mark. Actual native pixels moved from 137.5 pixels
left of center to 0.5 pixels left; the visible size stayed 351 by 350 pixels.
Diagnostics record source alpha bounds and visible rendered bounds.

Only center-circle drawing changed. TvUi.java, the entire arc lock, the smaller
studio marks, circle bounds, navigation and Hulu's five-slot scrolling are
unchanged. All six protected sections and both references pass without updating
any expected hash. Entire selector regions on Hulu, Disney studios and genres
are pixel-identical to the previous signed build. Actual rapid bounded focus
and filled-slot checks also passed on the authorized account.

See evidence/validation.json for the exact tested APK and scope. Provider/auth,
player, session, rail, assets and dependency pins are unchanged. Prior licensed
playback is recorded separately; no new playback test is claimed.
Only main/testing development uploads are authorized.
