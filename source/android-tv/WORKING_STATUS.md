# Disney circle-size update — December 1, 2026

Version 0.6.4 enlarges the Disney+ studio and genre circles from 340 to 384
design pixels. They grow upward to y=20, retaining their previous bottom y=404.
Logo/category selection, positions, focus, styling, arc and navigation are unchanged.
Hulu retains its existing circle and selector presentation.

Actual native before/after snapshots compare all visible controls and focus,
confirm the circle bounds and exercise populated genre browsing and remote Back.
Packaging additionally requires the entire prior UI source to match after
restoring the one circle geometry line and removing its diagnostic record.
Only TvUi.java and app-version metadata may differ among runtime/build files.
See evidence/validation.json for the exact signed APK and observed scope.

Provider/auth requests, artwork loader, player, session store, rail, assets and
dependency pins are unchanged. Prior licensed playback is identified separately;
no new streaming result is claimed. Uploads target main and testing only.
