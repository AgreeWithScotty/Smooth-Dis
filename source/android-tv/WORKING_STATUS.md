# Complete genre and card artwork — December 1, 2026

Version 0.6.10 fits the whole provider genre image inside the existing circle,
including lettering near its edges. Left-hand cards use the available image
width and FIT_CENTER to show whole posters at their original aspect ratio.
There are no new frames. Scrolling, focus and preloading remain unchanged.

Fitting is configured per genre view outside the protected arc renderer. The
entire arc lock and all six protected sections remain byte-identical. Native
screenshots preserve all genre selector pixels and the whole Hulu ABC screen.
Actual circle draw bounds keep all four bitmap corners inside the circle; card
image matrices keep full image bounds inside the card. Scrolling and Back passed.

Diagnostics record actual bitmap, drawable and rendered bounds. Provider/auth,
DRM, playback, loading-text policy and dependency pins are unchanged. The real
licensed playback result from 0.6.9 is retained separately. No new streaming
result is claimed. Main/testing development upload only.
