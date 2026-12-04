# Main-menu exit confirmation development build 0.7.3

At the main menu, Back displays **Hit Back again to exit**. A second Back within three seconds closes the app without signing out. Other input, navigation and leaving the app reset the confirmation. Returning from a submenu is not an exit-confirmation press.

Verified on the installed signed APK using real remote input and Android task state. Account restored on reopening. Player, provider and arc sources are unchanged. Playback was not retested for this navigation-only change. See ../../../source/android-tv/evidence/validation.json.
