# Smooth Dis

## Android TV app — development login build

Combined Disney+/Hulu app, version **0.1.1-login-private**, using Disney+ as the
initial provider. The final UI is being designed separately.

- [Signed login APK](packages/android-tv/0.1.1/Disney-Hulu-Login-Private-0.1.1.apk)
- [Android source and sign-in instructions](source/android-tv/README.md)
- [Build instructions](source/android-tv/BUILDING.md)
- [Observed UI data and field mappings](source/android-tv/UI_DATA_MAP.md)
- [Real-service verification summary](source/android-tv/evidence/validation.json)

TV-code generation, encrypted pairing, remote Cancel and diagnostic export were
verified. Final account sign-in/restoration are unverified; catalog and playback
are not implemented. Development uploads target `main` and `testing`; no release
promotion is included.

## Existing Kodi repository scaffold

Kodi repository scaffold for Smooth Dis.

- GitHub Pages: https://agreewithscotty.github.io/Smooth-Dis/
- Repository add-on: `repository.smoothdis` 0.1.1 (Kodi Omega)
- Source: https://github.com/AgreeWithScotty/Smooth-Dis

Install `repository.smoothdis-0.1.1.zip` from the Pages landing page. The repository index is `addons.xml`, with the same file published at https://agreewithscotty.github.io/Smooth-Dis/addons.xml and the checksum at https://agreewithscotty.github.io/Smooth-Dis/addons.xml.md5.

Branches: `main` (default; Pages from `/docs`), `testing`, and `release`.

Put installable add-on zips at `docs/<addon-id>/<addon-id>-<version>.zip` and list them in `addons.xml` (keep the root copy and `docs/addons.xml` identical).

Maintained by AgreeWithScotty.
