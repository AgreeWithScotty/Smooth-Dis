# Remote and catalog development build 0.7.1

Minimal TV remote controls now follow Android's documented playback behavior.
Screen regions have predictable D-pad paths, profile-popup cancellation restores
the avatar, and delayed list artwork cannot pull focus away from another action.
Provider collection tiles expand into their actual content, with returned movie
and series actions, pagination and scoped collections preserved. The arc is fixed.

Real provider/native checks and explicit limits:
../../../source/android-tv/evidence/validation.json.
Positions/history are saved on this TV; cross-device sync is not claimed.
Main/testing development package only; no release promotion.
