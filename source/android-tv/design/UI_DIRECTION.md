# Smooth Dis UI direction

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
- Keep primary Play/Resume actions prominent. Use quieter outlined secondary
  actions and provider-returned badges, genres and service attribution.
- Adapt the composition for a 16:9 television, readable at viewing distance.
  D-pad focus must have a visible outline/scale treatment and predictable
  movement between hero actions, side titles, tabs and episode rows. Color alone
  must not indicate focus. Restore focus/scroll on Back.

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
