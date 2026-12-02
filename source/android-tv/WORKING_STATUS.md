# Top-anchored content-card focus — December 1, 2026

Version 0.6.13 keeps the selected content card at the rail top. Up/Down scroll
the list beneath that position. Subsequent prepared cards remain visible, and
the last real item and restored selections use the same top position. Rapid
input retains its logical target while layout finishes. Focus is accepted only
for the correct bound card. Card images, click targets and preloading are intact.

All eleven real-account assertions passed. Twelve screenshots kept focus at
130 screen pixels, including first moves, the final 15-row collection item,
index 97 after rapid input, reverse to 77 and details/Back. All 105 native anchors
had top=0 and matching bound indexes. Four actual page appends loaded 40 through
200 rows, with filled visible posters, retained focus and no observed buffer edge.
The initial timing candidate was not published.

Only ContentRail and the app version changed. MainActivity, the genre exclusions,
TvUi, artwork, all six protected arc sections, the whole lock, provider/auth,
player/DRM, assets and dependencies are unchanged. Prior real 0.6.9 playback is
retained separately; no new stream test was performed. Main/testing development
upload only. See evidence/validation.json for the exact signed APK and scope.
