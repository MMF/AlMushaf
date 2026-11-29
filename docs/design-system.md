# Design system

Defined in `core/designsystem`. The direction is **a modern illuminated manuscript**: the deep
brown, gold leaf and warm paper of the printed Madinah Mushaf and of classical Quran
illumination, used with restraint.

**Status (29 November 2026):** step 1 of the redesign. The system below is in the code, and
three screens are built on it: Home, Index and the audio player (with the mini player and the
navigation bar). Every other screen has the new colours and type because they come from the
theme, but has not yet been redrawn. Pictures are in `docs/redesign/`.

## Principles

- The page is the hero. Chrome fades away while reading; nothing decorative competes with the text.
- Large calm surfaces, generous spacing, and **one ornamental accent per screen**: the lattice on
  the continue card, the stars of the index, the medallion of the player.
- **No pattern or ornament behind Quran text.** Ornament frames; it never underlies.
- Gold is an accent: markers, active states, thin lines. Never a large fill, never body text.
- Cards use hairlines and tone, not shadows. The floating mini player is the exception.
- Nothing is a stock picture and nothing is figurative: every ornament and icon is drawn in code.

## Colour

The primary colour is brown, taken from the surah-name frame the owner supplied
(`surah_banner.webp`): `#664C37` is the brown of its shading, `#281D18` its outline and
`#CCA077` the tan of its field, each measured from the picture. It was emerald (`#0F5C4A`)
until the owner asked for the frame's browns instead.

`Color.kt`. Tokens are read as `AppTheme.colors.<name>`; stock Material components get the same
values through the colour scheme built from them (`toColorScheme`). No screen states a colour of
its own. Wallpaper-based dynamic colour is not used.

| Token | Paper (light) | Night (dark) | Sepia | Used for |
|---|---|---|---|---|
| `background` | `#FBF7EE` | `#14110E` | `#F4EAD3` | Every screen |
| `surface` | `#FFFFFF` | `#1D1915` | `#FBF4E2` | Cards, sheets, bars |
| `raised` | `#F4EEDF` | `#28211B` | `#EBDDBE` | Tiles, chips, tracks, the star's fill |
| `primary` | `#664C37` | `#CCA077` | `#664C37` | Actions, selection, icons on a soft field |
| `primaryDark` | `#281D18` | `#A9805A` | `#281D18` | Pressed and deep brown |
| `primarySoft` | `#F0E2D1` | `#3A2C21` | `#E6D3B8` | Fill behind a selected item or an icon |
| `gold` | `#B8893A` | `#D9B56A` | `#AD7D2E` | Ornament, markers, progress, thin lines |
| `goldSoft` | `#E9D9B0` | `#453A1F` | `#E2CD9A` | Small fills (a count badge) |
| `goldInk` | `#7D5B1E` | `#D9B56A` | `#735214` | The few gold words (a label, a percentage) |
| `text` | `#2A221C` | `#EFE8DB` | `#2E2618` | Text |
| `textSecondary` | `#6B6157` | `#ADA398` | `#62533B` | Quiet text |
| `divider` | `#E6DFCF` | `#352C24` | `#DDCFAD` | Hairlines, card outlines |
| `heroTop` / `heroBottom` | `#664C37` / `#33251D` | `#4A382B` / `#2A1F19` | as Paper | The brown field of the continue card, the medallion, the play button |
| `onHero`, `onHeroSecondary`, `heroGold` | `#FBF7EE`, `#E0CDB6`, `#E9D9B0` | `#ECE7DA`, `#C4B6A6`, `#D9B56A` | as Paper | Text and gold on that field |

Material roles: `background` and `surface` are the background token; `surfaceContainerLow` is
the surface token (cards); `surfaceContainer` is `raised`; `onSurfaceVariant` is
`textSecondary`; `outlineVariant` is `divider`; `secondary` is `goldInk`.

**Contrast.** `ColorContrastTest` (a unit test) checks every pair in every theme: text,
secondary text, primary and gold ink on background, surface and raised at 4.5:1 or better; text
on the soft fills and on the hero field; the Material scheme's pairs; and the page palettes.
`gold` itself is a graphic colour and is held to 3:1 on surfaces (2.9:1 on the paper background,
where it is only ever a line).

