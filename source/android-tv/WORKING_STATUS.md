# No loading text — December 1, 2026

Version 0.6.9 removes transient loading labels from saved-session restore,
sign-in requests, studio/genre/title browsing and playback preparation. The
player's connecting/buffering/ready banner stays hidden. Errors, cancellation,
completion and required sign-in instructions remain visible and accessible.
Actual operation and player events record status/banner visibility.

Native saved-session, Hulu studio, Disney genre and movie navigation checks
found no loading text. Actual buffering/ready states kept text and banner hidden;
Widevine keys, first video frame, advancing rendered playback and Back passed on
the exact signed APK. Email/code sign-in screens were inspected in source only;
the existing authorized account was preserved. See evidence/validation.json.

Arc, logo and artwork source and the entire arc lock are unchanged. Provider
requests, DRM, player transport, lifecycle and error paths are unchanged; source
verification permits only status presentation and diagnostic changes. Dependency
pins are unchanged. Main/testing development upload only.
