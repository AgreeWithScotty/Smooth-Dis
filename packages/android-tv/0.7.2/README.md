# Startup performance development build 0.7.2

This build speeds up the profile picture and browsing startup. Genre pages are fetched when first entered, with their original artwork preserved. Verified profile-scoped navigation and genre menus use an encrypted cache. Initial artwork waiting is bounded to 200 ms.

On the authorized TV emulator, repeat cold launches were fully drawn in 1.31–1.53 seconds. The picture-readiness median fell from 5.34 seconds to 1.20 seconds. Startup response bodies fell from 4.71 MB to 125 KB. Hardware/network conditions may differ.

Actual cached studio/genre navigation, account preservation and licensed playback passed. See ../../../source/android-tv/evidence/validation.json for exact proof and limits.