**Reading themes** (`PagePalette`) are a separate axis from the app theme, so the page can stay
paper inside a dark app: white, paper (default), sepia, green tint, night, true black, and auto.
They were retuned with the app themes: paper is `#FBF7EE` with ink `#1C1612`, night is `#14110E`
with ink `#EFE8DB`, true black keeps `#000000` with ink `#DAD6CA`. Only colours changed; glyphs,
layout and text are untouched.

Markers: five bookmark colours, four translucent highlight colours (`MarkerColors`).

## Type

`Type.kt`. Two families, both SIL Open Font License 1.1 (recorded in `docs/content-status.md`
and named in the app under Settings → About; Reem Kufi's licence text is in
`content/licenses/ReemKufi-OFL.txt`).

- **Titles: Reem Kufi**, a Kufic display face in the manner of early Quran headings, with a
  matching geometric Latin. One variable file (127 KB) carries all weights.
- **Text: IBM Plex Sans Arabic** (regular, medium, semibold), covering Arabic and Latin, so both
  languages share one voice.
- **Surah names** in lists and on the player's artwork use the surah-name glyph font already in
  the app (one calligraphic glyph per name). Quran text is only ever set in KFGQPC fonts.

| Style | Family | Size / line height | Weight | Used for |
|---|---|---|---|---|
| displayLarge, displayMedium | Kufi | 44 / 60, 38 / 52 | semibold | Reserved (onboarding, celebrations) |
| displaySmall | Kufi | 32 / 46 | semibold | The hero's surah name, the player's title |
| headlineLarge | Kufi | 28 / 42 | semibold | A section's title (`ScreenHeader`) |
| headlineMedium | Kufi | 24 / 36 | semibold | Large titles inside a screen |
| headlineSmall | Kufi | 21 / 32 | medium | Sheet titles |
| titleLarge | Kufi | 19 / 30 | medium | Top-bar titles |
| titleMedium | Plex | 16 / 26 | semibold | Card and row titles |
| titleSmall | Plex | 14 / 22 | semibold | Small headings, the selected tab |
| bodyLarge | Plex | 16 / 26 | regular | Reading text |
| bodyMedium | Plex | 14 / 22 | regular | Supporting text |
| bodySmall | Plex | 12 / 18 | regular | Metadata |
| labelLarge | Plex | 14 / 20 | medium | Buttons, chips, tabs |
| labelMedium, labelSmall | Plex | 12 / 18, 11 / 16 | medium | Bar labels, badges |

Line heights are about 1.5x: Arabic needs room for its marks. Numbers use the digits of the UI
language (`localizedNumber`); Arabic always gets Arabic-Indic digits.

## Space and shape

4dp grid: 2, 4, 8, 12, 16, 24, 32, 48. Screen gutter 20dp. Touch targets at least 48dp.
Corners: 6, 10, 14, 20 (cards), 28dp (the continue card).

## Ornament

`Ornament.kt`. A small vocabulary, all vectors drawn in code.

| Ornament | What it is | Where |
|---|---|---|
| `StarBadge` | A number in an eight-point star (two squares turned on each other): a gold line on a quiet fill; brown when emphasised | Surah, juz and ayah numbers in lists; the fast scroller's bubble |
| `Modifier.illuminatedBorder` | A gold hairline, a fainter one inside it, and a diamond where the inner line meets the middle of the top and bottom | The ayah of the day; later, headers and special cards |
| `Modifier.geometricPattern` | The star-and-cross lattice as thin lines at about 16% opacity, optionally fading out towards text | The continue card. Hero areas only |
| `Medallion` | A shamsa: rings, a sixteen-point rosette, beads and two turned stars around a plain centre | The player's artwork (with the surah's name in its centre); small, the mini player's mark |
| `OrnamentDivider`, `drawDiamond` | A hairline parting around a small star; the diamond bullet | Section titles, sticky headers, the ends of sections |

## Icons

`Icons.kt`. `AppIcons` is the app's own set: a 24 unit grid, a 1.75 unit line with round ends
and corners, small solid parts only where a line would not read. Directional icons mirror in
right-to-left layouts.

