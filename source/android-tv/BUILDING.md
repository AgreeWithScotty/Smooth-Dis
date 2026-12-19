# Build the Android TV login app

Gradle 9.9.3, Android Gradle Plugin 9.5.3, Media3 1.11.1 and OkHttp 5.5.1
were reverified from their maintainers December 3, 2026. OkHttp 5.5.1 was
reverified from published Maven metadata December 19; other receipts retain
their original dates. The existing build
toolchain uses Android SDK 37.2 and Build Tools 37.0.0. The original
Windows build used Temurin jdk-27.0.1.0.2+1, the newest
published Windows x64 artifact at verification; a later overall release lacked
a Windows asset. These are recorded build versions, not a claim about future releases.

Install those tools, set JAVA_HOME to JDK 27 and ANDROID_HOME to the Android SDK,
and put Gradle 9.9.3 on PATH. In this directory run:

```powershell
python tools/verify_arc_lock.py
gradle --version
gradle :app:assembleDebug :app:lintDebug
```

The debug APK is in `app/build/outputs/apk/debug/`. No browser cookies, account
credentials or original private signing key are needed to compile. Signing keys,
machine paths, downloaded toolchains and build caches are excluded from this source.

The arc lock check is mandatory before any build. Never rewrite its expected
hashes to make a failure pass; the visible line stays fixed and content follows it.

For your own release build, create `private-signing/disney-hulu-test.jks` with
alias `private-test` and a matching `private-signing/signing.properties` containing
`password=YOUR_LOCAL_KEY_PASSWORD`. Keep both private. Then run
`gradle :app:assembleRelease :app:lintRelease`. A different signing key cannot
update an installation signed by the original key. Do not commit signing files.

Build/lint only verify compilation and static checks. Provider sign-in requires
real authorization in Disney's interface. Use the app's Diagnostic report and
Save / share action for a complete redacted report of a real attempt. The checked
APK's evidence is in `evidence/validation.json`. This checkout does not include
the original workstation-specific emulator fixture or private signing material.

The repository's existing LICENSE remains the governing placeholder; no new
application license is granted here. Third-party notices are bundled in assets.
