# Background description trailers — December 1, 2026

Version 0.6.14 plays the selected title's provider-returned trailer behind its
description. The circular artwork stays visible until both a decoded first frame
and active playback are confirmed. The trailer has no controller and never takes
remote focus. Description text and controls stay above a shaded background video.
Sound starts with the first playing frame. A title without a trailer keeps its art.

Leaving the page, entering full playback or backgrounding the app releases the
preview. Stale plans cannot start on another screen. Serialized account refreshes
finish normally, preserving rotated sessions. End/failure restores the art without
loading text. Series/season descriptions use only their actual returned trailer.

Real account runs verify licensed trailer frames and advancing playback, native
underlay bounds and layer order, circle/focus transition, remote Back, background/
return and switching to a licensed feature movie. No protected video was captured.
See evidence/validation.json for exact assertions, report hashes and test limits.
The provider/auth/catalog, selected source, HTTPS transport, Widevine setup,
ContentRail, genre filter, artwork, assets and dependency graph are preserved.
All six protected arc sections and the complete arc lock are unchanged.
Main/testing development upload only.
