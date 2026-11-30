# Current development state — November 30, 2026

Version 0.4.0 adds actual Media3/Widevine playback and a Genres menu populated
from provider title metadata. The user reported login, profiles, home titles
and all requested 0.3.0 browsing checks passed. The final visual UI remains the user's design.

The signed current APK passed an in-place upgrade on the isolated Android TV
compatibility emulator. Actual Disney TV-code generation, HTTP201 pairing,
HTTP101 WebSocket, authenticated pairing handshake, D-pad entry/Cancel, report
history preservation and complete separate-UID diagnostic export passed.
Build and lint passed with zero errors; the warning counts, signature and
non-debuggable status were verified. See `evidence/validation.json` for the
exact APK hash and complete check summary.

Player actions use the exact provider media response and configured license URL;
stream CDNs receive no account token, and signed URLs/tokens are not logged.
Real DRM key acceptance and first-frame events are logged on the actual device.
The build/pairing checks alone do not prove protected Disney playback. Genre
membership reflects loaded titles rather than an exhaustive catalog scan.

Development uploads target main and testing. Preserve the existing Kodi/Pages
files, release branch and license. Never commit signing material, tokens, PINs,
account/profile values or raw personalized responses. The published source
excludes workstation-specific toolchains, emulator fixtures and private keys.
