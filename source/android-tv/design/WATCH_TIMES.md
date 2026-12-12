# Watched and remaining time

The December 11 request follows Smooth Prime's existing `WatchState.label()` in
`Amazon/SmoothPrimeAndroid/app/src/main/java/com/smoothprime/privateapp/WatchState.java`:
`6:00 played  ·  24:00 left`, using h:mm:ss for hour-long times. Completed entries
show Watched, explicit zero progress shows Unwatched, and unknown progress stays
blank. Percentage-derived timelines carry `~` on both clocks.

`WatchTime` consumes Disney's already-parsed progress percentage/seconds remaining
or the exact per-profile `PlaybackProgress.State` saved during real playback.
Local clocks use actual media duration, even when catalog runtime differs.
Returned page/deeplink entity IDs can read the same existing hashed checkpoint
alias as their own playback action. No title-name matching, stream URL guessing,
new provider endpoint or cloud synchronization is involved.

The label appears below a card's title, inside the title circle beneath metadata,
above the movie description's action row, in Continue Watching, and below each
episode's synopsis. Nonfocusable labels do not add remote stops. Rail row height,
top anchor, pagination/preload and unknown-state artwork layout are preserved.
The studio/genre arc, provider-only shorts filter, title artwork parser, player,
authentication and native controls are unchanged.

Actual API 36 emulator checks compare paused native player clocks with returned
movie and episode labels, check matching card/circle/Continue Watching text, and
check persistence through an app restart. Original permission/length/hash-checked
Content-URI reports establish accepted Widevine licenses and decoded advancement
beyond the clear lead. The separate public text reader permits only interactive
controls and the app's own `watch_time_label`; it reads no account storage or
protected media. Protected video screenshots remain prohibited.

Fifteen production-class formatter checks cover unknown/completed/zero states,
exact times, estimates, percentage-only/remaining-only values, hours and mismatched
catalog/media duration. These formatter checks are not provider playback proof.
See `evidence/releases/0.7.6/account-check/watch-time-verification.json` for the
exact installed APK, real-run checks and limits. Physical TV hardware, completed
account items, fresh sign-in and cloud history synchronization were not tested.
Existing dependencies retain their original maintainer verification dates.
