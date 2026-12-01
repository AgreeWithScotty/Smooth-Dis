# Hulu carousel and stable focus — December 1, 2026

Version 0.6.6 starts Hulu with five filled slots and focus at the far left.
Focus moves to center, remains there while the bounded window scrolls, then moves
right after the last studio occupies the far-right slot. Reverse navigation is
symmetric and finite. The short coral underline follows the selected logo.

Physical controls remain attached while their studio contents change, preventing
rapid scrolling from handing focus to the header. Cached studio marks are shown
in the same UI pass and logos preload ahead. The actual arc line, its path and
painting, Disney/genre placement, circle bounds and reference assets are unchanged.
The arc lock permits only the user's explicitly requested Hulu navigation update.

Actual provider checks cover all returned studios, start/center/end phases,
reverse and rapid remote input, visible underline pixels, catalogs/Back, and the
same arc on Disney studios, genres and Hulu. See evidence/validation.json for the
exact tested APK and scope. Provider/authentication, player, session store, rail,
assets and dependency pins are unchanged. No new playback test is claimed.
Only main/testing development uploads are authorized.
