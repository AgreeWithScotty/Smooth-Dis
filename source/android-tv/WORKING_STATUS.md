# Current development state — November 29, 2026

Version 0.3.0 adds collection pagination, title metadata, seasons/episodes and
Back/focus/scroll history. The user reported login working in 0.1.1 and profiles
and home titles working in 0.2.0. The final UI remains the user's design.

The signed current APK passed an in-place upgrade on the isolated Android TV
compatibility emulator. Actual Disney TV-code generation, HTTP201 pairing,
HTTP101 WebSocket, authenticated pairing handshake, D-pad entry/Cancel, report
history preservation and complete separate-UID diagnostic export passed.
Build and lint passed with zero errors; the warning counts, signature and
non-debuggable status were verified. See `evidence/validation.json` for the
exact APK hash and complete check summary.

New collection/details/season navigation requires a user TV test of this build.
PIN and saved real-account restoration were not separately confirmed. No playback
implementation or proof is claimed. Anonymous pairing checks do not prove account access.

Development uploads target main and testing. Preserve the existing Kodi/Pages
files, release branch and license. Never commit signing material, tokens, PINs,
account/profile values or raw personalized responses. The published source
excludes workstation-specific toolchains, emulator fixtures and private keys.
