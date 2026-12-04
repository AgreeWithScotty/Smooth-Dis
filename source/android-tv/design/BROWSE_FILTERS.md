# Network and genre TV / Movies filters

Requested December 4, 2026. Shorts and trailer entries are hidden from browse and
search results. The user explicitly kept background trailers on description pages.
The same returned trailer action and native background player remain unchanged.

Title collections expose frameless All / TV / Movies choices outside the circle.
Their labels keep their normal color; an underline identifies the selection.
The studio/genre arc, circle, artwork fitting and content rail are unchanged.
All remains the default. Known-absent types can be omitted once the entire returned
scope has been exhausted; a selected empty type retains usable controls to recover.

TV contains series and episodes identified from provider metadata. Movies contain
standalone movie entries with their original browse/playback actions. The existing
maintained provider mapping distinguishes episodeTitle, movie runtime metadata,
and other title metastrings; classification now preserves those distinctions.
Explicit short/trailer/teaser/promo types and short/trailer collections are hidden.
Mixed shelves such as “Series and Shorts” remain sources: only their unwanted
individual entries are filtered, preserving the series sharing that shelf.
For standalone films, supplied runtime of at most forty minutes also means short.
Episode runtimes never use that cutoff. Missing runtime alone never means short.
Title-name substrings are not used to reject individual films or shows.

The forty-minute film convention is an application filtering choice, informed by
the [Academy's short-film definition](https://www.oscars.org/saa/apply), rather than
a claim that Disney explicitly labels every short film. Disney documents separate
[Movies and Series browsing](https://help.disneyplus.com/article/disneyplus-navigate-app).
[Android TV navigation guidance](https://developer.android.com/training/tv/get-started/navigation)
requires testing every control using D-pad input, including empty-list recovery.

Filtering occurs while walking the selected provider's real collection graph,
before counting a filled page. Rejected rows do not stop traversal: the next
returned sources/pages are scanned until a batch is filled or the scope ends.
Every continuation carries the chosen format and observed types. Opaque IDs,
offsets and compound Hulu parameter maps remain intact. Local feed references
never become provider URLs. No broad global replacement collection is used.

Changing format refreshes the current collection without adding a Back-history
screen. Opening a title saves that filtered Page, selection and rail position;
Back through description/season/episode screens restores them. Stale prefetches
retain the existing scene/generation guard. Old encrypted navigation caches read
missing filter fields as All, preserving the existing account/profile scope and TTL.

Diagnostics identify format selection, source fingerprints, accepted row types,
excluded short/trailer rows, remaining sources and actual pagination. Provider
request timings/statuses and parser failures retain the complete redacted report.
No credentials, raw account payloads, session values or protected video are recorded.
