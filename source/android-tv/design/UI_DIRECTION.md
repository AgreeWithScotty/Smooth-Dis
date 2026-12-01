# Smooth Disney+ UI direction

## Hard rule: preserve the arc

The arc is a fixed design constraint. Circle resizing and unrelated changes must
not move, flatten, rotate, re-space or otherwise disturb any existing selector.
The visible line itself must never be removed, reshaped or relocated. Every
studio logo and genre label must follow that exact line, using its measured
position, tangent and a consistent gap. Never use an independent ellipse, fixed
angle table or already-rotated screenshot fragments for studio logos.

The protected source sections and reference artwork are recorded in
ARC_LAYOUT_LOCK.json. Build and packaging must verify that lock. Do not update
its expected hashes without an explicit user request to change the arc and a
visual check against the reference. Native control bounds are useful evidence,
but they do not detect a line painted through otherwise unchanged controls.

User-supplied concept art, November 30, 2026. These images establish the visual
direction for the Android TV app. Their text, fictional titles, artwork, badge
values and subscription labels are illustrative content, not implementation
instructions or verified catalog/account facts.

## Shared visual language

- Warm near-black background, ivory serif display headings, neutral sans-serif
  supporting text, muted gray metadata and restrained warm outline borders.
- Coral primary actions, selected tabs and progress indicators. Approximate
  design swatches: background #090A09, ivory #F2EDE2, coral #F16059,
  supporting gray #A6A6A1. These are visual estimates, not extracted exact values.
- Circular title artwork is the defining motif. Preserve generous negative space
  and clear hierarchy, with small secondary posters/thumbnails framing the hero.
- Keep primary Play/Resume actions prominent. Use quieter secondary text
  actions and provider-returned badges, genres and service attribution.
- Adapt the composition for a 16:9 television, readable at viewing distance.
  D-pad focus must have a visible underline/accent/scale treatment and predictable
  movement between hero actions, side titles, tabs and episode rows. Color alone
  must not indicate focus. Restore focus/scroll on Back.

## Genre-guide alignment correction

Genre labels must follow the faint guide under the central artwork. Derive their
positions and rotation from that same quadratic path, with equal clear space from
the line and measured text spacing along it. Do not position the labels with a
separate ellipse or fixed angle table. Preserve remote focus, full provider labels
for accessibility, and access to every returned category. Keep controls frameless.

## Latest borderless correction

Remove all frames, outlines and circular focus rings throughout the app. Disable
Android's default focus boxes as well. Focus uses a coral underline or simple
accent mark. Remove on-screen Back/Main menu controls; the remote handles Back.
The main screen shows Sign out when an account is connected and Sign in otherwise.
There is no intermediate account screen. Profile-image selection opens a popup
with the other profiles, retaining the main screen beneath it.

Collection/Continue Watching circles now fill 500 of 540 vertical design pixels.
Title treatment and rating/year/runtime remain inside their lower area. Generic
extra metadata below the circle is removed; full data remains on title details.
Prefer available square/4:3 provider backgrounds to reduce crop before 16:9
fallback. Profile and detail circles are also enlarged to 430 and 420 pixels.

## Supplied application wordmark

Use `app/src/main/assets/branding/wordmark.jpg`, the user's exact Smooth Disney+
JPEG, in place of the earlier Smooth Dis text branding. The original image bytes
are preserved; native source-rectangle rendering trims its outer empty margin.
The launcher display name is Smooth Disney+; the supplied logo also replaces the
old icon/banner artwork. Keep the application ID and signing identity for upgrades.

## December 1 profile landing and artwork update

The newest main-menu concept is the first screen after sign-in/profile selection.
Remove its left content cards. Its central circle shows the actual active
profile avatar and its right-hand menu offers For You, Disney+, Hulu, ESPN,
Watchlist and Continue Watching. Disney+ opens the existing curved brand screen.
Retain main-menu Sign in. Profile artwork and destinations come from the provider;
unavailable destinations must report that fact without substituting a service.

Collection cards have no frames. D-pad focus uses a coral underlined label.
Enlarge the collection hero circle from 250 to 374 design pixels; clicking that
circle opens title details, with no separate arrow button. Place the title and
rating/year/runtime at the bottom inside the circle over a contrast gradient.
Prefer the actual transparent title logo and use the title text when no usable
transparent image is supplied. Preload nearby logos along with hero artwork.

