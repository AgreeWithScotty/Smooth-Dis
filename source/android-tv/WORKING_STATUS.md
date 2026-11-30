# Current development state — November 29, 2026

Version 0.2.0 adds profile retrieval/selection, profile PIN entry and a bounded
read-only home-title preview. The user reported that the 0.1.1 login test
succeeded and authorized continuing. The final UI remains the user's design.

The signed 0.2.0 APK passed an in-place 0.1.1 upgrade on the isolated Android TV
compatibility emulator. Actual Disney TV-code generation, HTTP201 pairing,
HTTP101 WebSocket, authenticated pairing handshake, D-pad entry/Cancel, report
history preservation and complete separate-UID diagnostic export passed.
Build and lint passed with zero errors / 17 warnings per variant; signature and
non-debuggable status were verified. See `evidence/validation.json` for the
exact APK hash and complete check summary.

Profile/PIN selection, authenticated home-data retrieval and saved real-account
restoration still need a user TV test of this build. No playback implementation
or proof is claimed. Anonymous pairing checks do not prove account access.

Development uploads target main and testing. Preserve the existing Kodi/Pages
files, release branch and license. Never commit signing material, tokens, PINs,
account/profile values or raw personalized responses. The published source
excludes workstation-specific toolchains, emulator fixtures and private keys.
