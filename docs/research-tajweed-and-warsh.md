# Research: tajweed colours on the mushaf page, and a Warsh mushaf

Research only; nothing here is built. Carried out on 2026-11-28. "Measured" means the file
was downloaded and inspected (fontTools, sqlite). Items that could not be checked are listed
at the end.

## 1. Tajweed colours on the page-accurate page

### Option A: KFGQPC "QCF V4" colour page fonts (recommended)

- **They exist, one per page, and fit the data the app already has.** 604 files at
  `https://verses.quran.foundation/fonts/quran/hafs/v4/colrv1/ttf/p{N}.ttf` (QUL serves an
  identical copy). There are also OT-SVG variants per theme (`.../v4/ot-svg/{light|dark|sepia}/`).
  Documentation: https://api-docs.quran.foundation/docs/tutorials/fonts/font-rendering/
- **Same glyph codes.** V4 reuses `code_v2`; there is no `code_v4`. Every `code_v2` codepoint on
  the five sampled pages is in the V4 font, and the API's mushaf 19 ("QCF V4 Tajweed") returned
  the same words and line numbers as mushaf 1 on the two pages compared.
- **Format (measured):** despite the folder name, the fonts are COLR version 0 with CPAL
  (flat colour layers).
- **Size (measured):** 159 MiB for all 604, against 198 MiB for the V2 fonts in use now.
- **Metrics differ from V2 (measured):** advance widths differ (mean about 0.09 em, up to
  0.44 em) and so do ascent and descent. Line justification and baselines must be measured
  with the V4 fonts, which the renderer already does per font.
- **Android support (from the AOSP source):** COLRv0 renders from Android 10 (API 29). On
  API 24 to 28 the glyphs should fall back to their plain outline, i.e. monochrome. Not tested
  on devices.
- **Dark mode is the hard part.** The fonts carry six palettes (light, dark, sepia and three
  reduced ones), but Android always selects palette 0 and offers no API to choose another.
  Options: ship per-theme copies with the palette order changed (a modification of the font,
  so it needs KFGQPC's permission), or read the colour layers ourselves and draw them
  (`Canvas.drawGlyphs`, API 31+).
- **Licence:** the fonts say "King Fahad Complex, All rights reserved". Quran Foundation's
  developer terms allow caching and bundling inside an app with a Developer Console account
  and credit, but **no standalone redistribution and none in public repositories**:
  https://api-docs.quran.foundation/legal/developer-terms/ . QUL notes the V4 fonts are still
  being proofread.

### Option B: page images of a tajweed mushaf

- No usable open tajweed image set was found. quran-android's image sets are typically
  CC BY-NC-ND with no blanket permission to reuse, and it has no tajweed set at the expected
  location. The well-known coloured tajweed mushaf (Dar al-Maarifah) is a commercial edition.
- Images cannot recolour for dark mode, do not scale like fonts, and need a separate
  word-bounds database for tapping.

### Option C: Unicode text with per-letter colours

- What the ayah list does today. It works on every Android version but cannot reproduce the
  printed page's word shapes and line breaks.

| Option | Fidelity | Size | Android | Licence | Effort |
|---|---|---|---|---|---|
| A. V4 colour fonts | Page-accurate | 159 MiB, per-page download | Colour from API 29, monochrome below | QF terms + credit; KFGQPC rights | Low to medium |
| B. Tajweed images | Exact scan | 80 MB or more | Any | Unclear or NC-ND | Medium |
| C. Unicode + colours | Approximate | A few MB | Any | As today | Already built (list view) |

**Recommendation:** option A. Download V4 fonts per page as a second font set for the same
layout, show colour on Android 10 and later, and keep the current fonts below that. Start
with the light and sepia page backgrounds; decide dark mode after asking KFGQPC about
palette-swapped copies.

## 2. A page-accurate Warsh mushaf

- **Quranic Universal Library:** twelve mushaf layouts, none of them Warsh. It does list a
  "QPC Warsh font" and a Warsh script (ayah by ayah and word by word, with page numbers but no
  line numbers); downloads need a login.
- **Quran.com API:** every mushaf it offers is Hafs.
- **KFGQPC Warsh dataset v10** (mirror: https://github.com/ibnhazm/KFGQPC/tree/HEAD/warsh),
  measured: 6,214 ayat in the Madani count (al-Baqarah has 285), pages 1 to 604, and for each
  ayah its first and last line on the page. The text is encoded for the accompanying
  `warsh.10.ttf` font. The mirror states no licence, and the official KFGQPC developer page it
  cites no longer loads.
- **quran-android Warsh images:** 604 pages at up to 1260 px wide, but it is a different
  edition from the plain KFGQPC one (coloured letters), its ayah boxes use Hafs numbering, and
  its licence is unknown.
- **Audio:** everyayah has three Warsh recitations as per-ayah files; mp3quran lists Warsh
  reciters with ayah timings. Which numbering those timings use was not checked.

| Source | Layout data | Ayah numbering | Licence | Login |
|---|---|---|---|---|
| KFGQPC v10 text + font | Page, and line range per ayah | 6,214 (Madani) | Not stated; ask KFGQPC | No (mirror) |
| QUL Warsh script + font | Page only | Not stated | Not stated | Yes |
| quran-android images | Ayah boxes | 6,236 (Hafs) | Unknown | No |

**What could be built now:** a Warsh reader that is accurate to the page and to each ayah's
line range, with ayah-level highlighting, from the KFGQPC v10 text and font.

**What is missing for parity with the Hafs mushaf:**
- word-level line breaks (they could only be derived by fitting words into each ayah's line
  range and checking every page against the print);
- a published mapping between Warsh and Hafs ayah numbers, needed for bookmarks, tafsir and
  search to carry over (none was found);
- explicit licence terms from KFGQPC;
- recitation timings in Warsh numbering.

**Recommendation:** ask KFGQPC for the Warsh data with word-level layout and a licence, or
obtain it through a QUL account, before building. A line-range-only Warsh mushaf is possible
sooner but would not meet the "identical to the printed mushaf" bar the Hafs reader meets.

## Bearing on the current app

The Quran Foundation terms say font files may not be redistributed in public repositories.
The V2 page fonts are currently in `downloads/` of the public repository. This needs the
owner's decision: confirm permission, make the repository private, or move the fonts to a
host that is not a public repository.

## Not verified

- Colour rendering and the monochrome fallback on real devices.
- Whether Android renders the OT-SVG variants.
- That the V4 and V2 layouts match on all 604 pages (two were compared), and that the V4
  artwork matches V2 letter for letter (different print years).
- The publisher and licence of the quran-android Warsh images.
- The current official KFGQPC download location and Warsh licence text.
- The contents of QUL's login-gated Warsh and V4 files.