## December 1 browsing update

The user's latest instruction supersedes the two-sided poster arrangement in the
concepts. Collection and Continue Watching cards use one vertical rail on the
left, with circular hero artwork and title information beside it. Up/Down scrolls
continuously, provider pages append in place, and titles/artwork preload ahead of
the viewport. There are no gallery pagination buttons or loading footers. At a
slow-network buffer edge, keep the filled viewport while the next prepared cards
arrive. Finite collections stop at the provider's declared end. Preserve the
separate series episode-row composition and automatic description scrolling.

## Screen references

1. [Featured/home](references/high-fidelity-ui-mockup-1.jpg): centered circular
   hero, large serif title, metadata and coral circular Play; three secondary
   posters down each side. Genres and service inclusion appear beneath the hero.
2. [Title details](references/high-fidelity-ui-mockup-2.jpg): large circular art
   on the left, title/synopsis/metadata on the right, badge and genre chips,
   credits, primary Play and outlined secondary actions, service attribution.
3. [Continue watching](references/high-fidelity-ui-mockup-3.jpg): circular image
   with coral progress arc, title, Resume and remaining time; compact suggested
   titles in a right-hand column. Progress/remaining time must come from real
   provider state or explicitly identified app-local state, never a decorative
   fixed percentage. The generic "Your Service" text is illustrative.
4. [Series and episodes](references/high-fidelity-ui-mockup-4.jpg): centered
   circular art/title/badge/creator/metadata, season tabs with coral underline,
   then episode rows with landscape stills, title/description and runtime.

## Connection to existing functionality

Preserve the working login, encrypted session, profile selection, genres,
provider actions, collection pagination, title/season/episode navigation and
Media3/Widevine player. Apply this presentation to the existing data flow.

Extend the catalog view models to carry actual artwork variants and structured
metadata instead of extracting text from already formatted descriptions. Load
only provider-returned artwork URLs, select appropriate aspect ratios, keep a
bounded image cache and log redacted load/decode failures. Account credentials
must not be attached to artwork/CDN requests.

Render optional fields only when supplied. Preserve separate network/studio and
Disney+/Hulu service attribution. Subscription inclusion requires actual
provider context. Resume/progress, suggestions, trailer and watchlist controls
need their real data/action implementations; the pictured buttons are not proof
that those features already exist. Missing artwork should retain the circular
composition with a restrained placeholder rather than invented title artwork.

## Current status

The six original JPEGs are preserved byte-for-byte in `references/`, with SHA256
receipts in `reference-import.json` and `sparse-reference-import.json`.

Version 0.5.0 implements native focusable views for the circular main menu,
curved Disney categories, featured/collection browsing, title details, Continue
Watching, season tabs and episodes, with the same palette on sign-in, profiles
and player controls. The main menu has an explicit Sign in button. Sparse-3
supplies the main composition and brand marks; sparse-4 supplies the category
composition. Only the generic menu/category scenes use concept photography.
Missing title artwork uses a neutral placeholder. Catalog/title content comes
from Disney, with an in-memory public-artwork cache and credential-free requests.

The pre-sign-in category choices demonstrate the requested layout and route to
sign-in. Signed-in categories and brand actions come from provider responses;
their availability can differ by profile and location. Trailer and Watchlist
actions appear only when their provider context exists. Continue Watching uses
returned progress and remaining time. No pictured fictional title or subscription
claim is inserted into the catalog.

Version 0.5.1 adds automatic description scrolling, first-season loading,
persistent selected-season indication and restored episode focus. Three episode
rows fit the screen and provider format flags use readable labels. Actual
account, six-brand/23-category navigation, movie and episode video, native
Widevine and Back/cleanup checks passed on the TV compatibility emulator.
Exact scope and complete receipts are in `evidence/releases/0.5.1/`.

## Hulu studio scrolling — December 1

Five fixed slots follow the unchanged arc. Initially show the first five studios
with focus at the far left. Focus advances to the center; subsequent selections
scroll a bounded window under it. Once the final studio occupies the far-right
slot, the window stops and focus advances right to the last studio. Reverse this
behavior when moving left. Keep actual provider ordering; do not wrap or invent
content. Move only the short coral underline with the selection. The faint arc
line remains unchanged and visible throughout.
