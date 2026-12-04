# Streaming behavior development build 0.7.0

Provider-backed search, Restart, per-profile saved progress, Continue Watching,
portable audio/subtitle preferences and playback settings are implemented.
Home retains a paused player. Back restores the launching menu and selection;
visible controls dismiss first. Actual media completion returns automatically.
Every show opens to seasons, then the selected season's episodes. The arc is fixed.

Real provider/native checks and explicit limits:
../../../source/android-tv/evidence/validation.json.
Disney's configured cloud progress route currently returns HTTP 404. This TV's
positions/history are saved locally; cross-device sync is not claimed.
Main/testing development package only; no release promotion.
