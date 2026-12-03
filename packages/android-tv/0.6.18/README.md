# Development player behavior repair 0.6.18

Controls hide after five seconds of inactivity during playback. Back hides visible
controls while retaining playing/paused media. Back with controls hidden returns
to the saved menu/selection. Actual media completion returns there automatically.

Back restores the previous screen/selection and stays inside the app at the main
menu. Studios, networks and genres load actual titles from returned collections
with pagination instead of displaying only collection previews. Matching movie
and series category sources are retained. Every show opens to a Season page,
then the selected season's Episodes page. Back restores each selection.
Missing landscape art uses the selected title's own poster. The arc is unchanged.

Real native control visibility, playing/paused Back, licensed playback and media
completion were verified. Exact scope: ../../../source/android-tv/evidence/validation.json.
Main/testing development package; no release promotion.
