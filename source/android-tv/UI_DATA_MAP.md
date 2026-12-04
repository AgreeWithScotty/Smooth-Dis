# Disney+ / Hulu data available for UI design

## Current native verification — December 3, 2026

The browser inspection below is historical. The Android app now restores a real
verified account, displays its active profile avatar, browses returned title,
studio and genre actions, opens explicit seasons/episodes, and plays protected
video with Android Widevine. The current audit is in
`design/STREAMING_BEHAVIOR_AUDIT.md`; exact tested facts and limitations are in
`evidence/validation.json`.

| Data / behavior | Native result |
| --- | --- |
| Search | Config-declared Explore search returns `data.page` with real title/actions; the provider ranks movie/show/actor matches and may return fuzzy suggestions. Superseded queries are discarded. |
| Watchlist | Real returned collections, modify-saves opaque context and envelope acknowledgement; add/remove changes were observed in refreshed provider lists and the original library restored. |
| Profile | The authorized account returns one active profile and its avatar. Empty-other-profile popup/cancel is verified; multi-profile/PIN/Junior challenges were not newly exercised. |
| Playback | Returned action → authenticated media response → selected manifest and Widevine license → native decoded, advancing video. Audio and subtitle groups are read from Media3, not inferred from title badges. |
| Position/history | Actual foreground positions and bounded public catalog actions are saved privately per hashed profile on this TV, including after relaunch. Trailers/live are excluded. |
| Cloud progress write | The configuration-declared telemetry endpoint and published 0.20.33 contract return HTTP 404 in the real run. Local history/resume work; cross-device sync is not verified or claimed. Backoff prevents repeated unsupported writes. |


Inspected November 28, 2026 in the user's existing signed-in Brave session.
This is a UI/data discovery result, not an Android login or playback result.
The user is designing the final UI; no layout change was made.

## What was actually observed

The Hulu hub was already open at `https://www.disneyplus.com/browse/hulu`.
It showed separate For You, Disney+, Hulu and ESPN hubs; navigation included
Home, Live, Watchlist, Movies, Series, Originals and Search. Hub navigation is
evidence of available website navigation, not proof that every hub's playback
is included in the account's plan.

A genuine title-details XHR returned HTTP 200 in 213 ms. DevTools reported
20.8 kB transferred / 62.4 kB resource size. A second same-route XHR returned
HTTP 200 in 141 ms. Only catalog response structure was inspected; authentication
headers, account credentials and cookies were not exported or used in the app.

The actual response root was `data.page`. It contained `type`, `id`, `deeplinkId`,
`visuals`, `actions`, `containers`, `style`, `refresh`, `personalization` and an
opaque `infoBlock`. The latter two are not presentation text and their values
were not saved in this evidence. The native UI inspector exposed only a partial
JSON editor selection, so there is no claim that a complete raw response was
captured or that every optional field was enumerated.

Two title pages were inspected without selecting Play, Trailer, Watchlist,
profile changes or account settings:

- **Darius Rucker: They Called Me Hootie**: title treatment and background,
  short/long description, New Movie badge, genres, TV-MA rating, 2026 release,
  1 hour 32 minutes 34 seconds runtime, director Jason Bergh, HD/5.1/CC/audio
  description format labels, Play/Trailer/Watchlist actions, Suggested/Extras/
  Details tabs, and “Included with your Hulu subscription.”
- **The Lowdown**: title treatment, FX attribution, Season Finale badge,
  short/long description, 2025–2026 year range, genres, TV-MA rating, creator
  Sterlin Harjo, cast Ethan Hawke and Keith David, two-season summary, season
  selector and an ordered first-season list of eight episodes with episode
  names/descriptions/numbers/ratings. Details advertised 4K Ultra HD, Dolby
  Vision, HDR10+, HDR10, 5.1, CC and audio description. The main browser banner
  showed HD; catalog-wide format availability is not the negotiated playback
  format on a particular device.

Brave was returned to the original Hulu hub and the opened DevTools panel was
closed. No browser session was copied into the Android app. No raw page-wide
snapshot, account/profile identifier, telemetry value or credential is stored
in this document or the sanitized observation report.

## Design data and field mappings

“Response” means seen in the actual movie JSON tree; “Website” means observed
in the signed-in title/hub UI; “Client mapping” means accessed by the current
maintainer-published Disney+ client, not yet independently observed in an
authenticated Android response from this project.

