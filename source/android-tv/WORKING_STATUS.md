# Studio presentation update — December 1, 2026

Version 0.6.3 enlarges the Hulu studio circle upward to 384 design pixels,
keeping its bottom at y=404 and its arc unchanged. Complete transparent studio
wordmarks fit inside the circle; full artwork is the fallback. The selected
studio logo stays at the guide midpoint with a centered underline. The counter
is removed. Neighboring logos still follow the visible guide and its tangent.

Actual signed-in UI checks cover every returned studio, native artwork bounds,
circle geometry, centered selection, absent counter and catalog/Back restoration.
See evidence/validation.json for the exact tested APK and observed scope.
Provider/authentication requests, player, session store, rail, assets and dependency
pins are unchanged from 0.6.2. The earlier licensed-playback proof is identified
separately; no new streaming result is claimed. Development uploads target main
and testing only, with no release promotion.