Drawn so far: Home, Index, Mushaf, Search, Settings; Juz, Hizb, Khatmah, Tajweed, Tafsir,
Bookmark (line and filled), Memorize, Jump; Headphones, SkipNext, SkipPrevious, Repeat, Speed,
Sleep, Stop; ArrowForward, ArrowBack, ChevronDown, ChevronForward, Close, Check, History,
Download, Streak. `PlayPauseIcon` is one shape that changes between the two.

Screens not yet redrawn still use Material's outlined icons; each is replaced as its screen is done.

## Components

`Components.kt`: `AppCard` (surface, hairline, sinks a little when pressed), `ScreenHeader` (a
section's large title, an optional quiet line, actions), `SectionTitle` (gold diamond and
title), `StarBadge` / `NumberBadge`, `IconDisc` (an icon on a soft round field), `ProgressRing`
and `ProgressLine` (gold, filling on a spring), `Hairline`, `Skeleton`.

In the app and features: the navigation bar (a soft pill slides under the open section; the
mushaf sits in the middle as a brown seal), the continue card with its page miniature, the
quick-action tile, the index row with sticky juz headings and the fast scroller, the floating
mini player, the player's option cards and choice pills.

## Motion

`Motion.kt`. Three durations, two easing curves, three springs.

| Token | Value | Used for |
|---|---|---|
| `QUICK` | 150 ms | Fades out, colour changes, the hand-over inside a shared element |
| `STANDARD` | 240 ms | Fades in, the play/pause change, list entrance |
| `EMPHASIZED` | 320 ms | A screen rising into place |
| `Easing` | cubic-bezier(0.2, 0, 0, 1) | Everything timed, unless it should be seen moving |
| `EaseInOut` | cubic-bezier(0.4, 0, 0.2, 1) | A move that should be seen from start to end |
| `spatial()` | spring, damping 0.9, stiffness 420 | Position and size: rings and lines filling, the bar's pill, bars sliding in |
| `quickSpring()` | spring, damping 0.85, stiffness 900 | Press feedback |
| `container()` | spring, damping 0.92, stiffness 260 | A shared element closing |
| `containerOpen()` | 300 ms after a 90 ms wait, `EaseInOut` | A shared element opening (the wait covers laying out the larger end) |
| `STAGGER` | 35 ms | Between one list item entering and the next (first eight only) |

Rules: springs are damped so nothing visibly overshoots; nothing in the reader itself springs;
decorative motion (staggered entrances, celebrations) is skipped when the system's "remove
animations" setting is on (`reducedMotion()`), and Compose ends every other animation at once
in that case.

**Shared elements** (`SharedElements.kt`): the app has one shared-transition layout; a screen
marks an element with `Modifier.sharedSurface(key)`. While it moves, the element is drawn once
into a layer and that layer is scaled, so a page of six hundred glyphs is not drawn again at
every size.

| Transition | From | To | State |
|---|---|---|---|
| Continue reading | The page miniature on the home card | The reader | Built |
| Player | The mini player | The full player | Built |
| Surah | An index row | The surah's first page | Step 2 |

Built in step 1: the navigation bar's sliding pill, the tab indicator, press feedback on cards,
the staggered entrance of Home and Index, rings and lines filling on a spring, the play/pause
morph, the bottom bar leaving as the reader opens. Predictive back is switched on
(`enableOnBackInvokedCallback`); the system then drives the same transitions from the back
gesture.

Still to come with their screens: the bookmark ribbon dropping in, the ayah highlight fading
in, the quiet celebration on finishing a wird or a khatmah, and haptics on bookmark and on
completing a goal. `Haptics` names the three kinds; the long-press feedback the reader already
had is unchanged, and the other two are not wired yet.

## Accessibility

- Every icon button has a label; decorative ornament and calligraphy are hidden from TalkBack.
  A surah's name drawn as calligraphy carries its plain name as its description.
- The page miniature is described as "the page you stopped at" and is not read as text.
- A mushaf page exposes its text to TalkBack as the page's content description.
- Section titles are marked as headings; tabs, switches and choices carry roles and selected state.
- UI text scales with the system font size; only the fixed-layout page does not.
- Touch targets are at least 48dp, including the choice pills (38dp tall inside a 48dp target)
  and the mini player's buttons.