| Data | Provider structure / evidence | UI uses |
| --- | --- | --- |
| Title | `data.page.visuals.title` — Response | Card labels, selected-title header, search results. |
| Summaries | `visuals.description.brief` — Response; `medium` / `full` — Client mapping; short and long prose — Website | Short card description and expanded Details text. |
| Artwork | `visuals.artwork.standard` with named variants, aspect-ratio keys and `imageId` — Response | Backgrounds and title art; use whichever variants a title actually supplies. |
| Artwork variants | `thumbnail`, `tile`, `watermark`, `hero_collection`, `background_details`, `background`, `title_treatment`, `logo`; optional `hero`, `brand`, `up_next`, `network` groups — Client mapping; title logos/backgrounds/cards — Website | Poster or landscape-card layouts, hero panels, logo overlays, episode stills. Portrait variants are optional, not universal. |
| Image shapes | Landscape `1.78` (approximately 16:9), portrait `0.71` / `0.75` / `0.80`, square `1.00`, logo/banner variants — Client mapping; `1.78` and `3.00` image structures — Response/editor sample | Select an appropriate supplied shape; do not stretch a landscape image into a portrait poster. |
| Genres | `visuals.metastringParts.genres.values` — Response | Genre chips, metadata lines; possible browsing facets after checking provider collections. |
| Year/year range | `visuals.metastringParts.releaseYearRange.startYear` — Client mapping; movie year and series year range — Website | Release metadata and optional sorting where the returned collection supports it. |
| Runtime | Movie `metastringParts.runtime.runtimeMs`; episode `visuals.durationMs` — Client mapping; movie duration — Website | Runtime labels and remaining-time displays when paired with real progress. |
| Content rating | `metastringParts.ratingInfo.rating.text` — Client mapping; TV-MA/TV-14/TV-PG — Website | Maturity badge. This is not a critic score or star rating. |
| Promotion/status badges | `visuals.badges.slot2` with `brief`, `full`, `displayTextTts`, `style` — Response | New, New Movie, New Episode, Season Finale overlays and accessible labels. Other slots/styles must be discovered rather than assumed. |
| Network/studio attribution | `visuals.networkAttribution.ttsText`, `slug`, artwork — Response; FX, ABC and Hulu Original labels — Website | Network/brand logo or text next to a title. |
| Service/subscription attribution | `visuals.serviceAttribution` — Response | “Included with your Hulu subscription” or another actual returned service label. Do not infer service ownership solely from the studio. |
| Credits | Director, creator and cast entries — Website; exact response paths not yet mapped | Cast/crew area on Details. Display only roles/entries returned for that title. |
| Audio/video/accessibility flags | `metastringParts.audioVisual.flags` — Client mapping; HD, 4K, Dolby Vision, HDR10/HDR10+, 5.1, CC, audio description — Website | Quality/accessibility badges. Separate title availability from device/plan/playback capability. |
| Series hierarchy | Episode-type container with `seasons[]`; season `id`, `visuals.name`, `episodeCountDisplayText` — Client mapping; season selector/count — Website | Series page, season picker and episode count. |
| Episodes | `visuals.episodeTitle`, `seasonNumber`, `episodeNumber`, `durationMs`, description/artwork and actions — Client mapping; ordered names/numbers/descriptions/ratings — Website | Episode rows/cards and selected-episode summary. |
| Provider rows/collections | `containers[]`, `items[]`, `visuals.title` / `name`, `style.name` — Client mapping; Featured, Newly Added, Recommended For You, Studios and Networks, genres and seasonal collections — Website | Home rails, grids, collection pages, genre/brand hubs. Our layout need not reproduce the provider's layout hints. |
| Pagination | `pagination.hasMore`, limit/offset requests — Client mapping | Load more as the user browses; do not assume the first response is the full catalog. |
| Actions | `actions[]`; observed labels include Watchlist; Client mapping recognizes `browse`, `playback`, `trailer`, `modifySaves`, `contextMenu`, `modal`, `upsell` | Show buttons only when the provider returns the corresponding action and permission/context. Handle locked/upsell states explicitly. |
| Suggestions and extras | Dedicated returned containers — Client mapping and Website | Related-title section, trailers and other extras when supplied. |
| Refresh hints | `refresh.policy`, `ttlSeconds` — Response | Cache invalidation/reloading. These are application behavior hints, not visible labels. |

## Historical personal/player candidates from the browser pass

At the November 28 browser pass these were unverified design candidates.
The current native results above supersede that verification status; optional
fields still need missing/empty states and are not guaranteed to be populated:

