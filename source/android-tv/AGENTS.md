# Combined Disney+ / Hulu Android TV app

- This is a separate native Android TV project. Do not modify SMooth Prime or Kodi.
- User confirmed one app for both services, starting with Disney+ as the shared
  provider. Disney's current documentation says most Hulu on-demand content is
  available through Disney+, with exceptions including Hulu Live TV and add-ons.
- User is designing the final UI. The latest instruction is: "Let's not worry
  about that Start with the login portion." Keep the login milestone plain.
- User designated `AgreeWithScotty/Smooth-Dis`, verified accessible November 29,
  2026. The latest instruction authorizes uploading the current login build now
  to `main` and the existing `testing` branch. The user explicitly clarified that
  "test" means `testing`; do not create a separate `test` branch. This supersedes
  the earlier working-prototype gate without claiming account login is verified.
- Keep the active login-first scope while the user designs the final UI.
- The user reported the 0.1.1 test succeeded on November 29 and asked to proceed.
  Record this as user-reported login success, without inventing a captured account
  response or claiming restoration/playback testing. Next milestone: profiles,
  PIN entry and a bounded read-only home-data preview; keep the final UI plain.
- This project has authorization for main/testing development uploads. Never push to
  release/public/stable branches, create public distribution releases, dispatch
  publication workflows, or update ScottyWins under this authorization.
- The user also reported 0.2.0 profiles and home titles working, and authorized
  the next steps. Record this as user-reported success; PIN, Junior exit and
  playback were not separately confirmed. Next: selectable collections/title
  details, provider-declared pagination, seasons/episodes and Back navigation.
- Never upload signing keys, account data, verification codes or tokens.
- Preserve the local private-signing directory for compatible future updates.
- Read README.md, WORKING_STATUS.md and evidence/validation.json before
  resuming. Follow root privacy, diagnostics and current-version requirements.
- Real anonymous device registration is NOT proof of account login or playback.
  Account verification requires Disney's authenticated account response.
- TV activation-code generation and the encrypted pairing handshake were observed
  on Disney's real service; this also is NOT account-login proof. Do not copy the
  user's Brave session into Android. Final account authorization must occur in
  Disney's own activation flow. Keep activation codes out of logs and artifacts.
- Never ask for passwords or email verification codes in chat. Enter them only
  in the TV app/provider interface when the user tests the app.
