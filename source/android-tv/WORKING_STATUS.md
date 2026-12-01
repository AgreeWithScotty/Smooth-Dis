# Arc alignment and permanent lock — December 1, 2026

Version 0.6.5 retains the existing visible arc line unchanged on every screen.
Disney studio logos now follow that same measured path and tangent, with a
consistent gap, instead of an independent ellipse and rotated screenshot crops.
Actual provider logos are used with name fallback. Selection order and actions
are preserved, as are the enlarged circle bounds and existing Hulu behavior.

The arc is a hard project rule. tools/verify_arc_lock.py checks protected source
sections and reference artwork against design/ARC_LAYOUT_LOCK.json. Removing,
reshaping or relocating the line, or drifting item spacing/rotation, fails the
check. The lock has no update mode and must not be refreshed to bypass a failure.
Run it before every build. Packaging and upload preparation also enforce it.

Actual signed-in checks cover rendered line pixels on all three screen types,
native item positions/tangents, studio order, catalogs and remote Back. Exact APK
and scope: evidence/validation.json. Provider transport, native player, session
store and rail are unchanged; earlier playback evidence is identified separately.
No new streaming result is claimed. Only main/testing development uploads apply.