| Candidate data | Inspected structure | Potential UI |
| --- | --- | --- |
| Watch progress | User-state `entityStates`, `progress.progressPercentage`, optional `secondsRemaining`; playback `playhead.position` / `status` | Continue Watching, progress bars, Resume and watched state. |
| Watchlist | Watchlist deeplink/collections plus provider-declared modify-saves actions | My List and add/remove state. Read and write support require separate verification. |
| Profiles | Account profiles, active profile, names/avatar IDs, kids mode, PIN protection and language preferences; avatar endpoint | Profile picker/avatar and profile-specific content. No profile values were inspected or copied in this browser pass. |
| Playback details | Player-experience data, stream metadata/manifest, original language, editorial milestones, Up Next | Audio/subtitle selection, next episode, skip intro/recap. Title-specific availability and playback must be checked separately. |
| Live program data | Published provider configuration declares guide views/listings and the client maps live state/start/end/badges | Optional guide/event UI, only after checking actual account entitlement and returned programs. A Live tab does not prove Hulu + Live TV access. |

## Design constraints worth keeping

- Treat optional artwork, credits, badges, extras and metadata as absent when
  omitted. Card responses can be smaller than full title-details responses.
- Keep content rating separate from any review score. IMDb/Rotten Tomatoes/
  user-star scores, cast portraits, automatic background trailers for every
  title and a universal Dolby Atmos label were not verified in this pass.
- Keep Disney+/Hulu service attribution separate from FX/ABC/studio branding.
  The Hulu hub also displayed Disney+ content, so hub membership alone is not
  a reliable exclusive Disney-versus-Hulu label.
- Provider returns localized/profile-dependent collections and metadata.
  Exact catalog breadth depends on account, region, profile and subscription.
- Artwork variant references and title actions are sufficient to build a
  different native layout; the website's carousel styling is not required.

## Provenance

The current maintainer directory was rechecked: latest listed Disney+ package
remains Slyguy 0.20.33. Its downloaded SHA256 and inspected mapping-file SHA256
are in `evidence/ui-contract-inspection.json`. It is a research reference, not
a new runtime dependency or proof of Android account access. The signed-in
browser observation is summarized in `evidence/brave-ui-data-observation.json`.

- [Public maintainer packages](https://github.com/matthuisman/slyguy.addons/tree/master/slyguy.disney.plus)
- [Observed movie page](https://www.disneyplus.com/browse/entity-3bebf497-91b4-4d68-a050-176ffb49b31a)
- [Observed series page](https://www.disneyplus.com/browse/entity-9ae53bdf-9248-41ac-83df-f5e93a1f04b0)

## Native Hulu studios discovery — December 1, 2026

The authenticated Hulu hub returned a collection labeled Studios and Networks.
The app follows that returned collection action and all declared pagination,
retaining studio order and each returned browse action. This account returned
21 options: A&E, ABC, ABC News, Adult Swim, Andscape, Comedy Central, Disney XD,
FOX, Freeform, FX, FYI, Hulu Original Series, Lifetime, LMN, MTV, National
Geographic, Nickelodeon, Onyx Collective, Searchlight Pictures, The HISTORY
Channel and Twentieth Century Studios. This is an observed list, not a product
constant or a promise for another region/profile/subscription.

Studio artwork additionally checks artwork.brand/network/hero and network
attribution logo fields. Explicit logos are tried first, then the returned
thumbnail/tile variants. A decoded image must have transparent pixels to replace
the name. Opaque tiles remain artwork; they are not treated as transparent logos.
This extra studio mapping is isolated from ordinary movie title-logo fallback.
No raw personalized provider payload or private account identifier is saved.

The native studio menu uses the same visible Bezier guide and PathMeasure as the
genre screen. Logo centers use a constant normal offset and rotation follows the
local tangent. Complete actual-run diagnostics record the native view placements,
transparent-logo outcome, discovered collection structure and browse failures.

## Studio presentation update — December 1, 2026

The center circle now prefers the same validated transparent provider wordmark
used by the studio selector. Every pixel fits within the circular clipping area;
returned hero artwork is contained as a fallback. Complete bitmap draw bounds and
actual circle geometry are recorded without image URLs or account identifiers.
The larger circle's bottom is fixed. The selected studio and underline stay at
the guide midpoint; neighboring logos retain measured path/tangent placement.
The removed counter remains available only as internal diagnostic row counts.
